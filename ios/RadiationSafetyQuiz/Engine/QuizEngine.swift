import Foundation

struct QuizEngine {

    private static let displayLabels = ["A", "B", "C", "D", "E", "F", "G", "H"]

    private static func displayLabel(for index: Int) -> String {
        if index >= 0 && index < displayLabels.count {
            return displayLabels[index]
        }
        return String(UnicodeScalar(65 + index) ?? UnicodeScalar(65)!)
    }

    static func isTailAnchorOption(_ option: QuestionOption) -> Bool {
        if let img = option.image, !img.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            return false
        }
        let trimmed = option.text.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.hasPrefix("以上") || trimmed.hasPrefix("上述")
    }

    static func generateShuffledOptionOrder(for question: Question) -> [String] {
        let originalLabels = question.options.map { $0.label }
        if originalLabels.count <= 1 { return originalLabels }

        var splitIndex = question.options.count
        while splitIndex > 0 && isTailAnchorOption(question.options[splitIndex - 1]) {
            splitIndex -= 1
        }
        let shufflable = Array(originalLabels[..<splitIndex])
        let pinnedTail = Array(originalLabels[splitIndex...])

        if shufflable.count <= 1 { return originalLabels }

        var shuffled = shufflable.shuffled()
        var attempts = 0
        while shuffled == shufflable && attempts < 8 {
            shuffled = shufflable.shuffled()
            attempts += 1
        }
        if shuffled == shufflable {
            shuffled = Array(shufflable.dropFirst()) + [shufflable[0]]
        }
        return shuffled + pinnedTail
    }

    static func generateOptionOrders(for questions: [Question]) -> [String: [String]] {
        var result: [String: [String]] = [:]
        result.reserveCapacity(questions.count)
        for q in questions {
            result[q.id] = generateShuffledOptionOrder(for: q)
        }
        return result
    }

    static func resolveQuestionOptions(
        _ question: Question,
        optionOrder: [String]? = nil
    ) -> ResolvedQuestionOptions {
        let originalLabels = question.options.map { $0.label }
        var optionByLabel: [String: QuestionOption] = [:]
        for opt in question.options {
            optionByLabel[opt.label] = opt
        }

        let validOrder: Bool
        if let order = optionOrder,
           order.count == question.options.count,
           Set(order) == Set(originalLabels) {
            validOrder = true
        } else {
            validOrder = false
        }

        let effectiveOrder = validOrder ? optionOrder! : originalLabels
        let isShuffled = validOrder && effectiveOrder != originalLabels

        var origToDisp: [String: String] = [:]
        var dispToOrig: [String: String] = [:]
        var displayed: [DisplayedOption] = []
        displayed.reserveCapacity(effectiveOrder.count)

        for (idx, origLabel) in effectiveOrder.enumerated() {
            guard let opt = optionByLabel[origLabel] else { continue }
            let dispLabel = isShuffled ? displayLabel(for: idx) : opt.label
            origToDisp[opt.label] = dispLabel
            dispToOrig[dispLabel] = opt.label
            displayed.append(
                DisplayedOption(
                    displayLabel: dispLabel,
                    originalLabel: opt.label,
                    text: opt.text,
                    image: opt.image
                )
            )
        }

        return ResolvedQuestionOptions(
            options: displayed,
            isShuffled: isShuffled,
            originalToDisplay: origToDisp,
            displayToOriginal: dispToOrig
        )
    }

    static func scoreQuestion(_ question: Question, selected: Set<String>) -> ScoringResult {
        let maxPts = question.maxPoints
        if selected.isEmpty {
            return ScoringResult(points: 0, maxPoints: maxPts, status: .unanswered)
        }
        let correctSet = question.answerSet
        if question.isSingle {
            if selected == correctSet {
                return ScoringResult(points: 2, maxPoints: 2, status: .correct)
            } else {
                return ScoringResult(points: 0, maxPoints: 2, status: .wrong)
            }
        } else {
            let hasWrongChoice = selected.contains { !correctSet.contains($0) }
            if hasWrongChoice {
                return ScoringResult(points: 0, maxPoints: 4, status: .wrong)
            } else if selected.count == correctSet.count {
                return ScoringResult(points: 4, maxPoints: 4, status: .correct)
            } else {
                return ScoringResult(points: min(selected.count, 3), maxPoints: 4, status: .partial)
            }
        }
    }

    private static func distributeCounts(total: Int, ratios: SubjectRatios, caps: [Int]) -> [Int] {
        let rawWeights = [
            max(ratios.publicPercent, 0),
            max(ratios.specBasicPercent, 0),
            max(ratios.specLawPercent, 0),
        ]
        let rawSum = rawWeights.reduce(0, +)
        let effectiveWeights = rawSum > 0 ? rawWeights : [30, 42, 28]
        let weightSum = effectiveWeights.reduce(0, +)

        let exact = (0..<3).map { i in
            Double(total) * Double(effectiveWeights[i]) / Double(weightSum)
        }
        var counts = (0..<3).map { i in
            min(Int(floor(exact[i])), caps[i])
        }
        let remainders = (0..<3).map { i in
            exact[i] - floor(exact[i])
        }

        let totalCap = caps.reduce(0, +)
        var remaining = min(total, totalCap) - counts.reduce(0, +)

        let remainderOrder = (0..<3).sorted { remainders[$0] > remainders[$1] }
        for idx in remainderOrder {
            if remaining <= 0 { break }
            if effectiveWeights[idx] > 0 && counts[idx] < caps[idx] {
                counts[idx] += 1
                remaining -= 1
            }
        }

        let weightOrder = (0..<3).sorted { effectiveWeights[$0] > effectiveWeights[$1] }
        while remaining > 0 {
            var allocated = false
            for idx in weightOrder {
                if remaining <= 0 { break }
                if effectiveWeights[idx] > 0 && counts[idx] < caps[idx] {
                    counts[idx] += 1
                    remaining -= 1
                    allocated = true
                }
            }
            if !allocated {
                for idx in 0..<3 {
                    if remaining <= 0 { break }
                    if counts[idx] < caps[idx] {
                        counts[idx] += 1
                        remaining -= 1
                        allocated = true
                    }
                }
            }
            if !allocated { break }
        }
        return counts
    }

    static func computeExamQuota(_ config: ExamConfig) -> ExamQuota {
        if config.isFullBank {
            return ExamQuota(
                publicSingle: 94,
                publicMulti: 110,
                specBasicSingle: 217,
                specBasicMulti: 80,
                specLawSingle: 68,
                specLawMulti: 54
            )
        }
        let n = min(max(config.totalQuestions, 10), 120)
        if n == 50 && config.ratios.isOfficialDefault {
            return ExamQuota(
                publicSingle: 12,
                publicMulti: 3,
                specBasicSingle: 17,
                specBasicMulti: 4,
                specLawSingle: 11,
                specLawMulti: 3
            )
        }
        if n == 100 && config.ratios.isOfficialDefault {
            return ExamQuota(
                publicSingle: 24,
                publicMulti: 6,
                specBasicSingle: 34,
                specBasicMulti: 8,
                specLawSingle: 22,
                specLawMulti: 6
            )
        }

        let maxSingles = [94, 217, 68]
        let maxMultis = [110, 80, 54]
        let caps = (0..<3).map { maxSingles[$0] + maxMultis[$0] }
        let totals = distributeCounts(total: n, ratios: config.ratios, caps: caps)

        let targetTotalMulti = Int((Double(n) * 0.20).rounded())
        var multis = (0..<3).map { i -> Int in
            let minMultiRequired = max(totals[i] - maxSingles[i], 0)
            let maxMultiAllowed = min(totals[i], maxMultis[i])
            let raw = Int((Double(totals[i]) * 0.20).rounded())
            return min(max(raw, minMultiRequired), maxMultiAllowed)
        }

        var diff = targetTotalMulti - multis.reduce(0, +)
        let byTotalOrder = (0..<3).sorted { totals[$0] > totals[$1] }
        while diff != 0 {
            var changed = false
            for i in byTotalOrder {
                if diff == 0 { break }
                let minM = max(totals[i] - maxSingles[i], 0)
                let maxM = min(totals[i], maxMultis[i])
                if diff > 0 && multis[i] < maxM {
                    multis[i] += 1
                    diff -= 1
                    changed = true
                } else if diff < 0 && multis[i] > minM {
                    multis[i] -= 1
                    diff += 1
                    changed = true
                }
            }
            if !changed { break }
        }

        let singles = (0..<3).map { totals[$0] - multis[$0] }
        return ExamQuota(
            publicSingle: singles[0],
            publicMulti: multis[0],
            specBasicSingle: singles[1],
            specBasicMulti: multis[1],
            specLawSingle: singles[2],
            specLawMulti: multis[2]
        )
    }

    static func generateExamQuestions(
        allQuestions: [Question],
        config: ExamConfig,
        wrongIds: Set<String> = [],
        masteredIds: Set<String> = []
    ) -> [Question] {
        if config.isFullBank {
            let allSingles = allQuestions.filter { $0.isSingle }
            let allMultis = allQuestions.filter { $0.isMulti }
            if config.prioritizeWeakQuestions {
                func orderWeakFirst(_ list: [Question]) -> [Question] {
                    let wrong = list.filter { wrongIds.contains($0.id) }.shuffled()
                    let unseen = list.filter { !wrongIds.contains($0.id) && !masteredIds.contains($0.id) }.shuffled()
                    let mastered = list.filter { !wrongIds.contains($0.id) && masteredIds.contains($0.id) }.shuffled()
                    return wrong + unseen + mastered
                }
                return orderWeakFirst(allSingles) + orderWeakFirst(allMultis)
            } else {
                return allSingles.shuffled() + allMultis.shuffled()
            }
        }

        let quota = computeExamQuota(config)

        func pickFrom(category: QuestionCategory, isMulti: Bool, count: Int) -> [Question] {
            let pool = allQuestions.filter { $0.category == category.key && $0.isMulti == isMulti }
            if pool.count <= count { return pool.shuffled() }
            if config.prioritizeWeakQuestions {
                let wrongPool = pool.filter { wrongIds.contains($0.id) }.shuffled()
                let unseenPool = pool.filter { !wrongIds.contains($0.id) && !masteredIds.contains($0.id) }.shuffled()
                let masteredPool = pool.filter { !wrongIds.contains($0.id) && masteredIds.contains($0.id) }.shuffled()
                return Array((wrongPool + unseenPool + masteredPool).prefix(count))
            } else {
                return Array(pool.shuffled().prefix(count))
            }
        }

        let singles = (
            pickFrom(category: .publicImage, isMulti: false, count: quota.publicSingle) +
            pickFrom(category: .specBasic, isMulti: false, count: quota.specBasicSingle) +
            pickFrom(category: .specLaw, isMulti: false, count: quota.specLawSingle)
        ).shuffled()

        let multis = (
            pickFrom(category: .publicImage, isMulti: true, count: quota.publicMulti) +
            pickFrom(category: .specBasic, isMulti: true, count: quota.specBasicMulti) +
            pickFrom(category: .specLaw, isMulti: true, count: quota.specLawMulti)
        ).shuffled()

        return singles + multis
    }

    static func computeWeightedPracticeCounts(
        deckSize: Int,
        ratios: SubjectRatios = .official,
        caps: [Int] = [204, 297, 122]
    ) -> [Int] {
        let totalCap = caps.reduce(0, +)
        if totalCap <= 0 { return [0, 0, 0] }
        let safeSize = min(max(deckSize, 1), totalCap)
        return distributeCounts(total: safeSize, ratios: ratios, caps: caps)
    }

    static func generateWeightedPracticeDeck(
        allQuestions: [Question],
        deckSize: Int = 50,
        ratios: SubjectRatios = .official,
        wrongIds: Set<String> = [],
        masteredIds: Set<String> = []
    ) -> [Question] {
        if allQuestions.isEmpty { return [] }
        let caps = [
            allQuestions.filter { $0.category == QuestionCategory.publicImage.key }.count,
            allQuestions.filter { $0.category == QuestionCategory.specBasic.key }.count,
            allQuestions.filter { $0.category == QuestionCategory.specLaw.key }.count,
        ]
        let counts = computeWeightedPracticeCounts(deckSize: deckSize, ratios: ratios, caps: caps)

        func pickSmart(category: QuestionCategory, count: Int) -> [Question] {
            if count <= 0 { return [] }
            let pool = allQuestions.filter { $0.category == category.key }
            let wrong = pool.filter { wrongIds.contains($0.id) }.shuffled()
            let unseen = pool.filter { !wrongIds.contains($0.id) && !masteredIds.contains($0.id) }.shuffled()
            let mastered = pool.filter { !wrongIds.contains($0.id) && masteredIds.contains($0.id) }.shuffled()
            let maxWrong = max(Int((Double(count) * 0.35).rounded()), 1)

            var picked: [Question] = []
            picked.append(contentsOf: wrong.prefix(maxWrong))
            let rem1 = count - picked.count
            if rem1 > 0 { picked.append(contentsOf: unseen.prefix(rem1)) }
            let rem2 = count - picked.count
            if rem2 > 0 { picked.append(contentsOf: wrong.dropFirst(maxWrong).prefix(rem2)) }
            let rem3 = count - picked.count
            if rem3 > 0 { picked.append(contentsOf: mastered.prefix(rem3)) }
            return Array(picked.prefix(count))
        }

        let combined =
            pickSmart(category: .publicImage, count: counts[0]) +
            pickSmart(category: .specBasic, count: counts[1]) +
            pickSmart(category: .specLaw, count: counts[2])
        return combined.shuffled()
    }

    static func gradeExam(
        examId: String,
        timestampMillis: Int64,
        config: ExamConfig,
        questions: [Question],
        userAnswers: [String: Set<String>],
        durationSeconds: Int,
        optionOrders: [String: [String]] = [:]
    ) -> ExamRecord {
        var earnedScore = 0
        var maxScore = 0
        var singleCorrect = 0
        var singleTotal = 0
        var multiFullCorrect = 0
        var multiPartial = 0
        var multiTotal = 0

        var resultsById: [String: ScoringResult] = [:]
        for q in questions {
            let sel = userAnswers[q.id] ?? []
            let res = scoreQuestion(q, selected: sel)
            resultsById[q.id] = res
            earnedScore += res.points
            maxScore += res.maxPoints
            if q.isSingle {
                singleTotal += 1
                if res.status == .correct { singleCorrect += 1 }
            } else {
                multiTotal += 1
                if res.status == .correct { multiFullCorrect += 1 }
                else if res.status == .partial { multiPartial += 1 }
            }
        }

        var breakdown: [CategoryScoreSummary] = []
        for cat in QuestionCategory.allCases {
            let catQuestions = questions.filter { $0.category == cat.key }
            if catQuestions.isEmpty { continue }
            var full = 0
            var partial = 0
            var wrong = 0
            var catEarned = 0
            var catMax = 0
            for q in catQuestions {
                guard let res = resultsById[q.id] else { continue }
                catEarned += res.points
                catMax += res.maxPoints
                switch res.status {
                case .correct: full += 1
                case .partial: partial += 1
                case .wrong, .unanswered: wrong += 1
                }
            }
            breakdown.append(
                CategoryScoreSummary(
                    categoryKey: cat.key,
                    totalQuestions: catQuestions.count,
                    fullCorrectCount: full,
                    partialCount: partial,
                    wrongCount: wrong,
                    earnedPoints: catEarned,
                    maxPoints: catMax
                )
            )
        }

        let passScore = Int(ceil(Double(maxScore) * (Double(config.passPercent) / 100.0)))
        var answerSnapshot: [String: [String]] = [:]
        for q in questions {
            answerSnapshot[q.id] = Array(userAnswers[q.id] ?? []).sorted()
        }

        let qIdSet = Set(questions.map { $0.id })
        let filteredOrders = optionOrders.filter { qIdSet.contains($0.key) }

        return ExamRecord(
            id: examId,
            timestampMillis: timestampMillis,
            title: config.title,
            totalQuestions: questions.count,
            earnedScore: earnedScore,
            maxScore: maxScore,
            passScore: passScore,
            passed: earnedScore >= passScore,
            durationSeconds: durationSeconds,
            singleCorrect: singleCorrect,
            singleTotal: singleTotal,
            multiFullCorrect: multiFullCorrect,
            multiPartial: multiPartial,
            multiTotal: multiTotal,
            categoryBreakdown: breakdown,
            questionIds: questions.map { $0.id },
            userAnswers: answerSnapshot,
            optionOrders: filteredOrders
        )
    }
}
