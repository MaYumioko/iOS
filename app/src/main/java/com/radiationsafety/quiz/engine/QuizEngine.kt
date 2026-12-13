package com.radiationsafety.quiz.engine

import com.radiationsafety.quiz.model.AnswerStatus
import com.radiationsafety.quiz.model.CategoryScoreSummary
import com.radiationsafety.quiz.model.DisplayedOption
import com.radiationsafety.quiz.model.ExamConfig
import com.radiationsafety.quiz.model.ExamQuota
import com.radiationsafety.quiz.model.ExamRecord
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.model.QuestionOption
import com.radiationsafety.quiz.model.ResolvedQuestionOptions
import com.radiationsafety.quiz.model.ScoringResult
import com.radiationsafety.quiz.model.SubjectRatios
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.random.Random

object QuizEngine {

    private val DISPLAY_LABELS = listOf("A", "B", "C", "D", "E", "F", "G", "H")

    private fun displayLabelForIndex(index: Int): String =
        if (index in DISPLAY_LABELS.indices) DISPLAY_LABELS[index] else ('A' + index).toString()

    /**
     * 识别“以上均正确 / 以上全错 / 上述所有”等依赖位置在末尾的选项，打乱时将其固定在末尾。
     */
    fun isTailAnchorOption(option: QuestionOption): Boolean {
        if (!option.image.isNullOrBlank()) return false
        val trimmed = option.text.trim()
        return trimmed.startsWith("以上") || trimmed.startsWith("上述")
    }

    /**
     * 为单道题生成打乱后的原选项序号排列（如 ["C", "A", "D", "B"]）。
     * - 自动固定末尾的“以上/上述”选项
     * - 保证可打乱部分 >= 2 项时一定改变原顺序
     */
    fun generateShuffledOptionOrder(
        question: Question,
        random: Random = Random.Default,
    ): List<String> {
        val originalLabels = question.options.map { it.label }
        if (originalLabels.size <= 1) return originalLabels

        var splitIndex = question.options.size
        while (splitIndex > 0 && isTailAnchorOption(question.options[splitIndex - 1])) {
            splitIndex--
        }
        val shufflable = originalLabels.subList(0, splitIndex)
        val pinnedTail = originalLabels.subList(splitIndex, originalLabels.size)

        if (shufflable.size <= 1) return originalLabels

        var shuffled = shufflable.shuffled(random)
        var attempts = 0
        while (shuffled == shufflable && attempts < 8) {
            shuffled = shufflable.shuffled(random)
            attempts++
        }
        if (shuffled == shufflable) {
            shuffled = shufflable.drop(1) + shufflable.first()
        }
        return shuffled + pinnedTail
    }

    /**
     * 批量为整组题目生成打乱后的选项映射表。
     */
    fun generateOptionOrders(
        questions: List<Question>,
        random: Random = Random.Default,
    ): Map<String, List<String>> =
        questions.associate { q -> q.id to generateShuffledOptionOrder(q, random) }

    /**
     * 根据给定的选项顺序（null 或无效时回退原顺序）解析当前展示选项及原序号 <-> 展示序号双向映射。
     */
    fun resolveQuestionOptions(
        question: Question,
        optionOrder: List<String>? = null,
    ): ResolvedQuestionOptions {
        val originalLabels = question.options.map { it.label }
        val optionByLabel = question.options.associateBy { it.label }
        val validOrder = optionOrder != null &&
            optionOrder.size == question.options.size &&
            optionOrder.toSet() == originalLabels.toSet()

        val effectiveOrder = if (validOrder) optionOrder!! else originalLabels
        val isShuffled = validOrder && effectiveOrder != originalLabels

        val origToDisp = LinkedHashMap<String, String>(effectiveOrder.size)
        val dispToOrig = LinkedHashMap<String, String>(effectiveOrder.size)
        val displayed = effectiveOrder.mapIndexed { idx, origLabel ->
            val opt = optionByLabel.getValue(origLabel)
            val dispLabel = if (isShuffled) displayLabelForIndex(idx) else opt.label
            origToDisp[opt.label] = dispLabel
            dispToOrig[dispLabel] = opt.label
            DisplayedOption(
                displayLabel = dispLabel,
                originalLabel = opt.label,
                text = opt.text,
                image = opt.image,
            )
        }
        return ResolvedQuestionOptions(
            options = displayed,
            isShuffled = isShuffled,
            originalToDisplay = origToDisp,
            displayToOriginal = dispToOrig,
        )
    }

