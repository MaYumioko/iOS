import SwiftUI

private enum TopicSortMode: String, CaseIterable, Identifiable {
    case syllabus = "大纲顺序"
    case weakFirst = "错题优先"
    case lowMastery = "掌握率低优先"
    var id: String { rawValue }
}

private struct TopicStatItem: Identifiable {
    let meta: StandardTopicMeta
    let totalCount: Int
    let masteredCount: Int
    let wrongCount: Int
    let publicCount: Int
    let basicCount: Int
    let lawCount: Int

    var id: String { meta.name }
    var masteryRatio: Double { totalCount > 0 ? min(max(Double(masteredCount) / Double(totalCount), 0), 1) : 0 }
    var masteryPercent: Int { totalCount > 0 ? (masteredCount * 100 / totalCount) : 0 }
}

struct TopicsView: View {
    @ObservedObject var vm: QuizViewModel
    @State private var selectedDomain: TopicDomain? = nil
    @State private var onlyWithWrong: Bool = false
    @State private var sortMode: TopicSortMode = .syllabus

    private var allStats: [TopicStatItem] {
        let grouped = Dictionary(grouping: vm.allQuestions.filter { !$0.topic.isEmpty }, by: { $0.topic })
        let known = Set(standardKnowledgeTopics.map { $0.name })
        let extras = grouped.keys.filter { !known.contains($0) }.sorted().enumerated().map { idx, name in
            StandardTopicMeta(order: standardKnowledgeTopics.count + idx + 1, name: name, domain: .physics)
        }
        let mastered = vm.progress.masteredIds
        let wrongKeys = Set(vm.progress.wrongCountMap.keys)

        return (standardKnowledgeTopics + extras).map { meta in
            let qs = grouped[meta.name] ?? []
            return TopicStatItem(
                meta: meta,
                totalCount: qs.count,
                masteredCount: qs.filter { mastered.contains($0.id) }.count,
                wrongCount: qs.filter { wrongKeys.contains($0.id) }.count,
                publicCount: qs.filter { $0.category == QuestionCategory.publicImage.key }.count,
                basicCount: qs.filter { $0.category == QuestionCategory.specBasic.key }.count,
                lawCount: qs.filter { $0.category == QuestionCategory.specLaw.key }.count
            )
        }
    }

    private var displayedStats: [TopicStatItem] {
        let filtered = allStats
            .filter { selectedDomain == nil || $0.meta.domain == selectedDomain }
            .filter { !onlyWithWrong || $0.wrongCount > 0 }

        switch sortMode {
        case .syllabus:
            return filtered.sorted { $0.meta.order < $1.meta.order }
        case .weakFirst:
            return filtered.sorted {
                if $0.wrongCount != $1.wrongCount { return $0.wrongCount > $1.wrongCount }
                if $0.masteryRatio != $1.masteryRatio { return $0.masteryRatio < $1.masteryRatio }
                return $0.meta.order < $1.meta.order
            }
        case .lowMastery:
            return filtered.sorted {
                if $0.masteryRatio != $1.masteryRatio { return $0.masteryRatio < $1.masteryRatio }
                if $0.wrongCount != $1.wrongCount { return $0.wrongCount > $1.wrongCount }
                return $0.meta.order < $1.meta.order
            }
        }
    }

