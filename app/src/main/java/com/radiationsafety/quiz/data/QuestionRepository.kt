package com.radiationsafety.quiz.data

import android.content.Context
import com.radiationsafety.quiz.model.BankStats
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.model.QuestionBankPayload
import com.radiationsafety.quiz.model.QuestionCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class QuestionRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private var cachedPayload: QuestionBankPayload? = null
    private var indexById: Map<String, Question> = emptyMap()

    suspend fun loadQuestions(): QuestionBankPayload = withContext(Dispatchers.IO) {
        cachedPayload?.let { return@withContext it }
        val rawText = context.assets.open("data/questions.json").bufferedReader().use { it.readText() }
        val payload = json.decodeFromString<QuestionBankPayload>(rawText)
        cachedPayload = payload
        indexById = payload.questions.associateBy { it.id }
        payload
    }

    fun getAllQuestions(): List<Question> = cachedPayload?.questions.orEmpty()

    fun getStats(): BankStats = cachedPayload?.stats ?: BankStats()

    fun getQuestionById(id: String): Question? = indexById[id]

    fun getQuestionsByIds(ids: List<String>): List<Question> = ids.mapNotNull { indexById[it] }

    fun getByCategory(category: QuestionCategory): List<Question> =
        getAllQuestions().filter { it.category == category.key }

    fun getByTopic(topic: String, categoryFilter: QuestionCategory? = null): List<Question> =
        getAllQuestions().filter { q ->
            q.topic == topic && (categoryFilter == null || q.category == categoryFilter.key)
        }

    fun search(query: String, categoryFilter: QuestionCategory? = null): List<Question> {
        val trimmed = query.trim()
        val base = if (categoryFilter != null) getByCategory(categoryFilter) else getAllQuestions()
        if (trimmed.isEmpty()) return base.take(80)
        val keywords = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return base.filter { q ->
            val searchable = buildString {
                append(q.number)
                append(' ')
                append(q.topic)
                append(' ')
                append(q.stem)
                for (opt in q.options) {
                    append(' ')
                    append(opt.text)
                }
                if (q.explanation.isNotBlank()) {
                    append(' ')
                    append(q.explanation)
                }
                if (q.keyTip.isNotBlank()) {
                    append(' ')
                    append(q.keyTip)
                }
                if (q.reference.isNotBlank()) {
                    append(' ')
                    append(q.reference)
                }
            }
            keywords.all { kw -> searchable.contains(kw, ignoreCase = true) }
        }
    }
}
