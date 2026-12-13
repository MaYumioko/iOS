import SwiftUI

struct ExamFlowView: View {
    @ObservedObject var vm: QuizViewModel

    var body: some View {
        if vm.examCoverShowsResult {
            ExamResultView(vm: vm)
        } else {
            ExamLiveView(vm: vm)
        }
    }
}

struct ExamLiveView: View {
    @ObservedObject var vm: QuizViewModel

    @State private var showAnswerSheet: Bool = false
    @State private var showSubmitAlert: Bool = false
    @State private var showExitAlert: Bool = false

    var body: some View {
        let exam = vm.exam
        let questions = exam.questions
        let safeIdx = questions.isEmpty ? 0 : min(max(exam.currentIndex, 0), questions.count - 1)
        let answeredCount = questions.filter { !(exam.answers[$0.id] ?? []).isEmpty }.count
        let unansweredCount = max(questions.count - answeredCount, 0)
        let isUrgent = !exam.config.untimed && exam.remainingSeconds < 300

        NavigationView {
            VStack(spacing: 0) {
                if questions.isEmpty {
                    Spacer()
                    Text("试卷准备中...").foregroundColor(.secondary)
                    Spacer()
                } else {
                    let q = questions[safeIdx]
                    let selected = exam.answers[q.id] ?? []

                    // Answered progress bar
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Rectangle().fill(AppTheme.subtleFill)
                            Rectangle()
                                .fill(AppTheme.tealPrimary)
                                .frame(width: geo.size.width * Double(answeredCount) / Double(max(questions.count, 1)))
                        }
                    }
                    .frame(height: 3)

                    QuestionCardView(
                        question: q,
                        displayNumber: safeIdx + 1,
                        selectedOptions: selected,
                        showAnswer: false,
                        isSubmitted: false,
                        isFavorite: vm.progress.favoriteIds.contains(q.id),
                        isFlagged: exam.flaggedIds.contains(q.id),
                        showFlagButton: true,
                        optionOrder: exam.optionOrders[q.id],
                        onSelectOption: { label in vm.selectExamOption(question: q, optionLabel: label) },
                        onSubmitMulti: nil,
                        onToggleFavorite: { vm.toggleFavorite(q.id) },
                        onToggleFlag: { vm.toggleExamFlag(q.id) }
                    )
                    .id("exam_\(q.id)")
                    .simultaneousGesture(
                        DragGesture(minimumDistance: 36, coordinateSpace: .local)
                            .onEnded { value in
                                let dx = value.translation.width
                                let dy = value.translation.height
                                guard abs(dx) > abs(dy) * 1.4 else { return }
                                if dx < -55 && safeIdx < questions.count - 1 {
                                    vm.setExamIndex(safeIdx + 1)
                                } else if dx > 55 && safeIdx > 0 {
                                    vm.setExamIndex(safeIdx - 1)
                                }
                            }
                    )

                    Divider()

                    HStack {
                        Button(action: {
                            if safeIdx > 0 { vm.setExamIndex(safeIdx - 1) }
                        }) {
                            HStack(spacing: 4) {
                                Image(systemName: "chevron.left")
                                Text("上一题")
                            }
                            .font(.system(size: 14.5, weight: .medium))
                            .foregroundColor(safeIdx > 0 ? AppTheme.tealPrimary : .secondary.opacity(0.45))
                        }
                        .disabled(safeIdx <= 0)
                        .buttonStyle(.plain)

                        Spacer()

                        Button(action: { showAnswerSheet = true }) {
                            HStack(spacing: 6) {
                                Image(systemName: "square.grid.2x2")
                                    .foregroundColor(AppTheme.tealPrimary)
                                Text("\(safeIdx + 1)/\(questions.count)（已答 \(answeredCount)）")
                                    .font(.system(size: 13, weight: .semibold))
                                    .foregroundColor(.primary)
                            }
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(AppTheme.subtleFill)
                            .cornerRadius(20)
                        }
                        .buttonStyle(.plain)

                        Spacer()

                        if safeIdx == questions.count - 1 {
                            Button(action: { showSubmitAlert = true }) {
                                Text("交卷")
                                    .font(.system(size: 15, weight: .bold))
                                    .foregroundColor(AppTheme.tealPrimary)
                            }
                            .buttonStyle(.plain)
                        } else {
                            Button(action: { vm.setExamIndex(safeIdx + 1) }) {
                                HStack(spacing: 4) {
                                    Text("下一题")
                                    Image(systemName: "chevron.right")
                                }
                                .font(.system(size: 14.5, weight: .medium))
                                .foregroundColor(AppTheme.tealPrimary)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(AppTheme.cardBackground)
                }
            }
            .background(AppTheme.pageBackground.ignoresSafeArea())
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarLeading) {
                    Button(action: { showExitAlert = true }) {
                        HStack(spacing: 4) {
                            Image(systemName: "chevron.left")
                            Text("退出")
                        }
                    }
                }
                ToolbarItem(placement: .principal) {
                    HStack(spacing: 5) {
                        Image(systemName: "timer")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundColor(isUrgent ? AppTheme.wrongRed : AppTheme.tealPrimary)
                        Text(exam.config.untimed
                             ? "正计时 \(formatDurationSeconds(exam.elapsedSeconds))"
                             : formatDurationSeconds(exam.remainingSeconds))
                            .font(.system(size: 14.5, weight: .bold))
                            .foregroundColor(isUrgent ? AppTheme.wrongRed : .primary)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 5)
                    .background(isUrgent ? AppTheme.wrongRedBg : AppTheme.tealPrimary.opacity(0.14))
                    .cornerRadius(16)
                }
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button(action: { showSubmitAlert = true }) {
                        Text("交卷")
                            .font(.system(size: 13.5, weight: .bold))
                            .foregroundColor(.white)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 5)
                            .background(AppTheme.tealPrimary)
                            .cornerRadius(8)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
        .navigationViewStyle(.stack)
        .sheet(isPresented: $showAnswerSheet) {
            AnswerSheetView(
                questions: questions,
                currentIndex: safeIdx,
                answers: exam.answers,
                flaggedIds: exam.flaggedIds,
                isExamLiveMode: true
            ) { idx in
                vm.setExamIndex(idx)
            }
        }
        .alert("确认交卷？", isPresented: $showSubmitAlert) {
            Button("继续检查", role: .cancel) {}
            Button("立即交卷") { vm.submitMockExam() }
        } message: {
            Text(buildSubmitMessage(answered: answeredCount, total: questions.count, unanswered: unansweredCount, flagged: exam.flaggedIds.count))
        }
        .alert("退出模拟考试？", isPresented: $showExitAlert) {
            Button("继续考试", role: .cancel) {}
            Button("直接交卷") { vm.submitMockExam() }
            Button("放弃退出", role: .destructive) { vm.abandonMockExam() }
        } message: {
            Text("当前考试正在计时中，放弃退出将不计入成绩记录；你也可以选择直接交卷判分。")
        }
    }

    private func buildSubmitMessage(answered: Int, total: Int, unanswered: Int, flagged: Int) -> String {
        var msg = "已作答 \(answered) / \(total) 题。"
        if unanswered > 0 { msg += "\n还有 \(unanswered) 道题未作答，未答题将记 0 分。" }
        if flagged > 0 { msg += "\n你标记了 \(flagged) 道疑难题目。" }
        msg += "\n交卷后立即公布总分及分模块解析。"
        return msg
    }
}
