import SwiftUI

struct SearchView: View {
    @ObservedObject var vm: QuizViewModel
    @State private var query: String = ""
    @State private var selectedCategory: QuestionCategory? = nil

    private var results: [Question] {
        vm.searchQuestions(query: query, categoryFilter: selectedCategory)
    }

    private var orderedTopics: [String] {
        let standard = standardKnowledgeTopics.map { $0.name }.filter { vm.topicCounts[$0] != nil }
        let extras = vm.topicCounts.keys.filter { !standard.contains($0) }.sorted()
        return standard + extras
    }

    private var matchedTopic: String? {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        if let exact = vm.topicCounts.keys.first(where: { $0.caseInsensitiveCompare(trimmed) == .orderedSame }) {
            return exact
        }
        let partials = vm.topicCounts.keys.filter { $0.localizedCaseInsensitiveContains(trimmed) }
        return partials.count == 1 ? partials.first : nil
    }

    var body: some View {
        let res = results

        VStack(spacing: 8) {
            // Search input
            HStack(spacing: 8) {
                Image(systemName: "magnifyingglass")
                    .foregroundColor(.secondary)
                TextField("搜题干、选项、知识点、解析、口诀或法规...", text: $query)
                    .font(.system(size: 14.5))
                    .autocapitalization(.none)
                    .disableAutocorrection(true)
                if !query.isEmpty {
                    Button(action: { query = "" }) {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundColor(.secondary)
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 10)
            .background(AppTheme.cardBackground)
            .cornerRadius(12)
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(AppTheme.borderColor, lineWidth: 1))
            .padding(.horizontal, 16)
            .padding(.top, 8)

            // Category chips
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    filterChip("全部题库", selected: selectedCategory == nil) {
                        selectedCategory = nil
                    }
                    ForEach(QuestionCategory.allCases) { cat in
                        filterChip(cat.shortName, selected: selectedCategory == cat) {
                            selectedCategory = cat
                        }
                    }
                }
                .padding(.horizontal, 16)
            }

            // Quick topic chips when query is empty
            if query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && !orderedTopics.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(orderedTopics, id: \.self) { topic in
                            Button(action: { query = topic }) {
                                HStack(spacing: 4) {
                                    Image(systemName: "tag.fill")
                                        .font(.system(size: 10.5))
                                        .foregroundColor(AppTheme.amberAccent)
                                    Text("\(topic) (\(vm.topicCounts[topic] ?? 0))")
                                        .font(.system(size: 12))
                                        .foregroundColor(.primary)
                                }
                                .padding(.horizontal, 10)
                                .padding(.vertical, 6)
                                .background(AppTheme.amberAccent.opacity(0.14))
                                .cornerRadius(10)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                }
            }

            // Matched topic shortcut banner
            if let topic = matchedTopic {
                Button(action: {
                    vm.startTopicPractice(topic: topic, studyMode: false)
                }) {
                    HStack(spacing: 8) {
                        Image(systemName: "graduationcap.fill")
                            .foregroundColor(AppTheme.tealPrimary)
                        Text("进入「\(topic)」专题练习（\(vm.topicCounts[topic] ?? 0) 题）")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundColor(.primary)
                        Spacer()
                        Image(systemName: "chevron.right")
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundColor(AppTheme.tealPrimary)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 9)
                    .background(AppTheme.tealPrimary.opacity(0.14))
                    .cornerRadius(12)
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 16)
            }

            HStack {
                Text(query.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                     ? "显示前 \(res.count) 题（支持按题干、知识点、口诀与法规检索）"
                     : "找到 \(res.count) 道匹配试题")
                    .font(.system(size: 12))
                    .foregroundColor(.secondary)
                Spacer()
            }
            .padding(.horizontal, 16)

            if res.isEmpty {
                Spacer()
                Text("没有找到包含“\(query)”的试题")
                    .foregroundColor(.secondary)
                Spacer()
            } else {
                ScrollView {
                    LazyVStack(spacing: 10) {
                        ForEach(res) { q in
                            QuestionListRowView(
                                question: q,
                                badgeText: "答案 \(q.formattedAnswer)",
                                badgeColor: AppTheme.correctGreen,
                                badgeBg: AppTheme.correctGreenBg,
                                onTap: {
                                    vm.openSingleQuestionPreview(question: q, contextList: res, title: "搜题结果")
                                }
                            )
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 20)
                }
            }
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("全库搜题（\(vm.allQuestions.count) 题）")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func filterChip(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12.5, weight: selected ? .bold : .medium))
                .foregroundColor(selected ? .white : .primary)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(selected ? AppTheme.tealPrimary : AppTheme.subtleFill)
                .cornerRadius(10)
        }
        .buttonStyle(.plain)
    }
}
