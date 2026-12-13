import SwiftUI

private struct WeakTopicItem: Identifiable {
    let topic: String
    let count: Int
    var id: String { topic }
}

struct WrongBookView: View {
    @ObservedObject var vm: QuizViewModel

    @State private var selectedCategory: QuestionCategory? = nil
    @State private var selectedTopic: String? = nil
    @State private var showClearAlert: Bool = false

    private var categoryWrongList: [Question] {
        let wrongMap = vm.progress.wrongCountMap
        return vm.allQuestions
            .filter { wrongMap[$0.id] != nil }
            .filter { selectedCategory == nil || $0.category == selectedCategory!.key }
            .sorted { (wrongMap[$0.id] ?? 0) > (wrongMap[$1.id] ?? 0) }
    }

    private var weakTopics: [WeakTopicItem] {
        var counts: [String: Int] = [:]
        for q in categoryWrongList where !q.topic.isEmpty {
            counts[q.topic, default: 0] += 1
        }
        return counts
            .map { WeakTopicItem(topic: $0.key, count: $0.value) }
            .sorted { $0.count > $1.count }
    }

    var body: some View {
        let wrongMap = vm.progress.wrongCountMap
        let catList = categoryWrongList
        let topics = weakTopics
        let activeTopic: String? = selectedTopic.flatMap { t in topics.contains(where: { $0.topic == t }) ? t : nil }
        let filtered = activeTopic == nil ? catList : catList.filter { $0.topic == activeTopic }

        VStack(spacing: 0) {
            // Category chips
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    chip("全部 (\(wrongMap.count))", selected: selectedCategory == nil) {
                        selectedCategory = nil
                    }
                    ForEach(QuestionCategory.allCases) { cat in
                        let cnt = vm.allQuestions.filter { $0.category == cat.key && wrongMap[$0.id] != nil }.count
                        chip("\(cat.shortName) (\(cnt))", selected: selectedCategory == cat) {
                            selectedCategory = cat
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }

            // Weak topics chips
            if !topics.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        chip("全部知识点", selected: activeTopic == nil) {
                            selectedTopic = nil
                        }
                        ForEach(topics) { item in
                            chip("\(item.topic) (\(item.count))", selected: activeTopic == item.topic, accent: AppTheme.lawBadge) {
                                selectedTopic = (activeTopic == item.topic) ? nil : item.topic
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 6)
                }
            }

            if let topic = activeTopic {
                Button(action: { vm.startTopicPractice(topic: topic, studyMode: false) }) {
                    HStack(spacing: 8) {
                        Image(systemName: "graduationcap.fill").foregroundColor(AppTheme.tealPrimary)
                        Text("攻克「\(topic)」完整专题")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundColor(.primary)
                        Spacer()
                        Image(systemName: "chevron.right")
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundColor(AppTheme.tealPrimary)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 9)
                    .background(AppTheme.tealPrimary.opacity(0.13))
                    .cornerRadius(12)
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 16)
                .padding(.bottom, 6)
            }

            // Auto remove toggle
            Toggle(isOn: Binding(
                get: { vm.progress.removeWrongWhenMastered },
                set: { vm.setRemoveWrongWhenMastered($0) }
            )) {
                Text("错题重练答对后自动移出错题本")
                    .font(.system(size: 13.5))
                    .foregroundColor(.secondary)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 6)

            if filtered.isEmpty {
                Spacer()
                Text(wrongMap.isEmpty ? "太棒了！目前没有错题记录" : "该分类下暂无错题")
                    .foregroundColor(.secondary)
                Spacer()
            } else {
                ScrollView {
                    LazyVStack(spacing: 10) {
                        ForEach(filtered) { q in
                            let times = wrongMap[q.id] ?? 1
                            QuestionListRowView(
                                question: q,
                                badgeText: "错 \(times) 次",
                                badgeColor: AppTheme.wrongRed,
                                badgeBg: AppTheme.wrongRedBg,
                                onTap: {
                                    vm.openSingleQuestionPreview(question: q, contextList: filtered, title: "错题详情")
                                },
                                trailingIcon: "trash",
                                onTrailingTap: {
                                    vm.removeFromWrongBook(q.id)
                                }
                            )
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                }
            }

            if !catList.isEmpty {
                Divider()
                HStack(spacing: 10) {
                    Button(action: {
                        vm.startWrongBookPractice(categoryFilter: selectedCategory, studyMode: false)
                    }) {
                        HStack(spacing: 5) {
                            Image(systemName: "play.fill").font(.system(size: 13))
                            Text("错题重练（\(catList.count) 题）")
                                .font(.system(size: 14, weight: .bold))
                        }
                        .foregroundColor(.white)
                        .frame(maxWidth: .infinity)
                        .frame(height: 46)
                        .background(AppTheme.tealPrimary)
                        .cornerRadius(12)
                    }
                    .buttonStyle(.plain)

                    Button(action: {
                        vm.startWrongBookPractice(categoryFilter: selectedCategory, studyMode: true)
                    }) {
                        HStack(spacing: 5) {
                            Image(systemName: "book.fill").font(.system(size: 13))
                            Text("精读解析")
                                .font(.system(size: 14, weight: .semibold))
                        }
                        .foregroundColor(AppTheme.tealPrimary)
                        .frame(width: 120, height: 46)
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(AppTheme.tealPrimary.opacity(0.5), lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
                .background(AppTheme.cardBackground)
            }
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("错题本（\(wrongMap.count)）")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                if !wrongMap.isEmpty {
                    Button("清空") { showClearAlert = true }
                        .foregroundColor(AppTheme.wrongRed)
                }
            }
        }
        .alert("清空错题本？", isPresented: $showClearAlert) {
            Button("取消", role: .cancel) {}
            Button("确认清空", role: .destructive) { vm.clearWrongBook() }
        } message: {
            Text("确认移除全部 \(wrongMap.count) 道错题记录吗？")
        }
    }

    private func chip(_ title: String, selected: Bool, accent: Color = AppTheme.tealPrimary, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12, weight: selected ? .bold : .medium))
                .foregroundColor(selected ? .white : .primary)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(selected ? accent : AppTheme.subtleFill)
                .cornerRadius(10)
        }
        .buttonStyle(.plain)
    }
}
