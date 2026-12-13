import SwiftUI

struct ExamSetupView: View {
    @ObservedObject var vm: QuizViewModel

    // 0 = Standard (50), 1 = Full Bank (623), 2 = Quick (25), 3 = Intensive (100), 4 = Custom
    @State private var selectedPreset: Int = 0
    @State private var customCount: Double = 50
    @State private var customMinutes: Double = 60
    @State private var prioritizeWeak: Bool = false

    private var activeConfig: ExamConfig {
        let ratios = vm.progress.subjectRatios
        let shuffleOpts = vm.progress.shuffleOptions
        switch selectedPreset {
        case 0:
            var c = ExamConfig.standard.withRatios(ratios)
            c.prioritizeWeakQuestions = prioritizeWeak
            c.shuffleOptions = shuffleOpts
            return c
        case 1:
            var c = ExamConfig.fullAll
            c.prioritizeWeakQuestions = prioritizeWeak
            c.shuffleOptions = shuffleOpts
            return c
        case 2:
            var c = ExamConfig.quick25.withRatios(ratios)
            c.prioritizeWeakQuestions = prioritizeWeak
            c.shuffleOptions = shuffleOpts
            return c
        case 3:
            var c = ExamConfig.full100.withRatios(ratios)
            c.prioritizeWeakQuestions = prioritizeWeak
            c.shuffleOptions = shuffleOpts
            return c
        default:
            var c = ExamConfig(
                title: "自定义模拟卷（\(Int(customCount.rounded()))题）",
                totalQuestions: Int(customCount.rounded()),
                durationMinutes: Int(customMinutes.rounded()),
                passPercent: 75,
                prioritizeWeakQuestions: prioritizeWeak,
                shuffleOptions: shuffleOpts
            ).withRatios(ratios)
            c.prioritizeWeakQuestions = prioritizeWeak
            c.shuffleOptions = shuffleOpts
            return c
        }
    }

    var body: some View {
        let config = activeConfig
        let quota = QuizEngine.computeExamQuota(config)
        let passScore = Int(ceil(Double(quota.maxScore) * (Double(config.passPercent) / 100.0)))

        VStack(spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("选择试卷模式")
                        .font(.system(size: 16, weight: .bold))

                    VStack(spacing: 10) {
                        presetCard(
                            title: "标准考核卷（推荐）",
                            subtitle: "50 题 / 120 分 / 60 分钟 · 40 单选 + 10 多选（90 分及格）",
                            tag: "官方标准",
                            selected: selectedPreset == 0
                        ) { selectedPreset = 0 }

                        presetCard(
                            title: "全量通关模式（全部 623 题）",
                            subtitle: "覆盖两套题库全部 379 单选 + 244 多选 / 满分 1734 分 / 正计时不限时",
                            tag: "全量 623 题",
                            selected: selectedPreset == 1
                        ) { selectedPreset = 1 }

                        presetCard(
                            title: "快速模拟卷",
                            subtitle: "25 题 / 60 分 / 30 分钟 · 20 单选 + 5 多选，适合碎片时间自测",
                            tag: "半程速测",
                            selected: selectedPreset == 2
                        ) { selectedPreset = 2 }

                        presetCard(
                            title: "考前强化冲刺卷",
                            subtitle: "100 题 / 240 分 / 90 分钟 · 80 单选 + 20 多选，双倍题量高强度",
                            tag: "高强度",
                            selected: selectedPreset == 3
                        ) { selectedPreset = 3 }

                        presetCard(
                            title: "自定义题量与时长",
                            subtitle: "自由调整 20~100 题（80% 单选 + 20% 多选），结合各科占比灵活组卷",
                            tag: "灵活配置",
                            selected: selectedPreset == 4
                        ) { selectedPreset = 4 }
                    }

                    if selectedPreset == 4 {
                        VStack(alignment: .leading, spacing: 12) {
                            HStack(spacing: 6) {
                                Image(systemName: "slider.horizontal.3").foregroundColor(AppTheme.tealPrimary)
                                Text("自定义参数").font(.system(size: 15.5, weight: .bold))
                            }
                            Text("总题量：\(Int(customCount.rounded())) 题")
                                .font(.system(size: 14, weight: .medium))
                            Slider(value: $customCount, in: 20...100, step: 10)
                                .accentColor(AppTheme.tealPrimary)

                            Text("考试时长：\(Int(customMinutes.rounded())) 分钟")
                                .font(.system(size: 14, weight: .medium))
                            Slider(value: $customMinutes, in: 20...120, step: 10)
                                .accentColor(AppTheme.tealPrimary)
                        }
                        .padding(16)
                        .background(AppTheme.cardBackground)
                        .cornerRadius(16)
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(AppTheme.borderColor, lineWidth: 1))
                    }

                    if !config.isFullBank {
                        VStack(alignment: .leading, spacing: 10) {
                            HStack {
                                Image(systemName: "slider.horizontal.3").foregroundColor(AppTheme.tealPrimary)
                                Text("各科出题占比调整").font(.system(size: 15.5, weight: .bold))
                                Spacer()
                                if !vm.progress.subjectRatios.isOfficialDefault {
                                    Button("恢复 30/42/28") {
                                        vm.updateSubjectRatios(.official)
                                    }
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundColor(AppTheme.tealPrimary)
                                }
                            }

                            SubjectRatioEditorView(
                                ratios: Binding(
                                    get: { vm.progress.subjectRatios },
                                    set: { vm.updateSubjectRatios($0) }
                                )
                            )
                        }
                        .padding(16)
                        .background(AppTheme.cardBackground)
                        .cornerRadius(16)
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(AppTheme.borderColor, lineWidth: 1))
                    }

