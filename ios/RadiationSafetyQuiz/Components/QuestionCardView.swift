import SwiftUI

struct QuestionCardView: View {
    let question: Question
    let displayNumber: Int
    let selectedOptions: Set<String>
    let showAnswer: Bool
    let isSubmitted: Bool
    let isFavorite: Bool
    var isFlagged: Bool = false
    var showFlagButton: Bool = false
    var wrongCount: Int = 0
    var optionOrder: [String]? = nil
    var shuffleOptionsEnabled: Bool = false
    let onSelectOption: (String) -> Void
    var onSubmitMulti: (() -> Void)? = nil
    var onRedo: (() -> Void)? = nil
    let onToggleFavorite: () -> Void
    var onToggleFlag: (() -> Void)? = nil
    var onToggleShuffleOptions: (() -> Void)? = nil
    var onOpenTopic: ((String) -> Void)? = nil

    @State private var zoomItem: ZoomImageItem? = nil

    var body: some View {
        let catColor = AppTheme.categoryColor(question.questionCategory)
        let resolved = QuizEngine.resolveQuestionOptions(question, optionOrder: optionOrder)

        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                // Metadata row
                HStack(spacing: 6) {
                    Text(question.questionCategory.shortName)
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundColor(catColor)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(catColor.opacity(0.14))
                        .cornerRadius(6)

                    Text(question.isMulti ? "多选题 · 4分" : "单选题 · 2分")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundColor(AppTheme.tealPrimary)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(AppTheme.tealPrimary.opacity(0.14))
                        .cornerRadius(6)

                    if wrongCount > 0 {
                        Text("错 \(wrongCount) 次")
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundColor(AppTheme.wrongRed)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 4)
                            .background(AppTheme.wrongRedBg)
                            .cornerRadius(6)
                    }

                    Spacer()

                    if showFlagButton, let onToggleFlag = onToggleFlag {
                        Button(action: onToggleFlag) {
                            Image(systemName: isFlagged ? "flag.fill" : "flag")
                                .font(.system(size: 17))
                                .foregroundColor(isFlagged ? AppTheme.publicBadge : .secondary)
                                .frame(width: 34, height: 34)
                        }
                        .buttonStyle(.plain)
                    }

                    Button(action: onToggleFavorite) {
                        Image(systemName: isFavorite ? "bookmark.fill" : "bookmark")
                            .font(.system(size: 17))
                            .foregroundColor(isFavorite ? AppTheme.amberAccent : .secondary)
                            .frame(width: 34, height: 34)
                    }
                    .buttonStyle(.plain)
                }

                // Stem
                Text("\(displayNumber). \(question.stem)")
                    .font(.system(size: 16.5, weight: .medium))
                    .lineSpacing(5)
                    .foregroundColor(.primary)
                    .fixedSize(horizontal: false, vertical: true)

