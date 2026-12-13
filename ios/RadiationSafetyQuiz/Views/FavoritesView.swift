import SwiftUI

struct FavoritesView: View {
    @ObservedObject var vm: QuizViewModel
    @State private var selectedCategory: QuestionCategory? = nil

    var body: some View {
        let favIds = vm.progress.favoriteIds
        let filtered = vm.allQuestions
            .filter { favIds.contains($0.id) }
            .filter { selectedCategory == nil || $0.category == selectedCategory!.key }

        VStack(spacing: 0) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    chip("全部 (\(favIds.count))", selected: selectedCategory == nil) {
                        selectedCategory = nil
                    }
                    ForEach(QuestionCategory.allCases) { cat in
                        let cnt = vm.allQuestions.filter { $0.category == cat.key && favIds.contains($0.id) }.count
                        chip("\(cat.shortName) (\(cnt))", selected: selectedCategory == cat) {
                            selectedCategory = cat
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }

            if filtered.isEmpty {
                Spacer()
                Text(favIds.isEmpty ? "刷题时点击右上角书签即可收藏重点题目" : "该分类下暂无收藏")
                    .foregroundColor(.secondary)
                    .padding(.horizontal, 24)
                Spacer()
            } else {
                ScrollView {
                    LazyVStack(spacing: 10) {
                        ForEach(filtered) { q in
                            QuestionListRowView(
                                question: q,
                                onTap: {
                                    vm.openSingleQuestionPreview(question: q, contextList: filtered, title: "收藏详情")
                                },
                                trailingIcon: "bookmark.slash",
                                onTrailingTap: {
                                    vm.toggleFavorite(q.id)
                                }
                            )
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                }
            }

            if !filtered.isEmpty {
                Divider()
                Button(action: {
                    vm.startFavoritesPractice(categoryFilter: selectedCategory, studyMode: false)
                }) {
                    HStack(spacing: 6) {
                        Image(systemName: "play.fill")
                        Text("开始收藏专练（\(filtered.count) 题）")
                            .font(.system(size: 15, weight: .bold))
                    }
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(AppTheme.tealPrimary)
                    .cornerRadius(12)
                }
                .buttonStyle(.plain)
                .padding(16)
                .background(AppTheme.cardBackground)
            }
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("收藏夹（\(favIds.count)）")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func chip(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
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
