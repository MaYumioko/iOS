package com.radiationsafety.quiz.model

import kotlinx.serialization.Serializable

@Serializable
data class QuestionBankPayload(
    val version: String = "2022.01",
    val generatedAt: String = "",
    val stats: BankStats = BankStats(),
    val questions: List<Question> = emptyList(),
)

@Serializable
data class BankStats(
    val total: Int = 0,
    val publicImage: Int = 0,
    val specBasic: Int = 0,
    val specLaw: Int = 0,
    val uniqueImages: Int = 0,
)

@Serializable
data class Question(
    val id: String,
    val number: Int,
    val bank: String,       // "public" | "specialized"
    val category: String,   // "public_image" | "spec_basic" | "spec_law"
    val type: String,       // "single" | "multi"
    val stem: String,
    val stemImages: List<String> = emptyList(),
    val options: List<QuestionOption> = emptyList(),
    val answer: List<String> = emptyList(),
    val topic: String = "",
    val explanation: String = "",
    val keyTip: String = "",
    val reference: String = "",
) {
    val questionCategory: QuestionCategory
        get() = QuestionCategory.fromKey(category)

    val questionType: QuestionType
        get() = if (type == "multi") QuestionType.MULTI else QuestionType.SINGLE

    val isMulti: Boolean
        get() = type == "multi"

    val isSingle: Boolean
        get() = type == "single"

    val maxPoints: Int
        get() = if (isMulti) 4 else 2

    val hasAnyImage: Boolean
        get() = stemImages.isNotEmpty() || options.any { !it.image.isNullOrBlank() }

    val hasOptionImages: Boolean
        get() = options.any { !it.image.isNullOrBlank() }

    val hasExplanation: Boolean
        get() = explanation.isNotBlank() || keyTip.isNotBlank() || topic.isNotBlank()

    val answerSet: Set<String>
        get() = answer.toSet()

    val formattedAnswer: String
        get() = answer.joinToString("、")
}

@Serializable
data class QuestionOption(
    val label: String,
    val text: String = "",
    val image: String? = null,
)

data class DisplayedOption(
    val displayLabel: String,
    val originalLabel: String,
    val text: String = "",
    val image: String? = null,
)

data class ResolvedQuestionOptions(
    val options: List<DisplayedOption>,
    val isShuffled: Boolean,
    val originalToDisplay: Map<String, String>,
    val displayToOriginal: Map<String, String>,
) {
    fun formatLabelsForDisplay(originalLabels: Collection<String>): String =
        originalLabels
            .map { originalToDisplay[it] ?: it }
            .distinct()
            .sorted()
            .joinToString("、")

    fun mappingSummary(): String =
        options.joinToString(" · ") { "${it.displayLabel}=原${it.originalLabel}" }
}

enum class QuestionCategory(
    val key: String,
    val displayName: String,
    val shortName: String,
    val weightDescription: String,
) {
    PUBLIC_IMAGE(
        key = "public_image",
        displayName = "公共题库 · 图片类试题",
        shortName = "公共图片题",
        weightDescription = "考卷占比 30%",
    ),
    SPEC_BASIC(
        key = "spec_basic",
        displayName = "科研生产 · 辐射防护基础",
        shortName = "专业基础",
        weightDescription = "专业占比 60%（总卷 42%）",
    ),
    SPEC_LAW(
        key = "spec_law",
        displayName = "科研生产 · 辐射安全法规",
        shortName = "法律法规",
        weightDescription = "专业占比 40%（总卷 28%）",
    );

    companion object {
        fun fromKey(key: String): QuestionCategory =
            entries.firstOrNull { it.key == key } ?: SPEC_BASIC
    }
}

enum class QuestionType(val key: String, val displayName: String, val points: Int) {
    SINGLE("single", "单选题", 2),
    MULTI("multi", "多选题", 4),
}

enum class TypeFilter(val label: String) {
    ALL("全部题型"),
    SINGLE("仅单选"),
    MULTI("仅多选"),
}