    /**
     * 严格按官方题库说明判分：
     * - 单选题：每题 2 分，不选、错选均不得分
     * - 多选题：每题 4 分，错选不得分，少选每个正确选项得 1 分，全选对得 4 分
     */
    fun scoreQuestion(question: Question, selected: Set<String>): ScoringResult {
        val maxPts = question.maxPoints
        if (selected.isEmpty()) {
            return ScoringResult(points = 0, maxPoints = maxPts, status = AnswerStatus.UNANSWERED)
        }
        val correctSet = question.answerSet
        return if (question.isSingle) {
            if (selected == correctSet) {
                ScoringResult(points = 2, maxPoints = 2, status = AnswerStatus.CORRECT)
            } else {
                ScoringResult(points = 0, maxPoints = 2, status = AnswerStatus.WRONG)
            }
        } else {
            val hasWrongChoice = selected.any { it !in correctSet }
            when {
                hasWrongChoice -> ScoringResult(points = 0, maxPoints = 4, status = AnswerStatus.WRONG)
                selected.size == correctSet.size -> ScoringResult(points = 4, maxPoints = 4, status = AnswerStatus.CORRECT)
                else -> ScoringResult(
                    points = selected.size.coerceAtMost(3),
                    maxPoints = 4,
                    status = AnswerStatus.PARTIAL,
                )
            }
        }
    }

    /**
     * 使用最大余数法（Hamilton 方法）将总题数精确分配到三科，支持任意 0%~100% 自定义占比且严格受限于各库库存上限。
     */
    private fun distributeCounts(total: Int, ratios: SubjectRatios, caps: IntArray): IntArray {
        val weights = intArrayOf(
            ratios.publicPercent.coerceAtLeast(0),
            ratios.specBasicPercent.coerceAtLeast(0),
            ratios.specLawPercent.coerceAtLeast(0),
        )
        val weightSum = weights.sum().takeIf { it > 0 } ?: 100
        val effectiveWeights = if (weights.sum() > 0) weights else intArrayOf(30, 42, 28)

        val exact = DoubleArray(3) { i -> total * effectiveWeights[i].toDouble() / weightSum.toDouble() }
        val counts = IntArray(3) { i -> floor(exact[i]).toInt().coerceAtMost(caps[i]) }
        val remainders = DoubleArray(3) { i -> exact[i] - floor(exact[i]) }

        var remaining = total.coerceAtMost(caps.sum()) - counts.sum()
        // First distribute by largest fractional remainder among categories with weight > 0 and below cap
        val order = (0..2).sortedByDescending { remainders[it] }
        for (idx in order) {
            if (remaining <= 0) break
            if (effectiveWeights[idx] > 0 && counts[idx] < caps[idx]) {
                counts[idx]++
                remaining--
            }
        }
        // If still remaining (due to a category hitting its cap), spill into other weighted categories, then any available
        while (remaining > 0) {
            var allocated = false
            for (idx in (0..2).sortedByDescending { effectiveWeights[it] }) {
                if (remaining <= 0) break
                if (effectiveWeights[idx] > 0 && counts[idx] < caps[idx]) {
                    counts[idx]++
                    remaining--
                    allocated = true
                }
            }
            if (!allocated) {
                for (idx in 0..2) {
                    if (remaining <= 0) break
                    if (counts[idx] < caps[idx]) {
                        counts[idx]++
                        remaining--
                        allocated = true
                    }
                }
            }
            if (!allocated) break
        }
        return counts
    }

