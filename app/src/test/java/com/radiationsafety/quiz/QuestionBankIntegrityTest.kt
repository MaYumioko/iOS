package com.radiationsafety.quiz

import com.radiationsafety.quiz.model.QuestionBankPayload
import com.radiationsafety.quiz.ui.screens.STANDARD_KNOWLEDGE_TOPICS
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuestionBankIntegrityTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Test
    fun questionsJson_deserializesAndCoversAll623ExplanationsAnd21Topics() {
        val candidates = listOf(
            File("src/main/assets/data/questions.json"),
            File("app/src/main/assets/data/questions.json"),
        )
        val jsonFile = candidates.firstOrNull { it.exists() }
            ?: error("questions.json not found from working dir ${File(".").absolutePath}")

        val payload = json.decodeFromString<QuestionBankPayload>(jsonFile.readText(Charsets.UTF_8))
        assertEquals(623, payload.questions.size)
        assertEquals(623, payload.questions.map { it.id }.toSet().size)

        val validTopics = STANDARD_KNOWLEDGE_TOPICS.map { it.name }.toSet()
        assertEquals(21, validTopics.size)

        val seenTopics = mutableSetOf<String>()
        for (q in payload.questions) {
            assertTrue("${q.id} should have explanation", q.hasExplanation)
            assertTrue("${q.id} invalid topic '${q.topic}'", q.topic in validTopics)
            assertTrue("${q.id} explanation too short", q.explanation.trim().length >= 40)
            assertTrue("${q.id} keyTip too short", q.keyTip.trim().length >= 10)
            assertFalse("${q.id} explanation contains **", q.explanation.contains("**"))
            assertFalse("${q.id} keyTip contains **", q.keyTip.contains("**"))
            assertTrue("${q.id} must have non-empty answer", q.answer.isNotEmpty())
            val optionLabels = q.options.map { it.label }.toSet()
            assertTrue(
                "${q.id} answer ${q.answer} not subset of options $optionLabels",
                q.answer.all { it in optionLabels },
            )
            seenTopics.add(q.topic)
        }

        assertEquals(21, seenTopics.size)
    }
}
