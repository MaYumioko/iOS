import SwiftUI

private enum HomeDestination: Identifiable {
    case examSetup
    case topics
    case wrongBook
    case favorites
    case examHistory
    case search

    var id: Int { hashValue }
}

struct HomeView: View {
    @ObservedObject var vm: QuizViewModel

    @State private var selectedTypeFilter: TypeFilter = .all
    @State private var destination: HomeDestination? = nil
    @State private var showRatioSheet: Bool = false
    @State private var showSmartCountSheet: Bool = false
    @State private var showCategoryLimitSheet: Bool = false
    @State private var showResetAlert: Bool = false

    var body: some View {
        let progress = vm.progress
        let ratios = progress.subjectRatios
        let totalCount = max(vm.allQuestions.count, 1)
        let masteredCount = progress.masteredIds.count
        let wrongCount = progress.wrongCountMap.count
        let favCount = progress.favoriteIds.count
        let accuracy = progress.totalAttemptedCount > 0
            ? (progress.totalCorrectCount * 100 / progress.totalAttemptedCount)
            : 0
        let bestExamScore = progress.examHistory.map { $0.earnedScore }.max()
        let passedExams = progress.examHistory.filter { $0.passed }.count
        let topicCount = max(vm.topicCounts.count, standardKnowledgeTopics.count)
        let weakTopicCount = Set(
            vm.allQuestions
                .filter { progress.wrongCountMap[$0.id] != nil && !$0.topic.isEmpty }
                .map { $0.topic }
        ).count
        let smartCount = min(max(progress.smartPracticeCount, 1), totalCount)
        let smartCountShort = smartCount >= vm.allQuestions.count ? "全量" : "\(smartCount)题"
        let categoryLimit = progress.categoryPracticeLimit
        let activeCategoryLimit: Int? = categoryLimit > 0 ? categoryLimit : nil

        ScrollView {
            VStack(spacing: 14) {
                // Hidden single programmatic NavigationLink (bulletproof on iOS 15+)
                NavigationLink(
                    isActive: Binding(
                        get: { destination != nil },
                        set: { if !$0 { destination = nil } }
                    ),
                    destination: { destinationView },
                    label: { EmptyView() }
                )
                .hidden()
                .frame(height: 0)

                // 1. Hero Mastery Overview Card
                heroCard(
                    masteredCount: masteredCount,
                    totalCount: vm.allQuestions.count,
                    bestExamScore: bestExamScore,
                    accuracyText: progress.totalAttemptedCount > 0 ? "\(accuracy)%" : "--",
                    wrongCount: wrongCount,
                    passedText: "\(passedExams)/\(progress.examHistory.count) 次"
                )

                // 2. Primary Action Card: Exam + Smart Practice + Ratio & Count
                primaryActionCard(
                    ratios: ratios,
                    smartCount: smartCount,
                    smartCountShort: smartCountShort
                )

                // 3. Quick Utility Tiles
                HStack(spacing: 10) {
                    quickTile(title: "错题本", badge: "\(wrongCount) 题", icon: "exclamationmark.circle.fill", tint: AppTheme.wrongRed) {
                        destination = .wrongBook
                    }
                    quickTile(title: "收藏夹", badge: "\(favCount) 题", icon: "bookmark.fill", tint: AppTheme.publicBadge) {
                        destination = .favorites
                    }
                    quickTile(title: "背题模式", badge: "答案+解析", icon: "book.fill", tint: AppTheme.correctGreen) {
                        vm.startCategoryPractice(category: nil, typeFilter: selectedTypeFilter, shuffled: false, studyMode: true, questionLimit: nil)
                    }
                    quickTile(title: "模考记录", badge: "\(progress.examHistory.count) 场", icon: "clock.arrow.circlepath", tint: AppTheme.lawBadge) {
                        destination = .examHistory
                    }
                }

                // 3.5. 21 Knowledge Topics Entry Banner
                Button(action: { destination = .topics }) {
                    HStack(spacing: 12) {
                        Image(systemName: "graduationcap.fill")
                            .font(.system(size: 20))
                            .foregroundColor(AppTheme.lawBadge)
                            .frame(width: 42, height: 42)
                            .background(AppTheme.lawBadge.opacity(0.14))
                            .cornerRadius(12)

                        VStack(alignment: .leading, spacing: 3) {
                            HStack(spacing: 8) {
                                Text("知识点专题精练")
                                    .font(.system(size: 15.5, weight: .semibold))
                                    .foregroundColor(.primary)
                                Text("\(topicCount) 专题 · 全解析")
                                    .font(.system(size: 11, weight: .bold))
                                    .foregroundColor(AppTheme.lawBadge)
                                    .padding(.horizontal, 6)
                                    .padding(.vertical, 2)
                                    .background(AppTheme.lawBadge.opacity(0.14))
                                    .cornerRadius(6)
                            }
                            Text(weakTopicCount > 0
                                 ? "当前 \(weakTopicCount) 个专题含待攻克错题 · 支持刷题与精读解析"
                                 : "623 题逐题精析 + 速记口诀 + 法规依据 · 按考点查漏补缺")
                                .font(.system(size: 12))
                                .foregroundColor(.secondary)
                                .lineLimit(2)
                                .multilineTextAlignment(.leading)
                        }

                        Spacer()

                        Image(systemName: "chevron.right")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundColor(AppTheme.lawBadge)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 13)
                    .background(AppTheme.cardBackground)
                    .cornerRadius(16)
                    .overlay(
                        RoundedRectangle(cornerRadius: 16)
                            .stroke(AppTheme.lawBadge.opacity(0.32), lineWidth: 1.2)
                    )
                }
                .buttonStyle(.plain)

                // 4. Section Header + Type Filter + Session Limit Bar
                VStack(spacing: 8) {
                    HStack {
                        Text("分库专项刷题")
                            .font(.system(size: 16, weight: .bold))
                        Spacer()
                        HStack(spacing: 6) {
                            ForEach(TypeFilter.allCases) { tf in
                                let active = selectedTypeFilter == tf
                                Button(action: { selectedTypeFilter = tf }) {
                                    Text(tf.label)
                                        .font(.system(size: 11.5, weight: active ? .bold : .medium))
                                        .foregroundColor(active ? .white : .secondary)
                                        .padding(.horizontal, 9)
                                        .padding(.vertical, 5)
                                        .background(active ? AppTheme.tealPrimary : AppTheme.subtleFill)
                                        .cornerRadius(8)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }

                    practiceCountQuickBar(
                        label: "单次题量",
                        currentCount: categoryLimit,
                        totalCount: vm.allQuestions.count,
                        allowUnlimited: true,
                        presets: [0, 20, 30, 50],
                        onSelect: { vm.updateCategoryPracticeLimit($0) },
                        onOpenCustom: { showCategoryLimitSheet = true }
                    )
                }

                // 5. Question Bank Deck Cards
                bankDeckCard(
                    title: "公共题库 · 电离辐射图片题",
                    subtitle: "单选 94 题 + 多选 110 题 · 考卷占比 30%",
                    category: .publicImage,
                    accent: AppTheme.publicBadge,
                    icon: "photo.fill",
                    limit: activeCategoryLimit
                )

                bankDeckCard(
                    title: "科研生产 · 电离辐射安全与防护基础",
                    subtitle: "单选 217 题 + 多选 80 题（含 8 道图片题）· 专业占 60%",
                    category: .specBasic,
                    accent: AppTheme.basicBadge,
                    icon: "atom",
                    limit: activeCategoryLimit
                )

                bankDeckCard(
                    title: "科研生产 · 核技术利用辐射安全法律法规",
                    subtitle: "单选 68 题 + 多选 54 题 · 专业占 40%",
                    category: .specLaw,
                    accent: AppTheme.lawBadge,
                    icon: "scale.3d",
                    limit: activeCategoryLimit
                )

                fullBankDeckCard(
                    mastered: masteredCount,
                    total: vm.allQuestions.count,
                    limit: activeCategoryLimit
                )

                Spacer(minLength: 16)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
        }
        .background(AppTheme.pageBackground.ignoresSafeArea())
        .navigationTitle("辐射安全考核刷题")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .navigationBarTrailing) {
                HStack(spacing: 12) {
                    Button(action: { destination = .search }) {
                        Image(systemName: "magnifyingglass")
                    }
                    Button(action: { vm.cycleThemeMode() }) {
                        Image(systemName: vm.progress.themeMode == .dark ? "sun.max.fill" : "moon.fill")
                    }
                    Menu {
                        Button(action: { vm.cycleThemeMode() }) {
                            Label("主题：\(vm.progress.themeMode.displayName)", systemImage: "circle.lefthalf.filled")
                        }
                        Button(action: { vm.toggleShuffleOptions() }) {
                            Label("打乱选项顺序：\(vm.progress.shuffleOptions ? "已开启" : "已关闭")", systemImage: "shuffle")
                        }
                        Button(role: .destructive, action: { showResetAlert = true }) {
                            Label("清空全部学习记录", systemImage: "trash")
                        }
                    } label: {
                        Image(systemName: "ellipsis.circle")
                    }
                }
            }
        }
        .sheet(isPresented: $showRatioSheet) {
            SubjectRatioSheet(initialRatios: ratios) { newRatios in
                vm.updateSubjectRatios(newRatios)
            }
        }
        .sheet(isPresented: $showSmartCountSheet) {
            PracticeCountSheet(
                title: "调节智能刷题题目数",
                subtitle: "按当前三科占比（\(ratios.publicPercent)/\(ratios.specBasicPercent)/\(ratios.specLawPercent)%）优先抽取错题与未掌握题",
                initialCount: smartCount,
                maxCount: vm.allQuestions.count,
                defaultResetCount: 50,
                allowUnlimited: false,
                subjectRatios: ratios,
                categoryCaps: vm.categoryCaps,
                confirmLabel: "保存"
            ) { newCount in
                vm.updateSmartPracticeCount(newCount)
            }
        }
        .sheet(isPresented: $showCategoryLimitSheet) {
            PracticeCountSheet(
                title: "调节分库单次刷题数",
                subtitle: "作用于下方分库顺序与随机刷题；设为「全部不限」时按完整题库断点续刷",
                initialCount: categoryLimit,
                maxCount: vm.allQuestions.count,
                defaultResetCount: 0,
                allowUnlimited: true,
                confirmLabel: "保存"
            ) { newLimit in
                vm.updateCategoryPracticeLimit(newLimit)
            }
        }
        .alert("清空学习记录？", isPresented: $showResetAlert) {
            Button("取消", role: .cancel) {}
            Button("确认清空", role: .destructive) { vm.resetAllProgress() }
        } message: {
            Text("将清除所有刷题进度、错题本、收藏夹和模拟考试记录，此操作不可恢复。")
        }
    }

    @ViewBuilder
    private var destinationView: some View {
        switch destination {
        case .examSetup:
            ExamSetupView(vm: vm)
        case .topics:
            TopicsView(vm: vm)
        case .wrongBook:
            WrongBookView(vm: vm)
        case .favorites:
            FavoritesView(vm: vm)
        case .examHistory:
            ExamHistoryView(vm: vm)
        case .search:
            SearchView(vm: vm)
        case .none:
            EmptyView()
        }
    }

    private func heroCard(
        masteredCount: Int,
        totalCount: Int,
        bestExamScore: Int?,
        accuracyText: String,
        wrongCount: Int,
        passedText: String
    ) -> some View {
        let ratio = totalCount > 0 ? min(max(Double(masteredCount) / Double(totalCount), 0), 1) : 0

        return VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .center) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("总掌握进度（2022版题库）")
                        .font(.system(size: 12.5))
                        .foregroundColor(.white.opacity(0.82))
                    HStack(alignment: .firstTextBaseline, spacing: 4) {
                        Text("\(masteredCount)")
                            .font(.system(size: 32, weight: .bold))
                            .foregroundColor(.white)
                        Text("/ \(totalCount) 题")
                            .font(.system(size: 15))
                            .foregroundColor(.white.opacity(0.85))
                    }
                }
                Spacer()
                VStack(spacing: 2) {
                    Text(bestExamScore.map { "\($0)分" } ?? "--")
                        .font(.system(size: 18, weight: .bold))
                        .foregroundColor(Color(hex: 0xFDE68A))
                    Text("模考最高")
                        .font(.system(size: 11))
                        .foregroundColor(.white.opacity(0.85))
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(Color.white.opacity(0.16))
                .cornerRadius(12)
            }

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(Color.white.opacity(0.22))
                    Capsule()
                        .fill(Color(hex: 0xFBBF24))
                        .frame(width: max(geo.size.width * ratio, ratio > 0 ? 6 : 0))
                }
            }
            .frame(height: 7)

            HStack {
                heroStat(label: "累计正确率", value: accuracyText)
                Spacer()
                heroStat(label: "待攻克错题", value: "\(wrongCount) 题")
                Spacer()
                heroStat(label: "模考通过", value: passedText)
            }
        }
        .padding(18)
        .background(
            LinearGradient(
                colors: [AppTheme.tealPrimaryDark, AppTheme.tealPrimary, AppTheme.tealCyanAccent],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
        )
        .cornerRadius(20)
    }

    private func heroStat(label: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value)
                .font(.system(size: 15, weight: .bold))
                .foregroundColor(.white)
            Text(label)
                .font(.system(size: 11.5))
                .foregroundColor(.white.opacity(0.8))
        }
    }

    private func primaryActionCard(
        ratios: SubjectRatios,
        smartCount: Int,
        smartCountShort: String
    ) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .center, spacing: 10) {
                Image(systemName: "timer")
                    .font(.system(size: 22))
                    .foregroundColor(AppTheme.tealPrimary)
                    .frame(width: 44, height: 44)
                    .background(AppTheme.tealPrimary.opacity(0.14))
                    .cornerRadius(12)

                VStack(alignment: .leading, spacing: 3) {
                    HStack(spacing: 6) {
                        Text("模拟考试模式")
                            .font(.system(size: 16.5, weight: .bold))
                        Text("公共 \(ratios.publicPercent)%")
                            .font(.system(size: 11, weight: .bold))
                            .foregroundColor(AppTheme.publicBadge)
                            .padding(.horizontal, 6)
                            .padding(.vertical, 2)
                            .background(AppTheme.publicBadge.opacity(0.15))
                            .cornerRadius(6)
                        Spacer()
                        Button(action: { showRatioSheet = true }) {
                            HStack(spacing: 3) {
                                Image(systemName: "slider.horizontal.3")
                                    .font(.system(size: 11.5))
                                Text("调占比")
                                    .font(.system(size: 11.5, weight: .semibold))
                            }
                            .foregroundColor(AppTheme.tealPrimary)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .background(AppTheme.subtleFill)
                            .cornerRadius(8)
                        }
                        .buttonStyle(.plain)
                    }
                    Text("标准 50 题 / 120 分 / 60 分钟 · 40 单选 + 10 多选（90 分及格）")
                        .font(.system(size: 12.5))
                        .foregroundColor(.secondary)
                }
            }

            RatioStripBarView(ratios: ratios)

            practiceCountQuickBar(
                label: "刷题题量",
                currentCount: smartCount,
                totalCount: vm.allQuestions.count,
                allowUnlimited: false,
                presets: [20, 30, 50, 100],
                onSelect: { vm.updateSmartPracticeCount($0) },
                onOpenCustom: { showSmartCountSheet = true }
            )

            Toggle(
                isOn: Binding(
                    get: { vm.progress.shuffleOptions },
                    set: { vm.setShuffleOptions($0) }
                )
            ) {
                HStack(spacing: 8) {
                    Image(systemName: "shuffle")
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundColor(vm.progress.shuffleOptions ? AppTheme.tealPrimary : .secondary)
                    VStack(alignment: .leading, spacing: 2) {
                        Text("打乱选项顺序")
                            .font(.system(size: 13.5, weight: .semibold))
                            .foregroundColor(.primary)
                        Text("随机重排 A–E 选项与答案序号，防背字母")
                            .font(.system(size: 11.5))
                            .foregroundColor(.secondary)
                    }
                }
            }
            .toggleStyle(SwitchToggleStyle(tint: AppTheme.tealPrimary))
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(vm.progress.shuffleOptions ? AppTheme.tealPrimary.opacity(0.11) : AppTheme.subtleFill.opacity(0.75))
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(vm.progress.shuffleOptions ? AppTheme.tealPrimary.opacity(0.35) : Color.clear, lineWidth: 1)
            )

            HStack(spacing: 10) {
                Button(action: { destination = .examSetup }) {
                    HStack(spacing: 6) {
                        Image(systemName: "doc.text.fill")
                        Text("标准模拟考")
                            .font(.system(size: 14.5, weight: .semibold))
                    }
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 44)
                    .background(AppTheme.tealPrimary)
                    .cornerRadius(10)
                }
                .buttonStyle(.plain)

                Button(action: { vm.startWeightedSmartPractice(studyMode: false) }) {
                    HStack(spacing: 5) {
                        Image(systemName: "sparkles")
                        Text("智能刷题 · \(smartCountShort)")
                            .font(.system(size: 14, weight: .semibold))
                            .lineLimit(1)
                    }
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .frame(height: 44)
                    .background(AppTheme.amberAccent)
                    .cornerRadius(10)
                }
                .buttonStyle(.plain)
            }

            HStack(spacing: 10) {
                Button(action: {
                    vm.startCategoryPractice(category: nil, typeFilter: .all, shuffled: false, studyMode: false, questionLimit: nil)
                }) {
                    Text("全量刷题（623题）")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(AppTheme.tealPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 38)
                        .overlay(
                            RoundedRectangle(cornerRadius: 10)
                                .stroke(AppTheme.tealPrimary.opacity(0.45), lineWidth: 1)
                        )
                }
                .buttonStyle(.plain)

                Button(action: {
                    var cfg = ExamConfig.fullAll
                    cfg.shuffleOptions = vm.progress.shuffleOptions
                    vm.startMockExam(cfg)
                }) {
                    Text("全量模拟考（623题）")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundColor(AppTheme.tealPrimary)
                        .frame(maxWidth: .infinity)
                        .frame(height: 38)
                        .overlay(
                            RoundedRectangle(cornerRadius: 10)
                                .stroke(AppTheme.tealPrimary.opacity(0.45), lineWidth: 1)
                        )
                }
                .buttonStyle(.plain)
            }
        }
        .padding(16)
        .background(AppTheme.cardBackground)
        .cornerRadius(18)
        .overlay(
            RoundedRectangle(cornerRadius: 18)
                .stroke(AppTheme.tealPrimary.opacity(0.32), lineWidth: 1.5)
        )
    }

    private func practiceCountQuickBar(
        label: String,
        currentCount: Int,
        totalCount: Int,
        allowUnlimited: Bool,
        presets: [Int],
        onSelect: @escaping (Int) -> Void,
        onOpenCustom: @escaping () -> Void
    ) -> some View {
        let isCustom = !presets.contains(currentCount)
        let customText: String = {
            if allowUnlimited && currentCount <= 0 { return "全部" }
            if !allowUnlimited && currentCount >= totalCount { return "全量" }
            return "\(currentCount)题"
        }()

        return HStack(spacing: 6) {
            Text(label)
                .font(.system(size: 12, weight: .medium))
                .foregroundColor(.secondary)

            ForEach(presets, id: \.self) { p in
                let selected = currentCount == p
                Button(action: { onSelect(p) }) {
                    Text(p == 0 ? "全部" : "\(p)题")
                        .font(.system(size: 11.5, weight: selected ? .bold : .medium))
                        .foregroundColor(selected ? AppTheme.tealPrimary : .secondary)
                        .padding(.horizontal, 7)
                        .padding(.vertical, 4)
                        .background(selected ? AppTheme.tealPrimary.opacity(0.15) : AppTheme.subtleFill)
                        .cornerRadius(7)
                        .overlay(
                            RoundedRectangle(cornerRadius: 7)
                                .stroke(selected ? AppTheme.tealPrimary.opacity(0.55) : Color.clear, lineWidth: 1)
                        )
                }
                .buttonStyle(.plain)
            }

            Spacer(minLength: 2)

            Button(action: onOpenCustom) {
                HStack(spacing: 3) {
                    Image(systemName: "slider.horizontal.3")
                        .font(.system(size: 11))
                    Text(isCustom ? customText : "自定义")
                        .font(.system(size: 11.5, weight: .semibold))
                }
                .foregroundColor(isCustom ? AppTheme.amberAccent : AppTheme.tealPrimary)
                .padding(.horizontal, 7)
                .padding(.vertical, 4)
                .background(isCustom ? AppTheme.amberAccent.opacity(0.16) : AppTheme.subtleFill)
                .cornerRadius(7)
                .overlay(
                    RoundedRectangle(cornerRadius: 7)
                        .stroke(isCustom ? AppTheme.amberAccent.opacity(0.6) : Color.clear, lineWidth: 1)
                )
            }
            .buttonStyle(.plain)
        }
    }

    private func quickTile(title: String, badge: String, icon: String, tint: Color, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            VStack(spacing: 5) {
                Image(systemName: icon)
                    .font(.system(size: 18))
                    .foregroundColor(tint)
                    .frame(width: 36, height: 36)
                    .background(tint.opacity(0.14))
                    .clipShape(Circle())
                Text(title)
                    .font(.system(size: 12.5, weight: .semibold))
                    .foregroundColor(.primary)
                Text(badge)
                    .font(.system(size: 10.5))
                    .foregroundColor(.secondary)
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 11)
            .background(AppTheme.cardBackground)
            .cornerRadius(14)
            .overlay(
                RoundedRectangle(cornerRadius: 14)
                    .stroke(AppTheme.borderColor, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }

    private func bankDeckCard(
        title: String,
        subtitle: String,
        category: QuestionCategory,
        accent: Color,
        icon: String,
        limit: Int?
    ) -> some View {
        let list = vm.allQuestions.filter { $0.category == category.key }
        let done = list.filter { vm.progress.masteredIds.contains($0.id) }.count
        return deckCardContent(
            title: title,
            subtitle: subtitle,
            done: done,
            total: list.count,
            accent: accent,
            icon: icon,
            onSequential: {
                vm.startCategoryPractice(category: category, typeFilter: selectedTypeFilter, shuffled: false, studyMode: false, questionLimit: limit)
            },
            onRandom: {
                vm.startCategoryPractice(category: category, typeFilter: selectedTypeFilter, shuffled: true, studyMode: false, questionLimit: limit)
            }
        )
    }

    private func fullBankDeckCard(mastered: Int, total: Int, limit: Int?) -> some View {
        deckCardContent(
            title: "全库合集 · 全部 \(total) 题",
            subtitle: "涵盖公共图片题库与科研生产及其他完整题库",
            done: mastered,
            total: total,
            accent: AppTheme.tealPrimary,
            icon: "square.stack.3d.up.fill",
            onSequential: {
                vm.startCategoryPractice(category: nil, typeFilter: selectedTypeFilter, shuffled: false, studyMode: false, questionLimit: limit)
            },
            onRandom: {
                vm.startCategoryPractice(category: nil, typeFilter: selectedTypeFilter, shuffled: true, studyMode: false, questionLimit: limit)
            }
        )
    }

    private func deckCardContent(
        title: String,
        subtitle: String,
        done: Int,
        total: Int,
        accent: Color,
        icon: String,
        onSequential: @escaping () -> Void,
        onRandom: @escaping () -> Void
    ) -> some View {
        let ratio = total > 0 ? min(max(Double(done) / Double(total), 0), 1) : 0

        return VStack(spacing: 10) {
            HStack(spacing: 12) {
                Image(systemName: icon)
                    .font(.system(size: 19))
                    .foregroundColor(accent)
                    .frame(width: 40, height: 40)
                    .background(accent.opacity(0.14))
                    .cornerRadius(10)

                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundColor(.primary)
                        .lineLimit(1)
                    Text(subtitle)
                        .font(.system(size: 12))
                        .foregroundColor(.secondary)
                        .lineLimit(1)
                }

                Spacer()

                Button(action: onRandom) {
                    Image(systemName: "shuffle")
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundColor(accent)
                        .frame(width: 36, height: 36)
                        .background(accent.opacity(0.12))
                        .clipShape(Circle())
                }
                .buttonStyle(.plain)
            }

            HStack(spacing: 10) {
                GeometryReader { geo in
                    ZStack(alignment: .leading) {
                        Capsule().fill(accent.opacity(0.15))
                        Capsule().fill(accent).frame(width: geo.size.width * ratio)
                    }
                }
                .frame(height: 6)

                Text("\(done) / \(total)")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundColor(.secondary)
            }
        }
        .padding(14)
        .background(AppTheme.cardBackground)
        .cornerRadius(16)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(AppTheme.borderColor, lineWidth: 1)
        )
        .contentShape(Rectangle())
        .onTapGesture(perform: onSequential)
    }
}