    /**
     * 计算精确的分组配额，支持官方默认 30%/42%/28% 以及任意自定义各科占比（0%~100%）。
     * - 官方默认 50 题（120分制）：公共 15 题 (12单+3多=36分) + 专业基础 21 题 (17单+4多=50分) + 法规 14 题 (11单+3多=34分) = 40单+10多 = 120 分
     * - 官方默认 100 题：标准卷 × 2 = 30公共 + 42专业基础 + 28法规 = 80单+20多 = 240 分
     * - 全量 623 题：全部 204 公共 + 297 专业基础 + 122 法规 = 1734 分
     */
    fun computeExamQuota(config: ExamConfig): ExamQuota {
        if (config.isFullBank) {
            return ExamQuota(
                publicSingle = 94,
                publicMulti = 110,
                specBasicSingle = 217,
                specBasicMulti = 80,
                specLawSingle = 68,
                specLawMulti = 54,
            )
        }
        val n = config.totalQuestions.coerceIn(10, 120)
        if (n == 50 && config.ratios.isOfficialDefault) {
            return ExamQuota(
                publicSingle = 12,
                publicMulti = 3,
                specBasicSingle = 17,
                specBasicMulti = 4,
                specLawSingle = 11,
                specLawMulti = 3,
            )
        }
        if (n == 100 && config.ratios.isOfficialDefault) {
            return ExamQuota(
                publicSingle = 24,
                publicMulti = 6,
                specBasicSingle = 34,
                specBasicMulti = 8,
                specLawSingle = 22,
                specLawMulti = 6,
            )
        }

        val maxSingles = intArrayOf(94, 217, 68)
        val maxMultis = intArrayOf(110, 80, 54)
        val caps = IntArray(3) { maxSingles[it] + maxMultis[it] }
        val totals = distributeCounts(n, config.ratios, caps)

        // Split each category into ~80% single / ~20% multi (40 single + 10 multi ratio) while respecting bank caps
        val targetTotalMulti = (n * 0.20).roundToInt()
        val multis = IntArray(3) { i ->
            val minMultiRequired = (totals[i] - maxSingles[i]).coerceAtLeast(0)
            val maxMultiAllowed = minOf(totals[i], maxMultis[i])
            (totals[i] * 0.20).roundToInt().coerceIn(minMultiRequired, maxMultiAllowed)
        }

        // Balance overall multi count towards 20% where possible across active categories
        var diff = targetTotalMulti - multis.sum()
        while (diff != 0) {
            var changed = false
            val indices = (0..2).sortedByDescending { totals[it] }
            for (i in indices) {
                if (diff == 0) break
                val minM = (totals[i] - maxSingles[i]).coerceAtLeast(0)
                val maxM = minOf(totals[i], maxMultis[i])
                if (diff > 0 && multis[i] < maxM) {
                    multis[i]++
                    diff--
                    changed = true
                } else if (diff < 0 && multis[i] > minM) {
                    multis[i]--
                    diff++
                    changed = true
                }
            }
            if (!changed) break
        }

        val singles = IntArray(3) { i -> totals[i] - multis[i] }

        return ExamQuota(
            publicSingle = singles[0],
            publicMulti = multis[0],
            specBasicSingle = singles[1],
            specBasicMulti = multis[1],
            specLawSingle = singles[2],
            specLawMulti = multis[2],
        )
    }

