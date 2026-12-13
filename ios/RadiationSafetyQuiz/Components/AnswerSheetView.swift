import SwiftUI

struct AnswerSheetView: View {
    let questions: [Question]
    let currentIndex: Int
    let answers: [String: Set<String>]
    let flaggedIds: Set<String>
    let isExamLiveMode: Bool
    let onJumpTo: (Int) -> Void

    @Environment(\.dismiss) private var dismiss

    private let columns = Array(repeating: GridItem(.flexible(), spacing: 8), count: 6)

    var body: some View {
        let answeredCount = questions.filter { !(answers[$0.id] ?? []).isEmpty }.count

        NavigationView {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 12) {
                        if isExamLiveMode {
                            legendDot(color: AppTheme.tealPrimary, label: "已答")
                            legendDot(color: AppTheme.subtleFill, label: "未答")
                            legendDot(color: AppTheme.publicBadge, label: "疑难标记")
                        } else {
                            legendDot(color: AppTheme.correctGreen, label: "正确")
                            legendDot(color: AppTheme.partialAmber, label: "漏选")
                            legendDot(color: AppTheme.wrongRed, label: "错题")
                            legendDot(color: AppTheme.subtleFill, label: "未答")
                        }
                        Spacer()
                        Text("已答 \(answeredCount)/\(questions.count)")
                            .font(.system(size: 13, weight: .medium))
                            .foregroundColor(.secondary)
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)

                    LazyVGrid(columns: columns, spacing: 8) {
                        ForEach(questions.indices, id: \.self) { idx in
                            let q = questions[idx]
                            let sel = answers[q.id] ?? []
                            let isFlagged = flaggedIds.contains(q.id)
                            let isCurrent = idx == currentIndex
                            let style = cellColors(question: q, selected: sel)

                            Button(action: {
                                onJumpTo(idx)
                                dismiss()
                            }) {
                                ZStack(alignment: .topTrailing) {
                                    Text("\(idx + 1)")
                                        .font(.system(size: 14, weight: isCurrent ? .bold : .medium))
                                        .foregroundColor(style.fg)
                                        .frame(maxWidth: .infinity)
                                        .frame(height: 44)
                                        .background(style.bg)
                                        .cornerRadius(10)
                                        .overlay(
                                            RoundedRectangle(cornerRadius: 10)
                                                .stroke(
                                                    isCurrent ? Color.primary : (isFlagged ? AppTheme.publicBadge : Color.clear),
                                                    lineWidth: isCurrent ? 2 : (isFlagged ? 1.5 : 0)
                                                )
                                        )

                                    if isFlagged {
                                        Circle()
                                            .fill(AppTheme.publicBadge)
                                            .frame(width: 7, height: 7)
                                            .padding(4)
                                    }
                                }
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 24)
                }
            }
            .background(AppTheme.pageBackground.ignoresSafeArea())
            .navigationTitle("答题卡")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("关闭") { dismiss() }
                }
            }
        }
        .navigationViewStyle(.stack)
    }

    private func cellColors(question: Question, selected: Set<String>) -> (bg: Color, fg: Color) {
        if isExamLiveMode {
            if !selected.isEmpty {
                return (AppTheme.tealPrimary, .white)
            } else {
                return (AppTheme.subtleFill, .secondary)
            }
        } else {
            if selected.isEmpty {
                return (AppTheme.subtleFill, .secondary)
            }
            switch QuizEngine.scoreQuestion(question, selected: selected).status {
            case .correct: return (AppTheme.correctGreenBg, AppTheme.correctGreen)
            case .partial: return (AppTheme.partialAmberBg, AppTheme.partialAmber)
            default: return (AppTheme.wrongRedBg, AppTheme.wrongRed)
            }
        }
    }

    private func legendDot(color: Color, label: String) -> some View {
        HStack(spacing: 4) {
            Circle().fill(color).frame(width: 9, height: 9)
            Text(label).font(.system(size: 12)).foregroundColor(.secondary)
        }
    }
}
