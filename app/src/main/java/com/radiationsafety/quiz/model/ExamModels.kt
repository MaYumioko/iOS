package com.radiationsafety.quiz.model

import kotlinx.serialization.Serializable

enum class AnswerStatus {
    UNANSWERED,
    CORRECT,
    PARTIAL,
    WRONG,
}

data class ScoringResult(
    val points: Int,
    val maxPoints: Int,
    val status: AnswerStatus,
) {
    val isFullCorrect: Boolean get() = status == AnswerStatus.CORRECT
}

@Serializable
data class SubjectRatios(
    val publicPercent: Int = 30,
    val specBasicPercent: Int = 42,
    val specLawPercent: Int = 28,
) {
    val isOfficialDefault: Boolean
        get() = publicPercent == 30 && specBasicPercent == 42 && specLawPercent == 28

    /**
     * 调整公共图片题占比时，按原有专业内部比例（默认 60:40）自动分配剩余占比，始终保持三科合计 100%。
     */
    fun withPublicPercent(newPublic: Int): SubjectRatios {
        val pub = newPublic.coerceIn(0, 100)
        val remaining = 100 - pub
        if (remaining == 0) return SubjectRatios(100, 0, 0)
        val oldSpecTotal = specBasicPercent + specLawPercent
        val basicShare = if (oldSpecTotal > 0) specBasicPercent.toDouble() / oldSpecTotal else 0.60
        val basic = (remaining * basicShare).toInt().coerceIn(0, remaining)
        val law = remaining - basic
        return SubjectRatios(pub, basic, law)
    }

    /**
     * 固定公共图片题占比不变，调整专业基础占比，法律法规自动补足至 100%。
     */
    fun withSpecBasicPercent(newBasic: Int): SubjectRatios {
        val maxBasic = (100 - publicPercent).coerceAtLeast(0)
        val basic = newBasic.coerceIn(0, maxBasic)
        val law = (100 - publicPercent - basic).coerceAtLeast(0)
        return SubjectRatios(publicPercent, basic, law)
    }

    /**
     * 固定公共图片题占比不变，调整法律法规占比，专业基础自动补足至 100%。
     */
    fun withSpecLawPercent(newLaw: Int): SubjectRatios {
        val maxLaw = (100 - publicPercent).coerceAtLeast(0)
        val law = newLaw.coerceIn(0, maxLaw)
        val basic = (100 - publicPercent - law).coerceAtLeast(0)
        return SubjectRatios(publicPercent, basic, law)
    }

    companion object {
        val OFFICIAL = SubjectRatios(30, 42, 28)
        val BALANCED = SubjectRatios(34, 33, 33)
        val IMAGE_FOCUS = SubjectRatios(50, 30, 20)
        val LAW_FOCUS = SubjectRatios(20, 30, 50)
        val SPEC_ONLY = SubjectRatios(0, 60, 40)
    }
}