    /**
     * 按配额生成一份模拟考试试卷：
     * 前半部分为单选题（混排三库），后半部分为多选题（混排三库），贴近真实机考体验。
     */
    fun generateExamQuestions(
        allQuestions: List<Question>,
        config: ExamConfig,
        wrongIds: Set<String> = emptySet(),
        masteredIds: Set<String> = emptySet(),
        random: Random = Random.Default,
    ): List<Question> {
        if (config.isFullBank) {
            val allSingles = allQuestions.filter { it.isSingle }
            val allMultis = allQuestions.filter { it.isMulti }
            return if (config.prioritizeWeakQuestions) {
                fun orderWeakFirst(list: List<Question>): List<Question> {
                    val wrong = list.filter { it.id in wrongIds }.shuffled(random)
                    val unseen = list.filter { it.id !in wrongIds && it.id !in masteredIds }.shuffled(random)
                    val mastered = list.filter { it.id !in wrongIds && it.id in masteredIds }.shuffled(random)
                    return wrong + unseen + mastered
                }
                orderWeakFirst(allSingles) + orderWeakFirst(allMultis)
            } else {
                allSingles.shuffled(random) + allMultis.shuffled(random)
            }
        }
        val quota = computeExamQuota(config)

        fun pickFrom(category: QuestionCategory, isMulti: Boolean, count: Int): List<Question> {
            val pool = allQuestions.filter {
                it.category == category.key && it.isMulti == isMulti
            }
            if (pool.size <= count) return pool.shuffled(random)

            return if (config.prioritizeWeakQuestions) {
                val wrongPool = pool.filter { it.id in wrongIds }.shuffled(random)
                val unseenPool = pool.filter { it.id !in wrongIds && it.id !in masteredIds }.shuffled(random)
                val masteredPool = pool.filter { it.id !in wrongIds && it.id in masteredIds }.shuffled(random)
                (wrongPool + unseenPool + masteredPool).take(count)
            } else {
                pool.shuffled(random).take(count)
            }
        }

        val singles = (
            pickFrom(QuestionCategory.PUBLIC_IMAGE, isMulti = false, quota.publicSingle) +
                pickFrom(QuestionCategory.SPEC_BASIC, isMulti = false, quota.specBasicSingle) +
                pickFrom(QuestionCategory.SPEC_LAW, isMulti = false, quota.specLawSingle)
            ).shuffled(random)

        val multis = (
            pickFrom(QuestionCategory.PUBLIC_IMAGE, isMulti = true, quota.publicMulti) +
                pickFrom(QuestionCategory.SPEC_BASIC, isMulti = true, quota.specBasicMulti) +
                pickFrom(QuestionCategory.SPEC_LAW, isMulti = true, quota.specLawMulti)
            ).shuffled(random)

        return singles + multis
    }

    /**
     * 计算智能刷题在三科之间的精确分配题数（自动受限于各库库存上限）。
     */
    fun computeWeightedPracticeCounts(
        deckSize: Int,
        ratios: SubjectRatios = SubjectRatios.OFFICIAL,
        caps: IntArray = intArrayOf(204, 297, 122),
    ): IntArray {
        val totalCap = caps.sum()
        if (totalCap <= 0) return intArrayOf(0, 0, 0)
        val safeSize = deckSize.coerceIn(1, totalCap)
        return distributeCounts(safeSize, ratios, caps)
    }

    /**
     * 智能混合刷题（按用户设定的三科占比，默认公共 30% + 专业基础 42% + 法律法规 28%，优先错题与未掌握题）。
     */
    fun generateWeightedPracticeDeck(
        allQuestions: List<Question>,
        deckSize: Int = 50,
        ratios: SubjectRatios = SubjectRatios.OFFICIAL,
        wrongIds: Set<String> = emptySet(),
        masteredIds: Set<String> = emptySet(),
        random: Random = Random.Default,
    ): List<Question> {
        if (allQuestions.isEmpty()) return emptyList()
        val caps = intArrayOf(
            allQuestions.count { it.category == QuestionCategory.PUBLIC_IMAGE.key },
            allQuestions.count { it.category == QuestionCategory.SPEC_BASIC.key },
            allQuestions.count { it.category == QuestionCategory.SPEC_LAW.key },
        )
        val counts = computeWeightedPracticeCounts(deckSize, ratios, caps)

        fun pickSmart(category: QuestionCategory, count: Int): List<Question> {
            if (count <= 0) return emptyList()
            val pool = allQuestions.filter { it.category == category.key }
            val wrong = pool.filter { it.id in wrongIds }.shuffled(random)
            val unseen = pool.filter { it.id !in wrongIds && it.id !in masteredIds }.shuffled(random)
            val mastered = pool.filter { it.id !in wrongIds && it.id in masteredIds }.shuffled(random)
            val maxWrong = (count * 0.35).roundToInt().coerceAtLeast(1)
            val picked = mutableListOf<Question>()
            picked.addAll(wrong.take(maxWrong))
            val remaining1 = count - picked.size
            if (remaining1 > 0) picked.addAll(unseen.take(remaining1))
            val remaining2 = count - picked.size
            if (remaining2 > 0) picked.addAll(wrong.drop(maxWrong).take(remaining2))
            val remaining3 = count - picked.size
            if (remaining3 > 0) picked.addAll(mastered.take(remaining3))
            return picked.take(count)
        }

        val combined = pickSmart(QuestionCategory.PUBLIC_IMAGE, counts[0]) +
            pickSmart(QuestionCategory.SPEC_BASIC, counts[1]) +
            pickSmart(QuestionCategory.SPEC_LAW, counts[2])

        return combined.shuffled(random)
    }