    var body: some View {
        let stats = allStats
        let shown = displayedStats
        let weakCount = stats.filter { $0.wrongCount > 0 }.count
        let fullyMastered = stats.filter { $0.totalCount > 0 && $0.masteredCount == $0.totalCount }.count
        let totalQs = max(vm.allQuestions.count, 1)
        let totalMastered = vm.progress.masteredIds.count

        VStack(spacing: 0) {
            // Domain & wrong filters
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    chipButton(
                        title: "全部 (\(stats.count))",
                        selected: selectedDomain == nil && !onlyWithWrong
                    ) {
                        selectedDomain = nil
                        onlyWithWrong = false
                    }

                    ForEach(TopicDomain.allCases) { domain in
                        let cnt = stats.filter { $0.meta.domain == domain }.count
                        chipButton(
                            title: "\(domain.shortLabel) (\(cnt))",
                            selected: selectedDomain == domain
                        ) {
                            selectedDomain = (selectedDomain == domain) ? nil : domain
                        }
                    }

                    chipButton(
                        title: "含错题 (\(weakCount))",
                        selected: onlyWithWrong,
                        accent: AppTheme.wrongRed
                    ) {
                        onlyWithWrong.toggle()
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }

            // Sort bar
            HStack(spacing: 8) {
                Image(systemName: "arrow.up.arrow.down")
                    .font(.system(size: 12))
                    .foregroundColor(.secondary)
                ForEach(TopicSortMode.allCases) { mode in
                    let active = sortMode == mode
                    Button(action: { sortMode = mode }) {
                        Text(mode.rawValue)
                            .font(.system(size: 12, weight: active ? .semibold : .regular))
                            .foregroundColor(active ? AppTheme.tealPrimary : .secondary)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(active ? AppTheme.tealPrimary.opacity(0.14) : Color.clear)
                            .cornerRadius(8)
                    }
                    .buttonStyle(.plain)
                }
                Spacer()
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 6)

            if shown.isEmpty {
                Spacer()
                Text(onlyWithWrong ? "太棒了！当前筛选下没有含错题的专题" : "暂无匹配的知识点专题")
                    .foregroundColor(.secondary)
                Spacer()
            } else {
                ScrollView {
                    LazyVStack(spacing: 12) {
                        summaryCard(
                            totalTopics: stats.count,
                            fullyMastered: fullyMastered,
                            weakTopics: weakCount,
                            totalMastered: totalMastered,
                            totalQs: totalQs
                        )

                        ForEach(shown) { item in
                            topicCard(item)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                }
            }
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("知识点专题（\(stats.count)）")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func chipButton(title: String, selected: Bool, accent: Color = AppTheme.tealPrimary, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12.5, weight: selected ? .bold : .medium))
                .foregroundColor(selected ? .white : .primary)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(selected ? accent : AppTheme.subtleFill)
                .cornerRadius(10)
        }
        .buttonStyle(.plain)
    }

    private func summaryCard(totalTopics: Int, fullyMastered: Int, weakTopics: Int, totalMastered: Int, totalQs: Int) -> some View {
        let ratio = min(max(Double(totalMastered) / Double(totalQs), 0), 1)
        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Image(systemName: "graduationcap.fill").foregroundColor(AppTheme.tealPrimary)
                Text("考纲知识图谱总览")
                    .font(.system(size: 15, weight: .semibold))
                Spacer()
                Text("\(totalMastered * 100 / totalQs)% 已掌握")
                    .font(.system(size: 12.5, weight: .bold))
                    .foregroundColor(AppTheme.tealPrimary)
            }

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(AppTheme.cardBackground)
                    Capsule().fill(AppTheme.tealPrimary).frame(width: geo.size.width * ratio)
                }
            }
            .frame(height: 6)

            HStack {
                Text("已通关专题：\(fullyMastered) / \(totalTopics)")
                    .font(.system(size: 12))
                    .foregroundColor(.secondary)
                Spacer()
                Text(weakTopics > 0 ? "待补弱专题：\(weakTopics) 个" : "全部专题暂无错题")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundColor(weakTopics > 0 ? AppTheme.wrongRed : AppTheme.correctGreen)
            }
        }
        .padding(14)
        .background(AppTheme.tealPrimary.opacity(0.11))
        .cornerRadius(16)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(AppTheme.tealPrimary.opacity(0.24), lineWidth: 1)
        )
    }

    private func topicCard(_ item: TopicStatItem) -> some View {
        let accent = item.meta.domain.accent
        var parts: [String] = []
        if item.publicCount > 0 { parts.append("图片 \(item.publicCount)") }
        if item.basicCount > 0 { parts.append("基础 \(item.basicCount)") }
        if item.lawCount > 0 { parts.append("法规 \(item.lawCount)") }
        let comp = parts.isEmpty ? "共 \(item.totalCount) 题" : "共 \(item.totalCount) 题 · \(parts.joined(separator: " / "))"

        return VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Text(String(format: "%02d", item.meta.order))
                    .font(.system(size: 14, weight: .bold))
                    .foregroundColor(accent)
                    .frame(width: 36, height: 36)
                    .background(accent.opacity(0.14))
                    .cornerRadius(10)

                VStack(alignment: .leading, spacing: 2) {
                    Text(item.meta.name)
                        .font(.system(size: 15.5, weight: .semibold))
                        .foregroundColor(.primary)
                    Text(comp)
                        .font(.system(size: 12))
                        .foregroundColor(.secondary)
                }

                Spacer()

                if item.wrongCount > 0 {
                    Text("错 \(item.wrongCount) 题")
                        .font(.system(size: 11.5, weight: .bold))
                        .foregroundColor(AppTheme.wrongRed)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(AppTheme.wrongRedBg)
                        .cornerRadius(8)
                } else if item.totalCount > 0 && item.masteredCount == item.totalCount {
                    Text("已掌握")
                        .font(.system(size: 11.5, weight: .bold))
                        .foregroundColor(AppTheme.correctGreen)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(AppTheme.correctGreenBg)
                        .cornerRadius(8)
                } else {
                    Text(item.meta.domain.shortLabel)
                        .font(.system(size: 11, weight: .medium))
                        .foregroundColor(accent)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 4)
                        .background(accent.opacity(0.12))
                        .cornerRadius(8)
                }
            }

            HStack(spacing: 10) {
                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        Capsule().fill(accent.opacity(0.15))
                        Capsule()
                            .fill(item.masteredCount == item.totalCount && item.totalCount > 0 ? AppTheme.correctGreen : accent)
                            .frame(width: geo.size.width * item.masteryRatio)
                    }
                }
                .frame(height: 6)

                Text("掌握 \(item.masteredCount)/\(item.totalCount) (\(item.masteryPercent)%)")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundColor(.secondary)
            }

            HStack(spacing: 10) {
                Button(action: {
                    vm.startTopicPractice(topic: item.meta.name, studyMode: false, resumeFromSaved: true)
                }) {
                    HStack(spacing: 4) {
                        Image(systemName: "play.fill").font(.system(size: 12))
                        Text("专题刷题").font(.system(size: 13.5, weight: .semibold))
                    }
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 38)
                    .background(AppTheme.tealPrimary)
                    .cornerRadius(10)
                }
                .disabled(item.totalCount == 0)
                .buttonStyle(.plain)

                Button(action: {
                    vm.startTopicPractice(topic: item.meta.name, studyMode: true, resumeFromSaved: false)
                }) {
                    HStack(spacing: 4) {
                        Image(systemName: "book.fill").font(.system(size: 12))
                        Text("精读解析").font(.system(size: 13.5, weight: .semibold))
                    }
                    .foregroundColor(AppTheme.tealPrimary)
                    .frame(maxWidth: .infinity)
                    .frame(height: 38)
                    .overlay(
                        RoundedRectangle(cornerRadius: 10)
                            .stroke(AppTheme.tealPrimary.opacity(0.5), lineWidth: 1)
                    )
                }
                .disabled(item.totalCount == 0)
                .buttonStyle(.plain)
            }
        }
        .padding(14)
        .background(AppTheme.cardBackground)
        .cornerRadius(16)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(item.wrongCount > 0 ? AppTheme.wrongRed.opacity(0.35) : AppTheme.borderColor, lineWidth: item.wrongCount > 0 ? 1.2 : 1)
        )
    }
}