@Serializable
data class ExamConfig(
    val title: String = "标准辐射安全模拟考",
    val totalQuestions: Int = 50,
    val durationMinutes: Int = 60,
    val publicPercent: Int = 30,
    val specBasicPercent: Int = 42,
    val specLawPercent: Int = 28,
    val passPercent: Int = 75,
    val prioritizeWeakQuestions: Boolean = false,
    val shuffleOptions: Boolean = false,
    val isFullBank: Boolean = false,
    val untimed: Boolean = false,
) {
    val ratios: SubjectRatios
        get() = SubjectRatios(publicPercent, specBasicPercent, specLawPercent)

    fun withRatios(r: SubjectRatios): ExamConfig = copy(
        publicPercent = r.publicPercent,
        specBasicPercent = r.specBasicPercent,
        specLawPercent = r.specLawPercent,
    )

    companion object {
        /**
         * 官方标准 120 分考核卷配置（默认 30% / 42% / 28%，支持自定义调整）：
         * - 公共图片题库（30%）：12 单选 (24分) + 3 多选 (12分) = 15 题 / 36 分
         * - 专业基础（占专业 60%，总卷 42%）：17 单选 (34分) + 4 多选 (16分) = 21 题 / 50 分
         * - 法律法规（占专业 40%，总卷 28%）：11 单选 (22分) + 3 多选 (12分) = 14 题 / 34 分
         * - 合计：40 单选 (80分) + 10 多选 (40分) = 50 题 / 120 分，60 分钟，90 分及格（75%）
         */
        val STANDARD = ExamConfig(
            title = "标准考核模拟卷（50题）",
            totalQuestions = 50,
            durationMinutes = 60,
            publicPercent = 30,
            specBasicPercent = 42,
            specLawPercent = 28,
            passPercent = 75,
        )

        val QUICK_25 = ExamConfig(
            title = "快速模拟卷（25题）",
            totalQuestions = 25,
            durationMinutes = 30,
            publicPercent = 30,
            specBasicPercent = 42,
            specLawPercent = 28,
            passPercent = 75,
        )

        val FULL_100 = ExamConfig(
            title = "强化冲刺卷（100题）",
            totalQuestions = 100,
            durationMinutes = 90,
            publicPercent = 30,
            specBasicPercent = 42,
            specLawPercent = 28,
            passPercent = 75,
        )

        /**
         * 全量模式：包含两套题库全部 623 题（379 单选 + 244 多选，满分 1734 分），不限时正计时。
         */
        val FULL_ALL = ExamConfig(
            title = "全量通关模拟考（全部 623 题）",
            totalQuestions = 623,
            durationMinutes = 0,
            publicPercent = 33,
            specBasicPercent = 48,
            specLawPercent = 19,
            passPercent = 75,
            isFullBank = true,
            untimed = true,
        )
    }
}

data class ExamQuota(
    val publicSingle: Int,
    val publicMulti: Int,
    val specBasicSingle: Int,
    val specBasicMulti: Int,
    val specLawSingle: Int,
    val specLawMulti: Int,
) {
    val publicTotal: Int get() = publicSingle + publicMulti
    val specBasicTotal: Int get() = specBasicSingle + specBasicMulti
    val specLawTotal: Int get() = specLawSingle + specLawMulti
    val singleTotal: Int get() = publicSingle + specBasicSingle + specLawSingle
    val multiTotal: Int get() = publicMulti + specBasicMulti + specLawMulti
    val totalQuestions: Int get() = singleTotal + multiTotal
    val maxScore: Int get() = singleTotal * 2 + multiTotal * 4
    val publicPoints: Int get() = publicSingle * 2 + publicMulti * 4
    val specBasicPoints: Int get() = specBasicSingle * 2 + specBasicMulti * 4
    val specLawPoints: Int get() = specLawSingle * 2 + specLawMulti * 4
}

@Serializable
data class CategoryScoreSummary(
    val categoryKey: String,
    val totalQuestions: Int,
    val fullCorrectCount: Int,
    val partialCount: Int,
    val wrongCount: Int,
    val earnedPoints: Int,
    val maxPoints: Int,
)

@Serializable
data class ExamRecord(
    val id: String,
    val timestampMillis: Long,
    val title: String,
    val totalQuestions: Int,
    val earnedScore: Int,
    val maxScore: Int,
    val passScore: Int,
    val passed: Boolean,
    val durationSeconds: Int,
    val singleCorrect: Int,
    val singleTotal: Int,
    val multiFullCorrect: Int,
    val multiPartial: Int,
    val multiTotal: Int,
    val categoryBreakdown: List<CategoryScoreSummary> = emptyList(),
    val questionIds: List<String> = emptyList(),
    val userAnswers: Map<String, List<String>> = emptyMap(),
    val optionOrders: Map<String, List<String>> = emptyMap(),
)

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
data class UserProgress(
    val masteredIds: Set<String> = emptySet(),
    val wrongCountMap: Map<String, Int> = emptyMap(),
    val favoriteIds: Set<String> = emptySet(),
    val totalAttemptedCount: Int = 0,
    val totalCorrectCount: Int = 0,
    val lastIndexByDeck: Map<String, Int> = emptyMap(),
    val examHistory: List<ExamRecord> = emptyList(),
    val autoAdvanceOnCorrect: Boolean = false,
    val removeWrongWhenMastered: Boolean = true,
    val shuffleOptions: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val subjectRatios: SubjectRatios = SubjectRatios.OFFICIAL,
    val smartPracticeCount: Int = 50,
    val categoryPracticeLimit: Int = 0, // 0 表示不限（全部题）
)
