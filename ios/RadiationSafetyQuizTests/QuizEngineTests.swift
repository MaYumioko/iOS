import XCTest
@testable import RadiationSafetyQuiz

final class QuizEngineTests: XCTestCase {

    private func buildSyntheticBank() -> [Question] {
        var list: [Question] = []
        func add(_ cat: QuestionCategory, _ bank: String, singleCount: Int, multiCount: Int) {
            for i in 1...singleCount {
                list.append(
                    Question(
                        id: "\(cat.key)_s_\(i)",
                        number: i,
                        bank: bank,
                        category: cat.key,
                        type: "single",
                        stem: "Sample single \(i)",
                        options: ["A", "B", "C", "D"].map { QuestionOption(label: $0, text: "Opt \($0)") },
                        answer: ["A"]
                    )
                )
            }
            for i in 1...multiCount {
                list.append(
                    Question(
                        id: "\(cat.key)_m_\(i)",
                        number: singleCount + i,
                        bank: bank,
                        category: cat.key,
                        type: "multi",
                        stem: "Sample multi \(i)",
                        options: ["A", "B", "C", "D"].map { QuestionOption(label: $0, text: "Opt \($0)") },
                        answer: ["A", "B", "C"]
                    )
                )
            }
        }
        add(.publicImage, "public", singleCount: 94, multiCount: 110)
        add(.specBasic, "specialized", singleCount: 217, multiCount: 80)
        add(.specLaw, "specialized", singleCount: 68, multiCount: 54)
        return list
    }

    func testStandardExamMaintainsExactOfficialRatiosAnd120Points() {
        let bank = buildSyntheticBank()
        let exam = QuizEngine.generateExamQuestions(allQuestions: bank, config: .standard)

        XCTAssertEqual(exam.count, 50)
        XCTAssertEqual(Set(exam.map { $0.id }).count, 50)

        let pub = exam.filter { $0.category == QuestionCategory.publicImage.key }
        let basic = exam.filter { $0.category == QuestionCategory.specBasic.key }
        let law = exam.filter { $0.category == QuestionCategory.specLaw.key }

        XCTAssertEqual(pub.count, 15)
        XCTAssertEqual(pub.reduce(0) { $0 + $1.maxPoints }, 36)
        XCTAssertEqual(basic.count, 21)
        XCTAssertEqual(basic.reduce(0) { $0 + $1.maxPoints }, 50)
        XCTAssertEqual(law.count, 14)
        XCTAssertEqual(law.reduce(0) { $0 + $1.maxPoints }, 34)

        XCTAssertEqual(exam.filter { $0.isSingle }.count, 40)
        XCTAssertEqual(exam.filter { $0.isMulti }.count, 10)
        XCTAssertEqual(exam.reduce(0) { $0 + $1.maxPoints }, 120)

        let graded = QuizEngine.gradeExam(
            examId: "std_120",
            timestampMillis: 1,
            config: .standard,
            questions: exam,
            userAnswers: [:],
            durationSeconds: 60
        )
        XCTAssertEqual(graded.maxScore, 120)
        XCTAssertEqual(graded.passScore, 90)
        XCTAssertFalse(graded.passed)

        var answers90: [String: Set<String>] = [:]
        for q in exam.prefix(40) { answers90[q.id] = q.answerSet } // 80 pts
        answers90[exam[40].id] = exam[40].answerSet // +4 = 84
        answers90[exam[41].id] = exam[41].answerSet // +4 = 88
        answers90[exam[42].id] = Set(["A", "B"]) // +2 partial = 90
        let graded90 = QuizEngine.gradeExam(
            examId: "std_90",
            timestampMillis: 2,
            config: .standard,
            questions: exam,
            userAnswers: answers90,
            durationSeconds: 60
        )
        XCTAssertEqual(graded90.earnedScore, 90)
        XCTAssertTrue(graded90.passed)

        var answers89 = answers90
        answers89[exam[42].id] = Set(["A"]) // +1 partial = 89
        let graded89 = QuizEngine.gradeExam(
            examId: "std_89",
            timestampMillis: 3,
            config: .standard,
            questions: exam,
            userAnswers: answers89,
            durationSeconds: 60
        )
        XCTAssertEqual(graded89.earnedScore, 89)
        XCTAssertFalse(graded89.passed)

        let quick = QuizEngine.generateExamQuestions(allQuestions: bank, config: .quick25)
        XCTAssertEqual(quick.count, 25)
        XCTAssertEqual(quick.filter { $0.isSingle }.count, 20)
        XCTAssertEqual(quick.filter { $0.isMulti }.count, 5)
        XCTAssertEqual(quick.reduce(0) { $0 + $1.maxPoints }, 60)
        XCTAssertEqual(
            QuizEngine.gradeExam(examId: "q25", timestampMillis: 4, config: .quick25, questions: quick, userAnswers: [:], durationSeconds: 30).passScore,
            45
        )

        let intensive = QuizEngine.generateExamQuestions(allQuestions: bank, config: .full100)
        XCTAssertEqual(intensive.count, 100)
        XCTAssertEqual(intensive.filter { $0.isSingle }.count, 80)
        XCTAssertEqual(intensive.filter { $0.isMulti }.count, 20)
        XCTAssertEqual(intensive.reduce(0) { $0 + $1.maxPoints }, 240)
        XCTAssertEqual(
            QuizEngine.gradeExam(examId: "f100", timestampMillis: 5, config: .full100, questions: intensive, userAnswers: [:], durationSeconds: 60).passScore,
            180
        )
    }

