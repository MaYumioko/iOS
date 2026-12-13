import Foundation
import SwiftUI

struct PracticeSessionState: Equatable {
    var deckKey: String = ""
    var title: String = ""
    var subtitle: String = ""
    var questions: [Question] = []
    var sourcePool: [Question] = []
    var isSmartWeighted: Bool = false
    var sessionRevision: Int = 0
    var currentIndex: Int = 0
    var studyMode: Bool = false
    var isExamReview: Bool = false
    var isWrongBookSession: Bool = false
    var pendingSelections: [String: Set<String>] = [:]
    var submittedAnswers: [String: Set<String>] = [:]
    var optionOrders: [String: [String]] = [:]
}

struct ExamSessionState: Equatable {
    var config: ExamConfig = .standard
    var questions: [Question] = []
    var currentIndex: Int = 0
    var answers: [String: Set<String>] = [:]
    var flaggedIds: Set<String> = []
    var optionOrders: [String: [String]] = [:]
    var remainingSeconds: Int = 3600
    var elapsedSeconds: Int = 0
    var isActive: Bool = false
    var isFinished: Bool = false
}

private final class ExamTimerHolder {
    var timer: Timer?
    deinit {
        timer?.invalidate()
    }
    func invalidate() {
        timer?.invalidate()
        timer = nil
    }
}

@MainActor
final class QuizViewModel: ObservableObject {
    @Published var isLoaded: Bool = false
    @Published var loadError: String? = nil
    @Published var stats: BankStats = BankStats()
    @Published var allQuestions: [Question] = []
    @Published var topicCounts: [String: Int] = [:]
    @Published var progress: UserProgress = UserProgress()
    @Published var practice: PracticeSessionState = PracticeSessionState()
    @Published var exam: ExamSessionState = ExamSessionState()
    @Published var latestExamRecord: ExamRecord? = nil

    // Full-screen presentation flags (safe across iOS 15-18)
    @Published var showPracticeCover: Bool = false
    @Published var showExamCover: Bool = false
    @Published var examCoverShowsResult: Bool = false

    private let repository = QuestionRepository()
    private let progressStore = ProgressStore()
    private let timerHolder = ExamTimerHolder()

    init() {
        loadInitialData()
    }

    private func loadInitialData() {
        do {
            let payload = try repository.loadQuestions()
            let saved = progressStore.load()
            self.stats = payload.stats
            self.allQuestions = payload.questions
            var counts: [String: Int] = [:]
            for q in payload.questions where !q.topic.isEmpty {
                counts[q.topic, default: 0] += 1
            }
            self.topicCounts = counts
            self.progress = saved
            self.latestExamRecord = saved.examHistory.first
            self.isLoaded = true
        } catch {
            self.loadError = error.localizedDescription
            self.isLoaded = true
        }
    }

    private func mutateProgress(_ transform: (inout UserProgress) -> Void) {
        var updated = progress
        transform(&updated)
        progress = updated
        progressStore.save(updated)
    }

    var categoryCaps: [Int] {
        [
            allQuestions.filter { $0.category == QuestionCategory.publicImage.key }.count,
            allQuestions.filter { $0.category == QuestionCategory.specBasic.key }.count,
            allQuestions.filter { $0.category == QuestionCategory.specLaw.key }.count,
        ]
    }

    // MARK: - Practice Sessions

    func startWeightedSmartPractice(deckSize: Int? = nil, studyMode: Bool = false) {
        let ratios = progress.subjectRatios
        let maxAvail = max(allQuestions.count, 1)
        let targetSize = min(max(deckSize ?? progress.smartPracticeCount, 1), maxAvail)
        let deck = QuizEngine.generateWeightedPracticeDeck(
            allQuestions: allQuestions,
            deckSize: targetSize,
            ratios: ratios,
            wrongIds: Set(progress.wrongCountMap.keys),
            masteredIds: progress.masteredIds
        )
        let orders = progress.shuffleOptions ? QuizEngine.generateOptionOrders(for: deck) : [:]
        practice = PracticeSessionState(
            deckKey: "weighted_smart",
            title: studyMode ? "智能背题（\(deck.count)题）" : "智能刷题（\(deck.count)题）",
            subtitle: "公共图片 \(ratios.publicPercent)% · 专业基础 \(ratios.specBasicPercent)% · 法律法规 \(ratios.specLawPercent)%",
            questions: deck,
            sourcePool: allQuestions,
            isSmartWeighted: true,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: 0,
            studyMode: studyMode,
            optionOrders: orders
        )
        showPracticeCover = true
    }

