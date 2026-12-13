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
    fun standardExam_maintainsExactOfficialRatiosAnd100Points() {
        val bank = buildSyntheticBank()
        val exam = QuizEngine.generateExamQuestions(bank, ExamConfig.STANDARD, random = Random(42))

        assertEquals(40, exam.size)
        assertEquals(40, exam.map { it.id }.toSet().size)

        val publicQs = exam.filter { it.category == QuestionCategory.PUBLIC_IMAGE.key }
        val basicQs = exam.filter { it.category == QuestionCategory.SPEC_BASIC.key }
        val lawQs = exam.filter { it.category == QuestionCategory.SPEC_LAW.key }

        // Exact 30% public (12/40 questions, 30/100 points)
        assertEquals(12, publicQs.size)
        assertEquals(30, publicQs.sumOf { it.maxPoints })

        // Exact 42% spec basic (17/40 questions, 42/100 points = 60% of 70)
        assertEquals(17, basicQs.size)
        assertEquals(42, basicQs.sumOf { it.maxPoints })

        // Exact 28% spec law (11/40 questions, 28/100 points = 40% of 70)
        assertEquals(11, lawQs.size)
        assertEquals(28, lawQs.sumOf { it.maxPoints })

        // 30 single (first 30) + 10 multi (last 10) = 100 points
        assertEquals(30, exam.count { it.isSingle })
        assertEquals(10, exam.count { it.isMulti })
        assertTrue(exam.take(30).all { it.isSingle })
        assertTrue(exam.drop(30).all { it.isMulti })
        assertEquals(100, exam.sumOf { it.maxPoints })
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

        // 50% public / 30% basic / 20% law on 40 questions => 20 / 12 / 8
        val imgFocus = ExamConfig.STANDARD.withRatios(com.radiationsafety.quiz.model.SubjectRatios.IMAGE_FOCUS)
        val exam1 = QuizEngine.generateExamQuestions(bank, imgFocus, random = Random(11))
        assertEquals(40, exam1.size)
        assertEquals(20, exam1.count { it.category == QuestionCategory.PUBLIC_IMAGE.key })
        assertEquals(12, exam1.count { it.category == QuestionCategory.SPEC_BASIC.key })
        assertEquals(8, exam1.count { it.category == QuestionCategory.SPEC_LAW.key })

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