                    // Live blueprint preview
                    VStack(alignment: .leading, spacing: 12) {
                        Text(config.isFullBank ? "全量题库完整覆盖（两套题库无遗漏）" : "本卷精确题量与分值预览")
                            .font(.system(size: 15.5, weight: .bold))

                        GeometryReader { geo in
                            let w = max(geo.size.width, 1)
                            let tot = max(Double(quota.totalQuestions), 1)
                            HStack(spacing: 0) {
                                if quota.publicTotal > 0 {
                                    Rectangle().fill(AppTheme.publicBadge).frame(width: w * Double(quota.publicTotal) / tot)
                                }
                                if quota.specBasicTotal > 0 {
                                    Rectangle().fill(AppTheme.basicBadge).frame(width: w * Double(quota.specBasicTotal) / tot)
                                }
                                if quota.specLawTotal > 0 {
                                    Rectangle().fill(AppTheme.lawBadge).frame(width: w * Double(quota.specLawTotal) / tot)
                                }
                            }
                            .background(AppTheme.subtleFill)
                            .cornerRadius(5)
                        }
                        .frame(height: 10)

                        quotaRow(
                            color: AppTheme.publicBadge,
                            label: "公共图片题库",
                            detail: "\(quota.publicSingle) 单选 + \(quota.publicMulti) 多选 = \(quota.publicTotal) 题",
                            points: "\(quota.publicPoints) 分 (\(quota.publicTotal * 100 / max(quota.totalQuestions, 1))%)"
                        )
                        quotaRow(
                            color: AppTheme.basicBadge,
                            label: "专业 · 辐射防护基础",
                            detail: "\(quota.specBasicSingle) 单选 + \(quota.specBasicMulti) 多选 = \(quota.specBasicTotal) 题",
                            points: "\(quota.specBasicPoints) 分 (\(quota.specBasicTotal * 100 / max(quota.totalQuestions, 1))%)"
                        )
                        quotaRow(
                            color: AppTheme.lawBadge,
                            label: "专业 · 辐射安全法规",
                            detail: "\(quota.specLawSingle) 单选 + \(quota.specLawMulti) 多选 = \(quota.specLawTotal) 题",
                            points: "\(quota.specLawPoints) 分 (\(quota.specLawTotal * 100 / max(quota.totalQuestions, 1))%)"
                        )

                        Divider()

                        HStack {
                            Text("题型合计：\(quota.singleTotal) 单选 + \(quota.multiTotal) 多选")
                                .font(.system(size: 13.5, weight: .semibold))
                            Spacer()
                            Text("满分 \(quota.maxScore) 分 · \(passScore) 分及格")
                                .font(.system(size: 13.5, weight: .bold))
                                .foregroundColor(AppTheme.tealPrimary)
                        }
                    }
                    .padding(16)
                    .background(AppTheme.cardBackground)
                    .cornerRadius(16)
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(AppTheme.borderColor, lineWidth: 1))

                    // Weak questions & shuffle options toggles
                    VStack(spacing: 12) {
                        Toggle(isOn: $prioritizeWeak) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("优先抽取错题与未做题")
                                    .font(.system(size: 15, weight: .semibold))
                                Text("开启后按当前各科占比优先从薄弱题抽卷")
                                    .font(.system(size: 12))
                                    .foregroundColor(.secondary)
                            }
                        }
                        .toggleStyle(SwitchToggleStyle(tint: AppTheme.tealPrimary))

                        Divider()

                        Toggle(
                            isOn: Binding(
                                get: { vm.progress.shuffleOptions },
                                set: { vm.setShuffleOptions($0) }
                            )
                        ) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("打乱选项顺序")
                                    .font(.system(size: 15, weight: .semibold))
                                Text("随机重排各题 A–E 选项与答案序号，交卷按实际内容判分")
                                    .font(.system(size: 12))
                                    .foregroundColor(.secondary)
                            }
                        }
                        .toggleStyle(SwitchToggleStyle(tint: AppTheme.tealPrimary))
                    }
                    .padding(14)
                    .background(AppTheme.cardBackground)
                    .cornerRadius(16)
                    .overlay(RoundedRectangle(cornerRadius: 16).stroke(AppTheme.borderColor, lineWidth: 1))

                    // Scoring rules
                    VStack(alignment: .leading, spacing: 6) {
                        HStack(spacing: 6) {
                            Image(systemName: "checklist").foregroundColor(AppTheme.tealPrimary)
                            Text("考核判分规则").font(.system(size: 14, weight: .bold))
                        }
                        Text("• 单选题：每题 2 分，不选、错选均不得分。\n• 多选题：每题 4 分，全部选对得 4 分；少选每个正确选项得 1 分；错选不得分。\n• 合格标准：达到总分 75% 即为合格（标准 120 分卷 90 分及格）。\n• 交卷后系统自动判分、生成分模块成绩单，并将错题/漏选题自动收录至错题本。")
                            .font(.system(size: 13))
                            .lineSpacing(4)
                            .foregroundColor(.secondary)
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(AppTheme.subtleFill)
                    .cornerRadius(14)

                    Spacer(minLength: 16)
                }
                .padding(16)
            }

            Divider()

            Button(action: { vm.startMockExam(config) }) {
                HStack(spacing: 6) {
                    Image(systemName: "play.fill")
                    Text(config.untimed
                         ? "开始全量模拟考（\(quota.totalQuestions) 题 · \(quota.maxScore) 分 · 不限时）"
                         : "开始模拟考试（\(quota.totalQuestions) 题 · \(quota.maxScore) 分 · \(config.durationMinutes) 分钟）")
                        .font(.system(size: 15, weight: .bold))
                        .lineLimit(1)
                        .minimumScaleFactor(0.85)
                }
                .foregroundColor(.white)
                .frame(maxWidth: .infinity)
                .frame(height: 50)
                .background(AppTheme.tealPrimary)
                .cornerRadius(14)
            }
            .buttonStyle(.plain)
            .padding(16)
            .background(AppTheme.cardBackground)
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("模拟考试配置")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func presetCard(title: String, subtitle: String, tag: String, selected: Bool, onTap: @escaping () -> Void) -> some View {
        Button(action: onTap) {
            HStack(spacing: 10) {
                VStack(alignment: .leading, spacing: 4) {
                    HStack(spacing: 8) {
                        Text(title)
                            .font(.system(size: 15.5, weight: .bold))
                            .foregroundColor(.primary)
                        Text(tag)
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundColor(selected ? .white : .secondary)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(selected ? AppTheme.tealPrimary : AppTheme.subtleFill)
                            .cornerRadius(6)
                    }
                    Text(subtitle)
                        .font(.system(size: 12.5))
                        .foregroundColor(.secondary)
                        .multilineTextAlignment(.leading)
                }
                Spacer()
                if selected {
                    Image(systemName: "checkmark.circle.fill")
                        .font(.system(size: 20))
                        .foregroundColor(AppTheme.tealPrimary)
                }
            }
            .padding(14)
            .background(selected ? AppTheme.tealPrimary.opacity(0.11) : AppTheme.cardBackground)
            .cornerRadius(14)
            .overlay(
                RoundedRectangle(cornerRadius: 14)
                    .stroke(selected ? AppTheme.tealPrimary : AppTheme.borderColor, lineWidth: selected ? 2 : 1)
            )
        }
        .buttonStyle(.plain)
    }

    private func quotaRow(color: Color, label: String, detail: String, points: String) -> some View {
        HStack(spacing: 8) {
            Circle().fill(color).frame(width: 9, height: 9)
            VStack(alignment: .leading, spacing: 1) {
                Text(label).font(.system(size: 13.5, weight: .semibold))
                Text(detail).font(.system(size: 12)).foregroundColor(.secondary)
            }
            Spacer()
            Text(points)
                .font(.system(size: 13.5, weight: .bold))
                .foregroundColor(color)
        }
    }
}