    func updateSubjectRatios(_ ratios: SubjectRatios) {
        mutateProgress { $0.subjectRatios = ratios }
    }

    func updateSmartPracticeCount(_ count: Int) {
        let maxAvail = max(allQuestions.count, 1)
        let safe = min(max(count, 1), maxAvail)
        mutateProgress { $0.smartPracticeCount = safe }
    }

    func updateCategoryPracticeLimit(_ limit: Int) {
        let maxAvail = max(allQuestions.count, 1)
        let safe = (limit <= 0 || limit >= maxAvail) ? 0 : min(max(limit, 1), maxAvail)
        mutateProgress { $0.categoryPracticeLimit = safe }
    }

    func startCategoryPractice(
        category: QuestionCategory?,
        typeFilter: TypeFilter = .all,
        shuffled: Bool = false,
        studyMode: Bool = false,
        resumeFromSaved: Bool = true,
        questionLimit: Int? = nil
    ) {
        var list = category != nil
            ? allQuestions.filter { $0.category == category!.key }
            : allQuestions

        switch typeFilter {
        case .all: break
        case .single: list = list.filter { $0.isSingle }
        case .multi: list = list.filter { $0.isMulti }
        }

        if shuffled {
            list.shuffle()
        }

        var baseDeckKey = "\(category?.key ?? "all")_\(typeFilter.rawValue)"
        if shuffled { baseDeckKey += "_rnd" }

        let savedIdx: Int
        if !shuffled && resumeFromSaved {
            let raw = progress.lastIndexByDeck[baseDeckKey] ?? 0
            savedIdx = min(max(raw, 0), max(list.count - 1, 0))
        } else {
            savedIdx = 0
        }

        let isLimited = (questionLimit ?? 0) > 0 && (questionLimit ?? 0) < list.count
        let pool: [Question]
        let activeQuestions: [Question]
        let startIndex: Int
        let deckKey: String

        if isLimited, let lim = questionLimit {
            if !shuffled && savedIdx > 0 && savedIdx < list.count {
                pool = Array(list[savedIdx...]) + Array(list[..<savedIdx])
            } else {
                pool = list
            }
            activeQuestions = Array(pool.prefix(lim))
            startIndex = 0
            deckKey = "\(baseDeckKey)_lim_\(lim)"
        } else {
            pool = list
            activeQuestions = list
            startIndex = savedIdx
            deckKey = baseDeckKey
        }

        var title = category?.shortName ?? "全库顺序刷题"
        if typeFilter != .all { title += " · \(typeFilter.label)" }
        if shuffled { title += "（随机）" }

        var subtitle = category?.weightDescription ?? "公共图片 + 专业基础 + 法律法规"
        if isLimited { subtitle += " · 本次 \(activeQuestions.count)/\(pool.count) 题" }

        let orders = progress.shuffleOptions ? QuizEngine.generateOptionOrders(for: activeQuestions) : [:]
        practice = PracticeSessionState(
            deckKey: deckKey,
            title: title,
            subtitle: subtitle,
            questions: activeQuestions,
            sourcePool: pool,
            isSmartWeighted: false,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: startIndex,
            studyMode: studyMode,
            optionOrders: orders
        )
        showPracticeCover = true
    }

