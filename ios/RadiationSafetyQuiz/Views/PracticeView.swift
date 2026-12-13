import SwiftUI

struct PracticeView: View {
    @ObservedObject var vm: QuizViewModel
    @State private var showAnswerSheet: Bool = false
    @State private var showCountSheet: Bool = false

    var body: some View {
        let session = vm.practice
        let questions = session.questions
        let safeIdx = questions.isEmpty ? 0 : min(max(session.currentIndex, 0), questions.count - 1)
        let poolSize = max(session.sourcePool.count, questions.count)
        let canAdjustCount = !session.isExamReview && !session.deckKey.hasPrefix("preview_") && poolSize > 1

        NavigationView {
            VStack(spacing: 0) {
                if questions.isEmpty {
                    Spacer()
                    Text("当前题单暂无题目")
                        .foregroundColor(.secondary)
                    Spacer()
                } else {
                    let q = questions[safeIdx]
                    let isSubmitted = session.submittedAnswers[q.id] != nil
                    let selected = isSubmitted
                        ? (session.submittedAnswers[q.id] ?? [])
                        : (session.pendingSelections[q.id] ?? [])
                    let showAnswer = session.studyMode || session.isExamReview || isSubmitted
                    let alreadyInThisTopic = !q.topic.isEmpty && session.deckKey.hasPrefix("topic_\(q.topic)_")
                    let canToggleShuffle = !session.isExamReview && !session.deckKey.hasPrefix("preview_")

                    // Progress strip
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            Rectangle().fill(AppTheme.subtleFill)
                            Rectangle()
                                .fill(AppTheme.tealPrimary)
                                .frame(width: geo.size.width * Double(safeIdx + 1) / Double(questions.count))
                        }
                    }
                    .frame(height: 3)

                    QuestionCardView(
                        question: q,
                        displayNumber: safeIdx + 1,
                        selectedOptions: selected,
                        showAnswer: showAnswer,
                        isSubmitted: isSubmitted,
                        isFavorite: vm.progress.favoriteIds.contains(q.id),
                        wrongCount: vm.progress.wrongCountMap[q.id] ?? 0,
                        optionOrder: session.optionOrders[q.id],
                        shuffleOptionsEnabled: vm.progress.shuffleOptions,
                        onSelectOption: { label in vm.selectPracticeOption(question: q, optionLabel: label) },
                        onSubmitMulti: (!session.studyMode && !session.isExamReview && !isSubmitted)
                            ? { vm.submitMultiPracticeAnswer(question: q) }
                            : nil,
                        onRedo: (!session.isExamReview && isSubmitted)
                            ? { vm.redoPracticeQuestion(q.id) }
                            : nil,
                        onToggleFavorite: { vm.toggleFavorite(q.id) },
                        onToggleShuffleOptions: canToggleShuffle ? { vm.toggleShuffleOptions() } : nil,
                        onOpenTopic: (!alreadyInThisTopic && !q.topic.isEmpty)
                            ? { topic in vm.startTopicPractice(topic: topic, studyMode: false) }
                            : nil
                    )
                    .id("\(session.deckKey)_\(session.sessionRevision)_\(q.id)")
                    .simultaneousGesture(
                        DragGesture(minimumDistance: 36, coordinateSpace: .local)
                            .onEnded { value in
                                let dx = value.translation.width
                                let dy = value.translation.height
                                guard abs(dx) > abs(dy) * 1.4 else { return }
                                if dx < -55 && safeIdx < questions.count - 1 {
                                    vm.setPracticeIndex(safeIdx + 1)
                                } else if dx > 55 && safeIdx > 0 {
                                    vm.setPracticeIndex(safeIdx - 1)
                                }
                            }
                    )

                    Divider()

                    // Bottom bar
                    HStack {
                        Button(action: {
                            if safeIdx > 0 { vm.setPracticeIndex(safeIdx - 1) }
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
                                Text("\(safeIdx + 1) / \(questions.count)")
                                    .font(.system(size: 14, weight: .semibold))
                                    .foregroundColor(.primary)
                            }
                            .padding(.horizontal, 14)
                            .padding(.vertical, 8)
                            .background(AppTheme.subtleFill)
                            .cornerRadius(20)
                        }
                        .buttonStyle(.plain)

                        Spacer()

                        Button(action: {
                            if safeIdx < questions.count - 1 { vm.setPracticeIndex(safeIdx + 1) }
                        }) {
                            HStack(spacing: 4) {
                                Text("下一题")
                                Image(systemName: "chevron.right")
                            }
                            .font(.system(size: 14.5, weight: .medium))
                            .foregroundColor(safeIdx < questions.count - 1 ? AppTheme.tealPrimary : .secondary.opacity(0.45))
                        }
                        .disabled(safeIdx >= questions.count - 1)
                        .buttonStyle(.plain)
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
                    Button(action: { vm.showPracticeCover = false }) {
                        HStack(spacing: 4) {
                            Image(systemName: "chevron.left")
                            Text("返回")
                        }
                    }
                }
                ToolbarItem(placement: .principal) {
                    VStack(spacing: 1) {
                        Text(session.title.isEmpty ? "刷题练习" : session.title)
                            .font(.system(size: 15, weight: .bold))
                            .lineLimit(1)
                        if !session.subtitle.isEmpty {
                            Text(session.subtitle)
                                .font(.system(size: 10.5))
                                .foregroundColor(.secondary)
                                .lineLimit(1)
                        }
                    }
                }
                ToolbarItem(placement: .navigationBarTrailing) {
                    HStack(spacing: 6) {
                        if canAdjustCount {
                            Button(action: { showCountSheet = true }) {
                                HStack(spacing: 3) {
                                    Image(systemName: "slider.horizontal.3")
                                        .font(.system(size: 11.5))
                                    Text("\(questions.count)题")
                                        .font(.system(size: 12, weight: .semibold))
                                }
                                .foregroundColor(AppTheme.tealPrimary)
                                .padding(.horizontal, 7)
                                .padding(.vertical, 5)
                                .background(AppTheme.subtleFill)
                                .cornerRadius(8)
                            }
                            .buttonStyle(.plain)
                        }

                        if !session.isExamReview {
                            Button(action: { vm.togglePracticeStudyMode() }) {
                                HStack(spacing: 3) {
                                    Image(systemName: session.studyMode ? "eye.fill" : "eye.slash")
                                        .font(.system(size: 12))
                                    Text("背题")
                                        .font(.system(size: 12, weight: .semibold))
                                }
                                .foregroundColor(session.studyMode ? .white : AppTheme.tealPrimary)
                                .padding(.horizontal, 8)
                                .padding(.vertical, 5)
                                .background(session.studyMode ? AppTheme.tealPrimary : AppTheme.tealPrimary.opacity(0.14))
                                .cornerRadius(8)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }
            }
        }
        .navigationViewStyle(.stack)
        .sheet(isPresented: $showAnswerSheet) {
            AnswerSheetView(
                questions: questions,
                currentIndex: safeIdx,
                answers: session.submittedAnswers,
                flaggedIds: [],
                isExamLiveMode: false
            ) { idx in
                vm.setPracticeIndex(idx)
            }
        }
        .sheet(isPresented: $showCountSheet) {
            PracticeCountSheet(
                title: "调节本次刷题数",
                subtitle: session.isSmartWeighted
                    ? "调整后按当前三科占比重新抽题，并保存为智能刷题默认题量"
                    : "当前题池共 \(poolSize) 题，可自由增减本次刷题题量（保留已作答记录）",
                initialCount: questions.count,
                maxCount: poolSize,
                defaultResetCount: session.isSmartWeighted ? 50 : poolSize,
                allowUnlimited: false,
                subjectRatios: session.isSmartWeighted ? vm.progress.subjectRatios : nil,
                categoryCaps: session.isSmartWeighted ? vm.categoryCaps : nil,
                confirmLabel: session.isSmartWeighted ? "重新抽题" : "应用题量"
            ) { newCount in
                vm.resizeCurrentPracticeDeck(newCount)
            }
        }
    }
}