    /**
     * 对整场模拟考试判分并生成完整考核成绩单（包含分模块统计与每题作答快照）。
     */
    fun gradeExam(
        examId: String,
        timestampMillis: Long,
        config: ExamConfig,
        questions: List<Question>,
        userAnswers: Map<String, Set<String>>,
        durationSeconds: Int,
        optionOrders: Map<String, List<String>> = emptyMap(),
    ): ExamRecord {
        var earnedScore = 0
        var maxScore = 0
        var singleCorrect = 0
        var singleTotal = 0
        var multiFullCorrect = 0
        var multiPartial = 0
        var multiTotal = 0

        val resultsByQ = questions.associateWith { q ->
            val selected = userAnswers[q.id].orEmpty()
            val res = scoreQuestion(q, selected)
            earnedScore += res.points
            maxScore += res.maxPoints
            if (q.isSingle) {
                singleTotal++
                if (res.status == AnswerStatus.CORRECT) singleCorrect++
            } else {
                multiTotal++
                when (res.status) {
                    AnswerStatus.CORRECT -> multiFullCorrect++
                    AnswerStatus.PARTIAL -> multiPartial++
                    else -> Unit
                }
            }
            res
        }

        val breakdown = QuestionCategory.entries.mapNotNull { cat ->
            val catQuestions = questions.filter { it.category == cat.key }
            if (catQuestions.isEmpty()) return@mapNotNull null
            var full = 0
            var partial = 0
            var wrong = 0
            var catEarned = 0
            var catMax = 0
            for (q in catQuestions) {
                val res = resultsByQ.getValue(q)
                catEarned += res.points
                catMax += res.maxPoints
                when (res.status) {
                    AnswerStatus.CORRECT -> full++
                    AnswerStatus.PARTIAL -> partial++
                    AnswerStatus.WRONG, AnswerStatus.UNANSWERED -> wrong++
                }
            }
            CategoryScoreSummary(
                categoryKey = cat.key,
                totalQuestions = catQuestions.size,
                fullCorrectCount = full,
                partialCount = partial,
                wrongCount = wrong,
                earnedPoints = catEarned,
                maxPoints = catMax,
            )
        }

        val passScore = ceil(maxScore * (config.passPercent / 100.0)).toInt()
        return ExamRecord(
            id = examId,
            timestampMillis = timestampMillis,
            title = config.title,
            totalQuestions = questions.size,
            earnedScore = earnedScore,
            maxScore = maxScore,
            passScore = passScore,
            passed = earnedScore >= passScore,
            durationSeconds = durationSeconds,
            singleCorrect = singleCorrect,
            singleTotal = singleTotal,
            multiFullCorrect = multiFullCorrect,
            multiPartial = multiPartial,
            multiTotal = multiTotal,
            categoryBreakdown = breakdown,
            questionIds = questions.map { it.id },
            userAnswers = questions.associate { q ->
                q.id to userAnswers[q.id].orEmpty().sorted()
            },
            optionOrders = optionOrders.filterKeys { id -> questions.any { it.id == id } },
        )
    }
}