    func startTopicPractice(
        topic: String,
        categoryFilter: QuestionCategory? = nil,
        studyMode: Bool = false,
        resumeFromSaved: Bool = true
    ) {
        let list = allQuestions.filter { q in
            q.topic == topic && (categoryFilter == nil || q.category == categoryFilter!.key)
        }
        let deckKey = "topic_\(topic)_\(categoryFilter?.key ?? "all")"
        let savedIdx: Int
        if resumeFromSaved && !studyMode {
            let raw = progress.lastIndexByDeck[deckKey] ?? 0
            savedIdx = min(max(raw, 0), max(list.count - 1, 0))
        } else {
            savedIdx = 0
        }
        var subtitle = "知识点专题"
        if let cat = categoryFilter { subtitle += " · \(cat.shortName)" }
        subtitle += " · 共 \(list.count) 题"

        let orders = progress.shuffleOptions ? QuizEngine.generateOptionOrders(for: list) : [:]
        practice = PracticeSessionState(
            deckKey: deckKey,
            title: topic,
            subtitle: subtitle,
            questions: list,
            sourcePool: list,
            isSmartWeighted: false,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: savedIdx,
            studyMode: studyMode,
            optionOrders: orders
        )
        showPracticeCover = true
    }

    func startWrongBookPractice(categoryFilter: QuestionCategory? = nil, studyMode: Bool = false) {
        let wrongMap = progress.wrongCountMap
        let list = allQuestions
            .filter { wrongMap[$0.id] != nil }
            .filter { categoryFilter == nil || $0.category == categoryFilter!.key }
            .sorted { (wrongMap[$0.id] ?? 0) > (wrongMap[$1.id] ?? 0) }

        let orders = progress.shuffleOptions ? QuizEngine.generateOptionOrders(for: list) : [:]
        practice = PracticeSessionState(
            deckKey: "wrong_book_\(categoryFilter?.key ?? "all")",
            title: "错题重练" + (categoryFilter.map { " · \($0.shortName)" } ?? ""),
            subtitle: progress.removeWrongWhenMastered ? "答对自动移出错题本" : "共 \(list.count) 道高频错题",
            questions: list,
            sourcePool: list,
            isSmartWeighted: false,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: 0,
            studyMode: studyMode,
            isWrongBookSession: true,
            optionOrders: orders
        )
        showPracticeCover = true
    }

    func startFavoritesPractice(categoryFilter: QuestionCategory? = nil, studyMode: Bool = false) {
        let favs = progress.favoriteIds
        let list = allQuestions
            .filter { favs.contains($0.id) }
            .filter { categoryFilter == nil || $0.category == categoryFilter!.key }

        let orders = progress.shuffleOptions ? QuizEngine.generateOptionOrders(for: list) : [:]
        practice = PracticeSessionState(
            deckKey: "favorites_\(categoryFilter?.key ?? "all")",
            title: "收藏专练" + (categoryFilter.map { " · \($0.shortName)" } ?? ""),
            subtitle: "共 \(list.count) 道已收藏试题",
            questions: list,
            sourcePool: list,
            isSmartWeighted: false,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: 0,
            studyMode: studyMode,
            optionOrders: orders
        )
        showPracticeCover = true
    }

    func openSingleQuestionPreview(question: Question, contextList: [Question]? = nil, title: String = "题目详情") {
        let list = (contextList?.isEmpty == false) ? contextList! : [question]
        let idx = list.firstIndex(where: { $0.id == question.id }) ?? 0
        practice = PracticeSessionState(
            deckKey: "preview_\(question.id)",
            title: title,
            subtitle: question.questionCategory.displayName,
            questions: list,
            sourcePool: list,
            isSmartWeighted: false,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: idx,
            studyMode: true
        )
        showPracticeCover = true
    }

