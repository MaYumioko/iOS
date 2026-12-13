import Foundation
import SwiftUI

enum AnswerStatus: String, Codable, Equatable {
    case unanswered
    case correct
    case partial
    case wrong
}

struct ScoringResult: Equatable {
    let points: Int
    let maxPoints: Int
    let status: AnswerStatus

    var isFullCorrect: Bool { status == .correct }
}

struct SubjectRatios: Codable, Equatable {
    var publicPercent: Int = 30
    var specBasicPercent: Int = 42
    var specLawPercent: Int = 28

    var isOfficialDefault: Bool {
        publicPercent == 30 && specBasicPercent == 42 && specLawPercent == 28
    }

    func withPublicPercent(_ newPublic: Int) -> SubjectRatios {
        let pub = min(max(newPublic, 0), 100)
        let remaining = 100 - pub
        if remaining == 0 {
            return SubjectRatios(publicPercent: 100, specBasicPercent: 0, specLawPercent: 0)
        }
        let oldSpecTotal = specBasicPercent + specLawPercent
        let basicShare = oldSpecTotal > 0 ? Double(specBasicPercent) / Double(oldSpecTotal) : 0.60
        let basic = min(max(Int(Double(remaining) * basicShare), 0), remaining)
        let law = remaining - basic
        return SubjectRatios(publicPercent: pub, specBasicPercent: basic, specLawPercent: law)
    }

    func withSpecBasicPercent(_ newBasic: Int) -> SubjectRatios {
        let maxBasic = max(100 - publicPercent, 0)
        let basic = min(max(newBasic, 0), maxBasic)
        let law = max(100 - publicPercent - basic, 0)
        return SubjectRatios(publicPercent: publicPercent, specBasicPercent: basic, specLawPercent: law)
    }

    func withSpecLawPercent(_ newLaw: Int) -> SubjectRatios {
        let maxLaw = max(100 - publicPercent, 0)
        let law = min(max(newLaw, 0), maxLaw)
        let basic = max(100 - publicPercent - law, 0)
        return SubjectRatios(publicPercent: publicPercent, specBasicPercent: basic, specLawPercent: law)
    }

    static let official = SubjectRatios(publicPercent: 30, specBasicPercent: 42, specLawPercent: 28)
    static let balanced = SubjectRatios(publicPercent: 34, specBasicPercent: 33, specLawPercent: 33)
    static let imageFocus = SubjectRatios(publicPercent: 50, specBasicPercent: 30, specLawPercent: 20)
    static let lawFocus = SubjectRatios(publicPercent: 20, specBasicPercent: 30, specLawPercent: 50)
    static let specOnly = SubjectRatios(publicPercent: 0, specBasicPercent: 60, specLawPercent: 40)
}

struct ExamConfig: Codable, Equatable {
    var title: String = "标准辐射安全模拟考"
    var totalQuestions: Int = 50
    var durationMinutes: Int = 60
    var publicPercent: Int = 30
    var specBasicPercent: Int = 42
    var specLawPercent: Int = 28
    var passPercent: Int = 75
    var prioritizeWeakQuestions: Bool = false
    var shuffleOptions: Bool = false
    var isFullBank: Bool = false
    var untimed: Bool = false

    var ratios: SubjectRatios {
        SubjectRatios(
            publicPercent: publicPercent,
            specBasicPercent: specBasicPercent,
            specLawPercent: specLawPercent
        )
    }

    func withRatios(_ r: SubjectRatios) -> ExamConfig {
        var copy = self
        copy.publicPercent = r.publicPercent
        copy.specBasicPercent = r.specBasicPercent
        copy.specLawPercent = r.specLawPercent
        return copy
    }

    static let standard = ExamConfig(
        title: "标准考核模拟卷（50题）",
        totalQuestions: 50,
        durationMinutes: 60,
        publicPercent: 30,
        specBasicPercent: 42,
        specLawPercent: 28,
        passPercent: 75
    )

    static let quick25 = ExamConfig(
        title: "快速模拟卷（25题）",
        totalQuestions: 25,
        durationMinutes: 30,
        publicPercent: 30,
        specBasicPercent: 42,
        specLawPercent: 28,
        passPercent: 75
    )