    func testMultiChoiceScoringAwardsPartialPointsAndZeroOnWrong() {
        let q = Question(
            id: "m1",
            number: 1,
            bank: "public",
            category: QuestionCategory.publicImage.key,
            type: "multi",
            stem: "Test",
            options: ["A", "B", "C", "D"].map { QuestionOption(label: $0, text: $0) },
            answer: ["A", "B", "C"]
        )

        let full = QuizEngine.scoreQuestion(q, selected: ["A", "B", "C"])
        XCTAssertEqual(full.points, 4)
        XCTAssertEqual(full.status, .correct)

        let partial2 = QuizEngine.scoreQuestion(q, selected: ["A", "C"])
        XCTAssertEqual(partial2.points, 2)
        XCTAssertEqual(partial2.status, .partial)

        let wrong = QuizEngine.scoreQuestion(q, selected: ["A", "D"])
        XCTAssertEqual(wrong.points, 0)
        XCTAssertEqual(wrong.status, .wrong)

        let empty = QuizEngine.scoreQuestion(q, selected: [])
        XCTAssertEqual(empty.points, 0)
        XCTAssertEqual(empty.status, .unanswered)
    }

    func testFullBankAndCustomPracticeSizes() {
        let bank = buildSyntheticBank()

        let fullExam = QuizEngine.generateExamQuestions(allQuestions: bank, config: .fullAll)
        XCTAssertEqual(fullExam.count, 623)
        XCTAssertEqual(Set(fullExam.map { $0.id }).count, 623)
        XCTAssertEqual(fullExam.reduce(0) { $0 + $1.maxPoints }, 1734)

        let deck20 = QuizEngine.generateWeightedPracticeDeck(allQuestions: bank, deckSize: 20)
        XCTAssertEqual(deck20.count, 20)
        XCTAssertEqual(deck20.filter { $0.category == QuestionCategory.publicImage.key }.count, 6)

        let clamped = QuizEngine.generateWeightedPracticeDeck(allQuestions: bank, deckSize: 999)
        XCTAssertEqual(clamped.count, 623)
    }

    func testBundledQuestionsJsonAndImagesIntegrity() throws {
        let repo = QuestionRepository()
        let payload = try repo.loadQuestions(from: .main)
        XCTAssertEqual(payload.questions.count, 623)
        XCTAssertEqual(Set(payload.questions.map { $0.id }).count, 623)

        let validTopics = Set(standardKnowledgeTopics.map { $0.name })
        XCTAssertEqual(validTopics.count, 21)

        var seenTopics = Set<String>()
        var referencedImages = Set<String>()

        for q in payload.questions {
            XCTAssertTrue(q.hasExplanation, "\(q.id) missing explanation")
            XCTAssertTrue(validTopics.contains(q.topic), "\(q.id) invalid topic: \(q.topic)")
            XCTAssertFalse(q.explanation.contains("**"), "\(q.id) contains markdown")
            XCTAssertFalse(q.answer.isEmpty, "\(q.id) empty answer")
            seenTopics.insert(q.topic)
            for img in q.stemImages { referencedImages.insert(img) }
            for opt in q.options {
                if let img = opt.image, !img.isEmpty { referencedImages.insert(img) }
            }
        }

        XCTAssertEqual(seenTopics.count, 21)
        XCTAssertEqual(referencedImages.count, 354)

        // Verify sample images load from bundle
        XCTAssertNotNil(AssetImageLoader.shared.image(named: "img_001.jpg"))
        XCTAssertNotNil(AssetImageLoader.shared.image(named: "img_354.jpg"))
    }