    func openExamReview(record: ExamRecord, onlyIncorrect: Bool = false) {
        let allQs = repository.getQuestionsByIds(record.questionIds)
        let filtered: [Question]
        if onlyIncorrect {
            filtered = allQs.filter { q in
                let userSel = Set(record.userAnswers[q.id] ?? [])
                return QuizEngine.scoreQuestion(q, selected: userSel).status != .correct
            }
        } else {
            filtered = allQs
        }
        var submitted: [String: Set<String>] = [:]
        for q in filtered {
            submitted[q.id] = Set(record.userAnswers[q.id] ?? [])
        }
        practice = PracticeSessionState(
            deckKey: "review_\(record.id)",
            title: onlyIncorrect ? "错题解析 · \(record.title)" : "试卷解析 · \(record.title)",
            subtitle: "得分 \(record.earnedScore)/\(record.maxScore) 分",
            questions: filtered,
            sourcePool: filtered,
            isSmartWeighted: false,
            sessionRevision: practice.sessionRevision + 1,
            currentIndex: 0,
            studyMode: false,
            isExamReview: true,
            submittedAnswers: submitted,
            optionOrders: record.optionOrders
        )
        showExamCover = false
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.15) {
            self.showPracticeCover = true
        }
    }

    func resizeCurrentPracticeDeck(_ newCount: Int) {
        if practice.isExamReview || practice.deckKey.hasPrefix("preview_") { return }

        if practice.isSmartWeighted {
            let maxAvail = max(allQuestions.count, 1)
            let safeCount = min(max(newCount, 1), maxAvail)
            let ratios = progress.subjectRatios
            let deck = QuizEngine.generateWeightedPracticeDeck(
                allQuestions: allQuestions,
                deckSize: safeCount,
                ratios: ratios,
                wrongIds: Set(progress.wrongCountMap.keys),
                masteredIds: progress.masteredIds
            )
            mutateProgress { $0.smartPracticeCount = safeCount }
            practice.title = practice.studyMode ? "智能背题（\(deck.count)题）" : "智能刷题（\(deck.count)题）"
            practice.subtitle = "公共图片 \(ratios.publicPercent)% · 专业基础 \(ratios.specBasicPercent)% · 法律法规 \(ratios.specLawPercent)%"
            practice.questions = deck
            practice.sourcePool = allQuestions
            practice.sessionRevision += 1
            practice.currentIndex = 0
            practice.pendingSelections = [:]
            practice.submittedAnswers = [:]
            practice.optionOrders = progress.shuffleOptions ? QuizEngine.generateOptionOrders(for: deck) : [:]
            return
        }

        let pool = practice.sourcePool.isEmpty ? practice.questions : practice.sourcePool
        if pool.isEmpty { return }
        let safeCount = min(max(newCount, 1), pool.count)
        if safeCount == practice.questions.count { return }

        let resized: [Question]
        if safeCount < practice.questions.count {
            resized = Array(practice.questions.prefix(safeCount))
        } else {
            let existingIds = Set(practice.questions.map { $0.id })
            let extras = pool.filter { !existingIds.contains($0.id) }
            resized = Array((practice.questions + extras).prefix(safeCount))
        }
        let keptIds = Set(resized.map { $0.id })
        var nextOrders: [String: [String]] = [:]
        if progress.shuffleOptions {
            for q in resized {
                nextOrders[q.id] = practice.optionOrders[q.id] ?? QuizEngine.generateShuffledOptionOrder(for: q)
            }
        }
        practice.questions = resized
        practice.sourcePool = pool
        practice.sessionRevision += 1
        practice.currentIndex = min(max(practice.currentIndex, 0), max(resized.count - 1, 0))
        practice.pendingSelections = practice.pendingSelections.filter { keptIds.contains($0.key) }
        practice.submittedAnswers = practice.submittedAnswers.filter { keptIds.contains($0.key) }
        practice.optionOrders = nextOrders
    }

    func setPracticeIndex(_ index: Int) {
        let maxIdx = max(practice.questions.count - 1, 0)
        let safeIdx = min(max(index, 0), maxIdx)
        practice.currentIndex = safeIdx
        let key = practice.deckKey
        if !key.isEmpty && !practice.isExamReview && !key.hasPrefix("weighted_") && !key.hasPrefix("preview_") && !key.contains("_lim_") {
            mutateProgress { $0.lastIndexByDeck[key] = safeIdx }
        }
    }

    func togglePracticeStudyMode() {
        if practice.isExamReview { return }
        practice.studyMode.toggle()
    }

    func selectPracticeOption(question: Question, optionLabel: String) {
        if practice.studyMode || practice.isExamReview { return }
        if practice.submittedAnswers[question.id] != nil { return }

        if question.isSingle {
            submitPracticeAnswer(question: question, selected: [optionLabel])
        } else {
            var current = practice.pendingSelections[question.id] ?? []
            if current.contains(optionLabel) {
                current.remove(optionLabel)
            } else {
                current.insert(optionLabel)
            }
            practice.pendingSelections[question.id] = current
        }
    }

    func submitMultiPracticeAnswer(question: Question) {
        let selected = practice.pendingSelections[question.id] ?? []
        if selected.isEmpty { return }
        submitPracticeAnswer(question: question, selected: selected)
    }

    private func submitPracticeAnswer(question: Question, selected: Set<String>) {
        let result = QuizEngine.scoreQuestion(question, selected: selected)
        let isCorrect = result.status == .correct
        let isWrongSession = practice.isWrongBookSession

        mutateProgress { p in
            if isCorrect {
                p.masteredIds.insert(question.id)
                if isWrongSession && p.removeWrongWhenMastered {
                    p.wrongCountMap.removeValue(forKey: question.id)
                }
            } else {
                p.wrongCountMap[question.id, default: 0] += 1
                p.masteredIds.remove(question.id)
            }
            p.totalAttemptedCount += 1
            if isCorrect { p.totalCorrectCount += 1 }
        }

        practice.submittedAnswers[question.id] = selected
        practice.pendingSelections.removeValue(forKey: question.id)
    }

    func redoPracticeQuestion(_ questionId: String) {
        if practice.isExamReview { return }
        practice.submittedAnswers.removeValue(forKey: questionId)
        practice.pendingSelections.removeValue(forKey: questionId)
        if progress.shuffleOptions, let q = practice.questions.first(where: { $0.id == questionId }) {
            practice.optionOrders[questionId] = QuizEngine.generateShuffledOptionOrder(for: q)
        }
    }

    // MARK: - Mock Exam Mode

    func startMockExam(_ config: ExamConfig) {
        stopExamTimer()
        let qs = QuizEngine.generateExamQuestions(
            allQuestions: allQuestions,
            config: config,
            wrongIds: Set(progress.wrongCountMap.keys),
            masteredIds: progress.masteredIds
        )
        let orders = config.shuffleOptions ? QuizEngine.generateOptionOrders(for: qs) : [:]
        let totalSec = config.untimed ? 0 : config.durationMinutes * 60
        exam = ExamSessionState(
            config: config,
            questions: qs,
            currentIndex: 0,
            answers: [:],
            flaggedIds: [],
            optionOrders: orders,
            remainingSeconds: totalSec,
            elapsedSeconds: 0,
            isActive: true,
            isFinished: false
        )
        examCoverShowsResult = false
        showExamCover = true
        startExamTimer()
    }

    private func startExamTimer() {
        stopExamTimer()
        timerHolder.timer = Timer.scheduledTimer(withTimeInterval: 1.0, repeats: true) { [weak self] _ in
            Task { @MainActor [weak self] in
                self?.tickExamTimer()
            }
        }
    }

    private func stopExamTimer() {
        timerHolder.invalidate()
    }

    private func tickExamTimer() {
        guard exam.isActive && !exam.isFinished else {
            stopExamTimer()
            return
        }
        exam.elapsedSeconds += 1
        if !exam.config.untimed {
            let nextRemaining = max(exam.remainingSeconds - 1, 0)
            exam.remainingSeconds = nextRemaining
            if nextRemaining == 0 {
                submitMockExam()
            }
        }
    }

    func setExamIndex(_ index: Int) {
        let maxIdx = max(exam.questions.count - 1, 0)
        exam.currentIndex = min(max(index, 0), maxIdx)
    }

    func selectExamOption(question: Question, optionLabel: String) {
        guard exam.isActive && !exam.isFinished else { return }
        var current = exam.answers[question.id] ?? []
        if question.isSingle {
            current = [optionLabel]
        } else {
            if current.contains(optionLabel) {
                current.remove(optionLabel)
            } else {
                current.insert(optionLabel)
            }
        }
        if current.isEmpty {
            exam.answers.removeValue(forKey: question.id)
        } else {
            exam.answers[question.id] = current
        }
    }

    func toggleExamFlag(_ questionId: String) {
        if exam.flaggedIds.contains(questionId) {
            exam.flaggedIds.remove(questionId)
        } else {
            exam.flaggedIds.insert(questionId)
        }
    }

    func abandonMockExam() {
        stopExamTimer()
        exam = ExamSessionState()
        examCoverShowsResult = false
        showExamCover = false
    }

    @discardableResult
    func submitMockExam() -> ExamRecord? {
        stopExamTimer()
        guard !exam.questions.isEmpty else { return latestExamRecord }

        let record = QuizEngine.gradeExam(
            examId: UUID().uuidString,
            timestampMillis: Int64(Date().timeIntervalSince1970 * 1000),
            config: exam.config,
            questions: exam.questions,
            userAnswers: exam.answers,
            durationSeconds: max(exam.elapsedSeconds, 1),
            optionOrders: exam.optionOrders
        )

        let examQs = exam.questions
        let examAns = exam.answers

        mutateProgress { p in
            var attemptedDelta = 0
            var correctDelta = 0
            for q in examQs {
                let sel = examAns[q.id] ?? []
                let res = QuizEngine.scoreQuestion(q, selected: sel)
                if !sel.isEmpty { attemptedDelta += 1 }
                if res.status == .correct {
                    correctDelta += 1
                    p.masteredIds.insert(q.id)
                } else {
                    p.wrongCountMap[q.id, default: 0] += 1
                    p.masteredIds.remove(q.id)
                }
            }
            p.totalAttemptedCount += attemptedDelta
            p.totalCorrectCount += correctDelta
            p.examHistory = Array(([record] + p.examHistory).prefix(50))
        }

        exam.isActive = false
        exam.isFinished = true
        latestExamRecord = record
        examCoverShowsResult = true
        return record
    }

    func openExamRecordResult(_ record: ExamRecord) {
        latestExamRecord = record
        examCoverShowsResult = true
        showExamCover = true
    }

    // MARK: - Favorites, Wrong Book, Settings, Search

    func toggleFavorite(_ questionId: String) {
        mutateProgress { p in
            if p.favoriteIds.contains(questionId) {
                p.favoriteIds.remove(questionId)
            } else {
                p.favoriteIds.insert(questionId)
            }
        }
    }

    func removeFromWrongBook(_ questionId: String) {
        mutateProgress { $0.wrongCountMap.removeValue(forKey: questionId) }
    }

    func clearWrongBook() {
        mutateProgress { $0.wrongCountMap = [:] }
    }

    func setRemoveWrongWhenMastered(_ enabled: Bool) {
        mutateProgress { $0.removeWrongWhenMastered = enabled }
    }

    func setShuffleOptions(_ enabled: Bool) {
        mutateProgress { $0.shuffleOptions = enabled }
        if !practice.questions.isEmpty && !practice.isExamReview && !practice.deckKey.hasPrefix("preview_") {
            practice.optionOrders = enabled ? QuizEngine.generateOptionOrders(for: practice.questions) : [:]
        }
    }

    func toggleShuffleOptions() {
        setShuffleOptions(!progress.shuffleOptions)
    }

    func cycleThemeMode() {
        mutateProgress { p in
            switch p.themeMode {
            case .system: p.themeMode = .light
            case .light: p.themeMode = .dark
            case .dark: p.themeMode = .system
            }
        }
    }

    func deleteExamRecord(_ recordId: String) {
        mutateProgress { p in
            p.examHistory.removeAll { $0.id == recordId }
        }
    }

    func resetAllProgress() {
        stopExamTimer()
        progressStore.clearAll()
        progress = UserProgress()
        latestExamRecord = nil
    }

    func searchQuestions(query: String, categoryFilter: QuestionCategory?) -> [Question] {
        repository.search(query: query, categoryFilter: categoryFilter)
    }
}