    static let full100 = ExamConfig(
        title: "强化冲刺卷（100题）",
        totalQuestions: 100,
        durationMinutes: 90,
        publicPercent: 30,
        specBasicPercent: 42,
        specLawPercent: 28,
        passPercent: 75
    )

    static let fullAll = ExamConfig(
        title: "全量通关模拟考（全部 623 题）",
        totalQuestions: 623,
        durationMinutes: 0,
        publicPercent: 33,
        specBasicPercent: 48,
        specLawPercent: 19,
        passPercent: 75,
        isFullBank: true,
        untimed: true
    )
}

struct ExamQuota: Equatable {
    let publicSingle: Int
    let publicMulti: Int
    let specBasicSingle: Int
    let specBasicMulti: Int
    let specLawSingle: Int
    let specLawMulti: Int

    var publicTotal: Int { publicSingle + publicMulti }
    var specBasicTotal: Int { specBasicSingle + specBasicMulti }
    var specLawTotal: Int { specLawSingle + specLawMulti }
    var singleTotal: Int { publicSingle + specBasicSingle + specLawSingle }
    var multiTotal: Int { publicMulti + specBasicMulti + specLawMulti }
    var totalQuestions: Int { singleTotal + multiTotal }
    var maxScore: Int { singleTotal * 2 + multiTotal * 4 }
    var publicPoints: Int { publicSingle * 2 + publicMulti * 4 }
    var specBasicPoints: Int { specBasicSingle * 2 + specBasicMulti * 4 }
    var specLawPoints: Int { specLawSingle * 2 + specLawMulti * 4 }
}

struct CategoryScoreSummary: Codable, Equatable, Identifiable {
    let categoryKey: String
    let totalQuestions: Int
    let fullCorrectCount: Int
    let partialCount: Int
    let wrongCount: Int
    let earnedPoints: Int
    let maxPoints: Int

    var id: String { categoryKey }
}

struct ExamRecord: Codable, Equatable, Identifiable {
    let id: String
    let timestampMillis: Int64
    let title: String
    let totalQuestions: Int
    let earnedScore: Int
    let maxScore: Int
    let passScore: Int
    let passed: Bool
    let durationSeconds: Int
    let singleCorrect: Int
    let singleTotal: Int
    let multiFullCorrect: Int
    let multiPartial: Int
    let multiTotal: Int
    let categoryBreakdown: [CategoryScoreSummary]
    let questionIds: [String]
    let userAnswers: [String: [String]]
    let optionOrders: [String: [String]]

    enum CodingKeys: String, CodingKey {
        case id, timestampMillis, title, totalQuestions, earnedScore, maxScore, passScore, passed
        case durationSeconds, singleCorrect, singleTotal, multiFullCorrect, multiPartial, multiTotal
        case categoryBreakdown, questionIds, userAnswers, optionOrders
    }

    init(
        id: String,
        timestampMillis: Int64,
        title: String,
        totalQuestions: Int,
        earnedScore: Int,
        maxScore: Int,
        passScore: Int,
        passed: Bool,
        durationSeconds: Int,
        singleCorrect: Int,
        singleTotal: Int,
        multiFullCorrect: Int,
        multiPartial: Int,
        multiTotal: Int,
        categoryBreakdown: [CategoryScoreSummary],
        questionIds: [String],
        userAnswers: [String: [String]],
        optionOrders: [String: [String]] = [:]
    ) {
        self.id = id
        self.timestampMillis = timestampMillis
        self.title = title
        self.totalQuestions = totalQuestions
        self.earnedScore = earnedScore
        self.maxScore = maxScore
        self.passScore = passScore
        self.passed = passed
        self.durationSeconds = durationSeconds
        self.singleCorrect = singleCorrect
        self.singleTotal = singleTotal
        self.multiFullCorrect = multiFullCorrect
        self.multiPartial = multiPartial
        self.multiTotal = multiTotal
        self.categoryBreakdown = categoryBreakdown
        self.questionIds = questionIds
        self.userAnswers = userAnswers
        self.optionOrders = optionOrders
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        timestampMillis = try c.decode(Int64.self, forKey: .timestampMillis)
        title = try c.decode(String.self, forKey: .title)
        totalQuestions = try c.decode(Int.self, forKey: .totalQuestions)
        earnedScore = try c.decode(Int.self, forKey: .earnedScore)
        maxScore = try c.decode(Int.self, forKey: .maxScore)
        passScore = try c.decode(Int.self, forKey: .passScore)
        passed = try c.decode(Bool.self, forKey: .passed)
        durationSeconds = try c.decode(Int.self, forKey: .durationSeconds)
        singleCorrect = try c.decode(Int.self, forKey: .singleCorrect)
        singleTotal = try c.decode(Int.self, forKey: .singleTotal)
        multiFullCorrect = try c.decode(Int.self, forKey: .multiFullCorrect)
        multiPartial = try c.decode(Int.self, forKey: .multiPartial)
        multiTotal = try c.decode(Int.self, forKey: .multiTotal)
        categoryBreakdown = try c.decodeIfPresent([CategoryScoreSummary].self, forKey: .categoryBreakdown) ?? []
        questionIds = try c.decodeIfPresent([String].self, forKey: .questionIds) ?? []
        userAnswers = try c.decodeIfPresent([String: [String]].self, forKey: .userAnswers) ?? [:]
        optionOrders = try c.decodeIfPresent([String: [String]].self, forKey: .optionOrders) ?? [:]
    }
}