    func testShuffleOptionOrderRemapsLabelsPreservesScoringAndPinsTailAnchors() throws {
        let normalQ = Question(
            id: "q_norm",
            number: 1,
            bank: "public",
            category: QuestionCategory.publicImage.key,
            type: "multi",
            stem: "Normal question",
            options: [
                QuestionOption(label: "A", text: "包容"),
                QuestionOption(label: "B", text: "隔离"),
                QuestionOption(label: "C", text: "净化"),
                QuestionOption(label: "D", text: "稀释"),
            ],
            answer: ["A", "C"]
        )

        let order = QuizEngine.generateShuffledOptionOrder(for: normalQ)
        XCTAssertEqual(order.count, 4)
        XCTAssertEqual(Set(order), Set(["A", "B", "C", "D"]))
        XCTAssertNotEqual(order, ["A", "B", "C", "D"])

        let resolved = QuizEngine.resolveQuestionOptions(normalQ, optionOrder: order)
        XCTAssertTrue(resolved.isShuffled)
        XCTAssertEqual(resolved.options.map { $0.displayLabel }, ["A", "B", "C", "D"])
        XCTAssertEqual(resolved.options.map { $0.originalLabel }, order)

        let correctDisp = resolved.options
            .filter { normalQ.answerSet.contains($0.originalLabel) }
            .map { $0.displayLabel }
            .sorted()
        XCTAssertEqual(resolved.formatLabelsForDisplay(normalQ.answer), correctDisp.joined(separator: "、"))

        let mappedBack = Set(correctDisp.compactMap { resolved.displayToOriginal[$0] })
        let score = QuizEngine.scoreQuestion(normalQ, selected: mappedBack)
        XCTAssertEqual(score.points, 4)
        XCTAssertEqual(score.status, .correct)

        let anchorQ = Question(
            id: "q_anchor",
            number: 29,
            bank: "specialized",
            category: QuestionCategory.specBasic.key,
            type: "single",
            stem: "Anchor question",
            options: [
                QuestionOption(label: "A", text: "优点一"),
                QuestionOption(label: "B", text: "优点二"),
                QuestionOption(label: "C", text: "优点三"),
                QuestionOption(label: "D", text: "以上均正确"),
            ],
            answer: ["D"]
        )
        let anchorOrder = QuizEngine.generateShuffledOptionOrder(for: anchorQ)
        XCTAssertEqual(anchorOrder.last, "D")
        XCTAssertEqual(Set(anchorOrder.prefix(3)), Set(["A", "B", "C"]))
        XCTAssertNotEqual(Array(anchorOrder.prefix(3)), ["A", "B", "C"])

        // Verify backward-compatible decoding of legacy UserProgress & ExamRecord JSON
        let legacyJson = """
        {
          "masteredIds": ["pub_001"],
          "examHistory": [{
            "id": "old_1",
            "timestampMillis": 1000,
            "title": "旧版记录",
            "totalQuestions": 1,
            "earnedScore": 2,
            "maxScore": 2,
            "passScore": 2,
            "passed": true,
            "durationSeconds": 10,
            "singleCorrect": 1,
            "singleTotal": 1,
            "multiFullCorrect": 0,
            "multiPartial": 0,
            "multiTotal": 0,
            "categoryBreakdown": [],
            "questionIds": ["pub_001"],
            "userAnswers": {"pub_001": ["A"]}
          }]
        }
        """.data(using: .utf8)!
        let decoded = try JSONDecoder().decode(UserProgress.self, from: legacyJson)
        XCTAssertFalse(decoded.shuffleOptions)
        XCTAssertEqual(decoded.examHistory.count, 1)
        XCTAssertTrue(decoded.examHistory[0].optionOrders.isEmpty)
    }
}