                HStack(spacing: 8) {
                    Text("原题号：\(question.questionCategory.shortName) 第 \(question.number) 题")
                        .font(.system(size: 12))
                        .foregroundColor(.secondary)

                    Spacer()

                    if let onToggleShuffle = onToggleShuffleOptions {
                        Button(action: onToggleShuffle) {
                            HStack(spacing: 4) {
                                Image(systemName: "shuffle")
                                    .font(.system(size: 11, weight: .semibold))
                                Text(shuffleOptionsEnabled ? "选项乱序：开" : "打乱选项")
                                    .font(.system(size: 11.5, weight: .semibold))
                            }
                            .foregroundColor(shuffleOptionsEnabled ? AppTheme.tealPrimary : .secondary)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(shuffleOptionsEnabled ? AppTheme.tealPrimary.opacity(0.14) : AppTheme.subtleFill)
                            .cornerRadius(8)
                            .overlay(
                                RoundedRectangle(cornerRadius: 8)
                                    .stroke(shuffleOptionsEnabled ? AppTheme.tealPrimary.opacity(0.45) : Color.clear, lineWidth: 1)
                            )
                        }
                        .buttonStyle(.plain)
                    } else if resolved.isShuffled {
                        HStack(spacing: 3) {
                            Image(systemName: "shuffle")
                                .font(.system(size: 10.5, weight: .semibold))
                            Text("选项已乱序")
                                .font(.system(size: 11, weight: .semibold))
                        }
                        .foregroundColor(AppTheme.tealPrimary)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 3)
                        .background(AppTheme.tealPrimary.opacity(0.13))
                        .cornerRadius(7)
                    }
                }

                // Stem images
                if !question.stemImages.isEmpty {
                    VStack(spacing: 8) {
                        ForEach(question.stemImages.indices, id: \.self) { idx in
                            stemImageCard(fileName: question.stemImages[idx], index: idx)
                        }
                    }
                }

                // Options
                if question.hasOptionImages {
                    LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
                        ForEach(resolved.options) { opt in
                            imageOptionCard(opt)
                        }
                    }
                } else {
                    VStack(spacing: 10) {
                        ForEach(resolved.options) { opt in
                            textOptionRow(opt)
                        }
                    }
                }

                // Submit multi button
                if question.isMulti && !showAnswer, let submit = onSubmitMulti {
                    Button(action: submit) {
                        Text(selectedOptions.isEmpty
                             ? "请选择至少一项后提交"
                             : "确认提交（已选 \(resolved.formatLabelsForDisplay(selectedOptions))）")
                            .font(.system(size: 15, weight: .semibold))
                            .foregroundColor(.white)
                            .frame(maxWidth: .infinity)
                            .frame(height: 48)
                            .background(selectedOptions.isEmpty ? Color.gray.opacity(0.4) : AppTheme.tealPrimary)
                            .cornerRadius(12)
                    }
                    .disabled(selectedOptions.isEmpty)
                    .buttonStyle(.plain)
                    .padding(.top, 4)
                }

                // Answer feedback + Knowledge explanation
                if showAnswer {
                    answerFeedbackCard(resolved: resolved)

                    if question.hasExplanation {
                        knowledgeExplanationCard(resolved: resolved)
                    }
                }

                Spacer(minLength: 20)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
        }
        .fullScreenCover(item: $zoomItem) { item in
            ImageZoomSheet(item: item)
        }
    }

    private func stemImageCard(fileName: String, index: Int) -> some View {
        let cap = "题干配图\(question.stemImages.count > 1 ? " \(index + 1)" : "")（双指可缩放）"
        return Button(action: {
            zoomItem = ZoomImageItem(fileName: fileName, caption: cap)
        }) {
            ZStack(alignment: .bottomTrailing) {
                Group {
                    if let img = AssetImageLoader.shared.image(named: fileName) {
                        Image(uiImage: img)
                            .resizable()
                            .scaledToFit()
                            .frame(maxWidth: .infinity)
                            .frame(minHeight: 110, maxHeight: 280)
                            .padding(8)
                    } else {
                        Text("图片加载失败：\(fileName)")
                            .font(.system(size: 12))
                            .foregroundColor(.secondary)
                            .frame(maxWidth: .infinity, minHeight: 100)
                    }
                }
                .background(Color.white)

                HStack(spacing: 4) {
                    Image(systemName: "plus.magnifyingglass")
                        .font(.system(size: 11))
                    Text("查看大图")
                        .font(.system(size: 11, weight: .medium))
                }
                .foregroundColor(.white)
                .padding(.horizontal, 8)
                .padding(.vertical, 4)
                .background(Color.black.opacity(0.55))
                .cornerRadius(8)
                .padding(6)
            }
            .cornerRadius(14)
            .overlay(
                RoundedRectangle(cornerRadius: 14)
                    .stroke(AppTheme.borderColor, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }

    private func textOptionRow(_ opt: DisplayedOption) -> some View {
        let isSelected = selectedOptions.contains(opt.originalLabel)
        let isCorrect = question.answerSet.contains(opt.originalLabel)
        let style = resolveOptionStyle(isSelected: isSelected, isCorrect: isCorrect)

        return Button(action: {
            if !showAnswer { onSelectOption(opt.originalLabel) }
        }) {
            HStack(alignment: .center, spacing: 12) {
                Text(opt.displayLabel)
                    .font(.system(size: 14, weight: .bold))
                    .foregroundColor(style.badgeFg)
                    .frame(width: 30, height: 30)
                    .background(style.badgeBg)
                    .cornerRadius(question.isMulti ? 7 : 15)

                Text(opt.text)
                    .font(.system(size: 15))
                    .lineSpacing(3)
                    .foregroundColor(.primary)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)

                if showAnswer {
                    if isCorrect && isSelected {
                        Image(systemName: "checkmark.circle.fill").foregroundColor(AppTheme.correctGreen)
                    } else if !isCorrect && isSelected {
                        Image(systemName: "xmark.circle.fill").foregroundColor(AppTheme.wrongRed)
                    } else if isCorrect && !isSelected {
                        Image(systemName: "checkmark").foregroundColor(AppTheme.correctGreen)
                    }
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 12)
            .background(style.container)
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(style.border, lineWidth: (isSelected || (showAnswer && isCorrect)) ? 1.5 : 1)
            )
        }
        .disabled(showAnswer)
        .buttonStyle(.plain)
    }

    private func imageOptionCard(_ opt: DisplayedOption) -> some View {
        let isSelected = selectedOptions.contains(opt.originalLabel)
        let isCorrect = question.answerSet.contains(opt.originalLabel)
        let style = resolveOptionStyle(isSelected: isSelected, isCorrect: isCorrect)

        return VStack(spacing: 8) {
            ZStack(alignment: .topTrailing) {
                Group {
                    if let imgFile = opt.image, !imgFile.isEmpty,
                       let uiImg = AssetImageLoader.shared.image(named: imgFile) {
                        Image(uiImage: uiImg)
                            .resizable()
                            .scaledToFit()
                            .frame(maxWidth: .infinity)
                            .frame(height: 126)
                            .padding(4)
                    } else {
                        Color.white.frame(height: 126)
                    }
                }
                .background(Color.white)
                .cornerRadius(10)

                if let imgFile = opt.image, !imgFile.isEmpty {
                    Button(action: {
                        let cap = "选项 \(opt.displayLabel)" + (opt.text.isEmpty ? "" : "：\(opt.text)")
                        zoomItem = ZoomImageItem(fileName: imgFile, caption: cap)
                    }) {
                        Image(systemName: "plus.magnifyingglass")
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundColor(.white)
                            .frame(width: 26, height: 26)
                            .background(Color.black.opacity(0.5))
                            .clipShape(Circle())
                    }
                    .buttonStyle(.plain)
                    .padding(4)
                }
            }

            HStack(spacing: 6) {
                Text(opt.displayLabel)
                    .font(.system(size: 13, weight: .bold))
                    .foregroundColor(style.badgeFg)
                    .frame(width: 26, height: 26)
                    .background(style.badgeBg)
                    .cornerRadius(question.isMulti ? 6 : 13)

                Text(opt.text.isEmpty ? "选项 \(opt.displayLabel)" : opt.text)
                    .font(.system(size: 13.5, weight: .medium))
                    .foregroundColor(.primary)
                    .lineLimit(2)
                    .frame(maxWidth: .infinity, alignment: .leading)

                if showAnswer && isCorrect {
                    Image(systemName: "checkmark.circle.fill")
                        .font(.system(size: 15))
                        .foregroundColor(AppTheme.correctGreen)
                } else if showAnswer && isSelected && !isCorrect {
                    Image(systemName: "xmark.circle.fill")
                        .font(.system(size: 15))
                        .foregroundColor(AppTheme.wrongRed)
                }
            }
        }
        .padding(8)
        .background(style.container)
        .cornerRadius(14)
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(style.border, lineWidth: (isSelected || (showAnswer && isCorrect)) ? 2 : 1)
        )
        .onTapGesture {
            if !showAnswer { onSelectOption(opt.originalLabel) }
        }
    }

    private func resolveOptionStyle(isSelected: Bool, isCorrect: Bool) -> (container: Color, border: Color, badgeBg: Color, badgeFg: Color) {
        if !showAnswer {
            if isSelected {
                return (AppTheme.tealPrimary.opacity(0.14), AppTheme.tealPrimary, AppTheme.tealPrimary, .white)
            } else {
                return (AppTheme.cardBackground, AppTheme.borderColor, AppTheme.subtleFill, .secondary)
            }
        }
        if isCorrect && isSelected {
            return (AppTheme.correctGreen.opacity(0.16), AppTheme.correctGreen, AppTheme.correctGreen, .white)
        } else if !isCorrect && isSelected {
            return (AppTheme.wrongRed.opacity(0.15), AppTheme.wrongRed, AppTheme.wrongRed, .white)
        } else if isCorrect && !isSelected {
            return (AppTheme.correctGreen.opacity(0.09), AppTheme.correctGreen.opacity(0.7), AppTheme.correctGreen, .white)
        } else {
            return (AppTheme.cardBackground, AppTheme.borderColor, AppTheme.subtleFill, .secondary)
        }
    }

    private func answerFeedbackCard(resolved: ResolvedQuestionOptions) -> some View {
        let scoring = isSubmitted ? QuizEngine.scoreQuestion(question, selected: selectedOptions) : nil
        let displayCorrectAnswer = resolved.formatLabelsForDisplay(question.answer)
        let displayUserAnswer = selectedOptions.isEmpty ? "未选" : resolved.formatLabelsForDisplay(selectedOptions)
        let (bg, accent, icon, headline): (Color, Color, String, String) = {
            guard let s = scoring else {
                return (AppTheme.tealPrimary.opacity(0.12), AppTheme.tealPrimary, "book.fill", "背题模式 · 参考答案")
            }
            switch s.status {
            case .correct:
                return (AppTheme.correctGreen.opacity(0.14), AppTheme.correctGreen, "checkmark.circle.fill", "回答正确  +\(s.points) 分")
            case .partial:
                return (AppTheme.partialAmber.opacity(0.16), AppTheme.partialAmber, "exclamationmark.triangle.fill", "少选部分得分  +\(s.points) / \(s.maxPoints) 分")
            case .unanswered:
                return (AppTheme.wrongRed.opacity(0.13), AppTheme.wrongRed, "exclamationmark.circle.fill", "未作答  0 / \(s.maxPoints) 分")
            case .wrong:
                return (AppTheme.wrongRed.opacity(0.15), AppTheme.wrongRed, "xmark.circle.fill", "回答错误  0 / \(s.maxPoints) 分")
            }
        }()

        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Image(systemName: icon).foregroundColor(accent)
                Text(headline)
                    .font(.system(size: 15, weight: .bold))
                    .foregroundColor(accent)
                Spacer()
                if isSubmitted, let redo = onRedo {
                    Button(action: redo) {
                        HStack(spacing: 4) {
                            Image(systemName: "arrow.clockwise")
                            Text("重做")
                        }
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundColor(AppTheme.tealPrimary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 5)
                        .background(AppTheme.cardBackground)
                        .cornerRadius(8)
                        .overlay(RoundedRectangle(cornerRadius: 8).stroke(AppTheme.tealPrimary.opacity(0.4), lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                }
            }

            HStack(spacing: 16) {
                Text("正确答案：\(displayCorrectAnswer)")
                    .font(.system(size: 14.5, weight: .bold))
                    .foregroundColor(AppTheme.correctGreen)

                if isSubmitted {
                    Text("你的作答：\(displayUserAnswer)")
                        .font(.system(size: 14.5, weight: .medium))
                        .foregroundColor(.primary)
                }
            }

            if resolved.isShuffled {
                Text("选项已打乱 · 原题答案：\(question.formattedAnswer)")
                    .font(.system(size: 12))
                    .foregroundColor(.secondary)
            }

            if question.isMulti {
                Text("评分说明：多选题每题 4 分，全对得 4 分，少选每个正确项得 1 分，错选不得分。")
                    .font(.system(size: 12))
                    .foregroundColor(.secondary)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(bg)
        .cornerRadius(14)
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(accent.opacity(0.38), lineWidth: 1)
        )
    }

    private func knowledgeExplanationCard(resolved: ResolvedQuestionOptions) -> some View {
        let canJump = onOpenTopic != nil && !question.topic.isEmpty

        return VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 6) {
                Image(systemName: "graduationcap.fill")
                    .foregroundColor(AppTheme.tealPrimary)
                Text("知识点解析")
                    .font(.system(size: 15, weight: .bold))
                    .foregroundColor(AppTheme.tealPrimary)
            }

            if !question.topic.isEmpty {
                Button(action: {
                    if canJump { onOpenTopic?(question.topic) }
                }) {
                    HStack(spacing: 6) {
                        Image(systemName: "tag.fill")
                            .font(.system(size: 11.5))
                            .foregroundColor(AppTheme.tealPrimary)
                        Text(question.topic)
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundColor(.primary)
                        if canJump {
                            Text("专题练")
                                .font(.system(size: 11.5, weight: .medium))
                                .foregroundColor(AppTheme.tealPrimary)
                            Image(systemName: "chevron.right")
                                .font(.system(size: 11, weight: .semibold))
                                .foregroundColor(AppTheme.tealPrimary)
                        }
                    }
                    .padding(.horizontal, 10)
                    .padding(.vertical, 6)
                    .background(AppTheme.tealPrimary.opacity(0.13))
                    .cornerRadius(10)
                    .overlay(
                        RoundedRectangle(cornerRadius: 10)
                            .stroke(AppTheme.tealPrimary.opacity(0.28), lineWidth: 1)
                    )
                }
                .disabled(!canJump)
                .buttonStyle(.plain)
            }

            if !question.explanation.isEmpty {
                if resolved.isShuffled {
                    Text("选项已乱序（\(resolved.mappingSummary())），解析中若提及字母对应原题序号。")
                        .font(.system(size: 12))
                        .foregroundColor(.secondary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(AppTheme.subtleFill)
                        .cornerRadius(8)
                }
                Text(question.explanation)
                    .font(.system(size: 14.5))
                    .lineSpacing(5)
                    .foregroundColor(.primary)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if !question.keyTip.isEmpty {
                HStack(alignment: .top, spacing: 8) {
                    Image(systemName: "lightbulb.fill")
                        .font(.system(size: 16))
                        .foregroundColor(AppTheme.amberAccent)
                        .padding(.top, 2)
                    VStack(alignment: .leading, spacing: 3) {
                        Text("考点速记")
                            .font(.system(size: 12, weight: .bold))
                            .foregroundColor(AppTheme.amberAccent)
                        Text(question.keyTip)
                            .font(.system(size: 13.5, weight: .medium))
                            .lineSpacing(3)
                            .foregroundColor(.primary)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .padding(11)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(AppTheme.amberAccent.opacity(0.13))
                .cornerRadius(10)
                .overlay(
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(AppTheme.amberAccent.opacity(0.32), lineWidth: 1)
                )
            }

            if !question.reference.isEmpty {
                Divider()
                HStack(alignment: .top, spacing: 6) {
                    Image(systemName: "book.closed.fill")
                        .font(.system(size: 12))
                        .foregroundColor(.secondary)
                        .padding(.top, 2)
                    Text("依据：\(question.reference)")
                        .font(.system(size: 12))
                        .foregroundColor(.secondary)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(AppTheme.cardBackground)
        .cornerRadius(14)
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(AppTheme.borderColor, lineWidth: 1)
        )
    }
}