enum ThemeMode: String, Codable, CaseIterable {
    case system
    case light
    case dark

    var displayName: String {
        switch self {
        case .system: return "跟随系统"
        case .light: return "浅色模式"
        case .dark: return "深色模式"
        }
    }

    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}

struct UserProgress: Codable, Equatable {
    var masteredIds: Set<String> = []
    var wrongCountMap: [String: Int] = [:]
    var favoriteIds: Set<String> = []
    var totalAttemptedCount: Int = 0
    var totalCorrectCount: Int = 0
    var lastIndexByDeck: [String: Int] = [:]
    var examHistory: [ExamRecord] = []
    var autoAdvanceOnCorrect: Bool = false
    var removeWrongWhenMastered: Bool = true
    var shuffleOptions: Bool = false
    var themeMode: ThemeMode = .system
    var subjectRatios: SubjectRatios = .official
    var smartPracticeCount: Int = 50
    var categoryPracticeLimit: Int = 0

    enum CodingKeys: String, CodingKey {
        case masteredIds, wrongCountMap, favoriteIds, totalAttemptedCount, totalCorrectCount
        case lastIndexByDeck, examHistory, autoAdvanceOnCorrect, removeWrongWhenMastered, shuffleOptions
        case themeMode, subjectRatios, smartPracticeCount, categoryPracticeLimit
    }

    init() {}

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        masteredIds = try c.decodeIfPresent(Set<String>.self, forKey: .masteredIds) ?? []
        wrongCountMap = try c.decodeIfPresent([String: Int].self, forKey: .wrongCountMap) ?? [:]
        favoriteIds = try c.decodeIfPresent(Set<String>.self, forKey: .favoriteIds) ?? []
        totalAttemptedCount = try c.decodeIfPresent(Int.self, forKey: .totalAttemptedCount) ?? 0
        totalCorrectCount = try c.decodeIfPresent(Int.self, forKey: .totalCorrectCount) ?? 0
        lastIndexByDeck = try c.decodeIfPresent([String: Int].self, forKey: .lastIndexByDeck) ?? [:]
        examHistory = try c.decodeIfPresent([ExamRecord].self, forKey: .examHistory) ?? []
        autoAdvanceOnCorrect = try c.decodeIfPresent(Bool.self, forKey: .autoAdvanceOnCorrect) ?? false
        removeWrongWhenMastered = try c.decodeIfPresent(Bool.self, forKey: .removeWrongWhenMastered) ?? true
        shuffleOptions = try c.decodeIfPresent(Bool.self, forKey: .shuffleOptions) ?? false
        themeMode = try c.decodeIfPresent(ThemeMode.self, forKey: .themeMode) ?? .system
        subjectRatios = try c.decodeIfPresent(SubjectRatios.self, forKey: .subjectRatios) ?? .official
        smartPracticeCount = try c.decodeIfPresent(Int.self, forKey: .smartPracticeCount) ?? 50
        categoryPracticeLimit = try c.decodeIfPresent(Int.self, forKey: .categoryPracticeLimit) ?? 0
    }
}
