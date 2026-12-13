package com.radiationsafety.quiz

import com.radiationsafety.quiz.engine.QuizEngine
import com.radiationsafety.quiz.model.AnswerStatus
import com.radiationsafety.quiz.model.ExamConfig
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.model.QuestionOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizEngineTest {

    private fun buildSyntheticBank(): List<Question> {
        val list = mutableListOf<Question>()
        fun add(cat: QuestionCategory, bank: String, singleCount: Int, multiCount: Int) {
            for (i in 1..singleCount) {
                list += Question(
                    id = "${cat.key}_s_$i",
                    number = i,
                    bank = bank,
                    category = cat.key,
                    type = "single",
                    stem = "Sample single $i",
                    options = listOf(
                        QuestionOption("A", "Opt A"),
                        QuestionOption("B", "Opt B"),
                        QuestionOption("C", "Opt C"),
                        QuestionOption("D", "Opt D"),
                    ),
                    answer = listOf("A"),
                )
            }
            for (i in 1..multiCount) {
                list += Question(
                    id = "${cat.key}_m_$i",
                    number = singleCount + i,
                    bank = bank,
                    category = cat.key,
                    type = "multi",
                    stem = "Sample multi $i",
                    options = listOf(
                        QuestionOption("A", "Opt A"),
                        QuestionOption("B", "Opt B"),
                        QuestionOption("C", "Opt C"),
                        QuestionOption("D", "Opt D"),
                    ),
                    answer = listOf("A", "B", "C"),
                )
            }
        }
        add(QuestionCategory.PUBLIC_IMAGE, "public", 94, 110)
        add(QuestionCategory.SPEC_BASIC, "specialized", 217, 80)
        add(QuestionCategory.SPEC_LAW, "specialized", 68, 54)
        return list
    }

    @Test
    fun standardExam_maintainsExactOfficialRatiosAnd120Points() {
        val bank = buildSyntheticBank()
        val exam = QuizEngine.generateExamQuestions(bank, ExamConfig.STANDARD, random = Random(42))

        assertEquals(50, exam.size)
        assertEquals(50, exam.map { it.id }.toSet().size)

        val publicQs = exam.filter { it.category == QuestionCategory.PUBLIC_IMAGE.key }
        val basicQs = exam.filter { it.category == QuestionCategory.SPEC_BASIC.key }
        val lawQs = exam.filter { it.category == QuestionCategory.SPEC_LAW.key }

        // Exact 30% public (15/50 questions: 12 single + 3 multi = 36/120 points)
        assertEquals(15, publicQs.size)
        assertEquals(36, publicQs.sumOf { it.maxPoints })

        // Exact 42% spec basic (21/50 questions: 17 single + 4 multi = 50/120 points)
        assertEquals(21, basicQs.size)
        assertEquals(50, basicQs.sumOf { it.maxPoints })

        // Exact 28% spec law (14/50 questions: 11 single + 3 multi = 34/120 points)
        assertEquals(14, lawQs.size)
        assertEquals(34, lawQs.sumOf { it.maxPoints })

        // 40 single (first 40, 80 pts) + 10 multi (last 10, 40 pts) = 120 points, pass = 90 (75%)
        assertEquals(40, exam.count { it.isSingle })
        assertEquals(10, exam.count { it.isMulti })
        assertTrue(exam.take(40).all { it.isSingle })
        assertTrue(exam.drop(40).all { it.isMulti })
        assertEquals(120, exam.sumOf { it.maxPoints })

        val graded = QuizEngine.gradeExam(
            examId = "std_120",
            timestampMillis = 1L,
            config = ExamConfig.STANDARD,
            questions = exam,
            userAnswers = emptyMap(),
            durationSeconds = 60,
        )
        assertEquals(120, graded.maxScore)
        assertEquals(90, graded.passScore)
        assertFalse(graded.passed)

        // Boundary check: 89 points fails, 90 points passes
        val answers90 = mutableMapOf<String, Set<String>>()
        exam.take(40).forEach { answers90[it.id] = it.answerSet } // 80 pts
        answers90[exam[40].id] = exam[40].answerSet // +4 = 84
        answers90[exam[41].id] = exam[41].answerSet // +4 = 88
        answers90[exam[42].id] = setOf("A", "B") // +2 partial = 90
        val graded90 = QuizEngine.gradeExam("std_90", 2L, ExamConfig.STANDARD, exam, answers90, 60)
        assertEquals(90, graded90.earnedScore)
        assertTrue(graded90.passed)

        val answers89 = answers90.toMutableMap().apply { put(exam[42].id, setOf("A")) } // +1 partial = 89
        val graded89 = QuizEngine.gradeExam("std_89", 3L, ExamConfig.STANDARD, exam, answers89, 60)
        assertEquals(89, graded89.earnedScore)
        assertFalse(graded89.passed)

        // Quick 25 (half of standard): 20 single + 5 multi = 60 pts, pass = 45
        val quick = QuizEngine.generateExamQuestions(bank, ExamConfig.QUICK_25, random = Random(43))
        assertEquals(25, quick.size)
        assertEquals(20, quick.count { it.isSingle })
        assertEquals(5, quick.count { it.isMulti })
        assertEquals(60, quick.sumOf { it.maxPoints })
        assertEquals(45, QuizEngine.gradeExam("q25", 4L, ExamConfig.QUICK_25, quick, emptyMap(), 30).passScore)

        // Intensive 100 (2x standard): 80 single + 20 multi = 240 pts, pass = 180
        val intensive = QuizEngine.generateExamQuestions(bank, ExamConfig.FULL_100, random = Random(44))
        assertEquals(100, intensive.size)
        assertEquals(80, intensive.count { it.isSingle })
        assertEquals(20, intensive.count { it.isMulti })
        assertEquals(240, intensive.sumOf { it.maxPoints })
        assertEquals(180, QuizEngine.gradeExam("f100", 5L, ExamConfig.FULL_100, intensive, emptyMap(), 60).passScore)
    }

    @Test
    fun multiChoiceScoring_awardsPartialPointsAndZeroOnWrongOption() {
        val multiQ = Question(
            id = "m1",
            number = 1,
            bank = "public",
            category = QuestionCategory.PUBLIC_IMAGE.key,
            type = "multi",
            stem = "Test",
            options = listOf("A", "B", "C", "D").map { QuestionOption(it, it) },
            answer = listOf("A", "B", "C"),
        )

        val full = QuizEngine.scoreQuestion(multiQ, setOf("A", "B", "C"))
        assertEquals(4, full.points)
        assertEquals(AnswerStatus.CORRECT, full.status)

        val partial2 = QuizEngine.scoreQuestion(multiQ, setOf("A", "C"))
        assertEquals(2, partial2.points)
        assertEquals(AnswerStatus.PARTIAL, partial2.status)

        val partial1 = QuizEngine.scoreQuestion(multiQ, setOf("B"))
        assertEquals(1, partial1.points)
        assertEquals(AnswerStatus.PARTIAL, partial1.status)

        val wrong = QuizEngine.scoreQuestion(multiQ, setOf("A", "B", "D"))
        assertEquals(0, wrong.points)
        assertEquals(AnswerStatus.WRONG, wrong.status)

        val empty = QuizEngine.scoreQuestion(multiQ, emptySet())
        assertEquals(0, empty.points)
        assertEquals(AnswerStatus.UNANSWERED, empty.status)
    }

    @Test
    fun weightedSmartPractice_keeps30PercentPublicRatio() {
        val bank = buildSyntheticBank()
        val deck = QuizEngine.generateWeightedPracticeDeck(bank, deckSize = 50, random = Random(7))
        assertEquals(50, deck.size)
        val pubCount = deck.count { it.category == QuestionCategory.PUBLIC_IMAGE.key }
        assertEquals(15, pubCount) // 30% of 50 = 15
        assertFalse(deck.map { it.id }.toSet().size < 50)
    }

    @Test
    fun fullBankExam_includesAll623QuestionsWithoutDuplicates() {
        val bank = buildSyntheticBank()
        val exam = QuizEngine.generateExamQuestions(bank, ExamConfig.FULL_ALL, random = Random(99))
        assertEquals(623, exam.size)
        assertEquals(623, exam.map { it.id }.toSet().size)
        assertEquals(379, exam.count { it.isSingle })
        assertEquals(244, exam.count { it.isMulti })
        assertTrue(exam.take(379).all { it.isSingle })
        assertTrue(exam.drop(379).all { it.isMulti })
        assertEquals(1734, exam.sumOf { it.maxPoints })
    }

    @Test
    fun customSubjectRatios_supportZeroAndArbitrarySplits() {
        val bank = buildSyntheticBank()

        // 50% public / 30% basic / 20% law on 50 questions => 25 / 15 / 10 (40 single + 10 multi = 120 pts)
        val imgFocus = ExamConfig.STANDARD.withRatios(com.radiationsafety.quiz.model.SubjectRatios.IMAGE_FOCUS)
        val exam1 = QuizEngine.generateExamQuestions(bank, imgFocus, random = Random(11))
        assertEquals(50, exam1.size)
        assertEquals(25, exam1.count { it.category == QuestionCategory.PUBLIC_IMAGE.key })
        assertEquals(15, exam1.count { it.category == QuestionCategory.SPEC_BASIC.key })
        assertEquals(10, exam1.count { it.category == QuestionCategory.SPEC_LAW.key })
        assertEquals(40, exam1.count { it.isSingle })
        assertEquals(10, exam1.count { it.isMulti })
        assertEquals(120, exam1.sumOf { it.maxPoints })

        // 0% public / 60% basic / 40% law on 50 questions => 0 / 30 / 20
        val specOnly = ExamConfig(totalQuestions = 50).withRatios(com.radiationsafety.quiz.model.SubjectRatios.SPEC_ONLY)
        val exam2 = QuizEngine.generateExamQuestions(bank, specOnly, random = Random(22))
        assertEquals(50, exam2.size)
        assertEquals(0, exam2.count { it.category == QuestionCategory.PUBLIC_IMAGE.key })
        assertEquals(30, exam2.count { it.category == QuestionCategory.SPEC_BASIC.key })
        assertEquals(20, exam2.count { it.category == QuestionCategory.SPEC_LAW.key })

        // 100% law on 100 questions (tests inventory cap: 68 single + 32 multi = 100)
        val lawOnly = ExamConfig(totalQuestions = 100, publicPercent = 0, specBasicPercent = 0, specLawPercent = 100)
        val exam3 = QuizEngine.generateExamQuestions(bank, lawOnly, random = Random(33))
        assertEquals(100, exam3.size)
        assertEquals(100, exam3.count { it.category == QuestionCategory.SPEC_LAW.key })
        assertEquals(68, exam3.count { it.isSingle })
        assertEquals(32, exam3.count { it.isMulti })
    }

    @Test
    fun weightedPracticeDeck_supportsArbitrarySizesAndClampsToBankSize() {
        val bank = buildSyntheticBank()

        // Small custom size: 20 questions under official 30/42/28 -> 6/8/6
        val counts20 = QuizEngine.computeWeightedPracticeCounts(20)
        assertEquals(20, counts20.sum())
        assertEquals(6, counts20[0])

        val deck20 = QuizEngine.generateWeightedPracticeDeck(bank, deckSize = 20, random = Random(101))
        assertEquals(20, deck20.size)
        assertEquals(20, deck20.map { it.id }.toSet().size)
        assertEquals(6, deck20.count { it.category == QuestionCategory.PUBLIC_IMAGE.key })

        // Large custom size: 200 questions
        val deck200 = QuizEngine.generateWeightedPracticeDeck(bank, deckSize = 200, random = Random(102))
        assertEquals(200, deck200.size)
        assertEquals(200, deck200.map { it.id }.toSet().size)
        assertEquals(60, deck200.count { it.category == QuestionCategory.PUBLIC_IMAGE.key })

        // Full bank & overflow clamping: 999 safely clamps to all 623 unique questions
        val deckFull = QuizEngine.generateWeightedPracticeDeck(bank, deckSize = 999, random = Random(103))
        assertEquals(623, deckFull.size)
        assertEquals(623, deckFull.map { it.id }.toSet().size)
    }

    @Test
    fun shuffleOptionOrder_remapsDisplayLabelsPreservesCanonicalScoringAndPinsTailAnchors() {
        val normalQ = Question(
            id = "q_norm",
            number = 1,
            bank = "public",
            category = QuestionCategory.PUBLIC_IMAGE.key,
            type = "multi",
            stem = "Normal question",
            options = listOf(
                QuestionOption("A", "包容"),
                QuestionOption("B", "隔离"),
                QuestionOption("C", "净化"),
                QuestionOption("D", "稀释"),
            ),
            answer = listOf("A", "C"),
        )

        val order = QuizEngine.generateShuffledOptionOrder(normalQ, random = Random(2026))
        assertEquals(4, order.size)
        assertEquals(setOf("A", "B", "C", "D"), order.toSet())
        assertFalse("Shuffled order should differ from original ABCD", order == listOf("A", "B", "C", "D"))

        val resolved = QuizEngine.resolveQuestionOptions(normalQ, order)
        assertTrue(resolved.isShuffled)
        assertEquals(listOf("A", "B", "C", "D"), resolved.options.map { it.displayLabel })
        assertEquals(order, resolved.options.map { it.originalLabel })

        // Picking the displayed options corresponding to original A & C must score full 4 points
        val correctDisplayLabels = resolved.options
            .filter { it.originalLabel in normalQ.answerSet }
            .map { it.displayLabel }
            .sorted()
        assertEquals(correctDisplayLabels.joinToString("、"), resolved.formatLabelsForDisplay(normalQ.answer))

        val mappedBackToOriginal = correctDisplayLabels.mapNotNull { resolved.displayToOriginal[it] }.toSet()
        val score = QuizEngine.scoreQuestion(normalQ, mappedBackToOriginal)
        assertEquals(4, score.points)
        assertEquals(AnswerStatus.CORRECT, score.status)

        // Tail-anchor question ("以上均正确") must keep D pinned at the end while shuffling A..C
        val anchorQ = Question(
            id = "q_anchor",
            number = 29,
            bank = "specialized",
            category = QuestionCategory.SPEC_BASIC.key,
            type = "single",
            stem = "Anchor question",
            options = listOf(
                QuestionOption("A", "优点一"),
                QuestionOption("B", "优点二"),
                QuestionOption("C", "优点三"),
                QuestionOption("D", "以上均正确"),
            ),
            answer = listOf("D"),
        )
        val anchorOrder = QuizEngine.generateShuffledOptionOrder(anchorQ, random = Random(7))
        assertEquals("D", anchorOrder.last())
        assertEquals(setOf("A", "B", "C"), anchorOrder.take(3).toSet())
        assertFalse(anchorOrder.take(3) == listOf("A", "B", "C"))

        // ExamRecord preserves optionOrders snapshot for faithful exam review
        val record = QuizEngine.gradeExam(
            examId = "e1",
            timestampMillis = 123456L,
            config = ExamConfig.STANDARD.copy(shuffleOptions = true),
            questions = listOf(normalQ, anchorQ),
            userAnswers = mapOf(normalQ.id to setOf("A", "C"), anchorQ.id to setOf("D")),
            durationSeconds = 60,
            optionOrders = mapOf(normalQ.id to order, anchorQ.id to anchorOrder),
        )
        assertEquals(6, record.earnedScore)
        assertEquals(order, record.optionOrders[normalQ.id])
        assertEquals(anchorOrder, record.optionOrders[anchorQ.id])
    }
}
