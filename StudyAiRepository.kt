package com.example.ai

import android.util.Log
import com.example.model.ExplanationLevel
import com.example.model.GeneratedQuiz
import com.example.model.GeneratedStudyNotes
import com.example.model.NoteConcept
import com.example.model.NotesStyle
import com.example.model.QaMessage
import com.example.model.QuizDifficulty
import com.example.model.QuizQuestion
import com.example.model.SubjectFilter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "StudyAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class StudyAiRepository {

    private val studyTutorInstruction: Content by lazy {
        content {
            text(
                "You are AI Study Buddy, a warm, encouraging, and crystal-clear tutor for students. " +
                    "Break down ideas step-by-step, use helpful analogies, avoid fluff, and keep formatting clean and easy to scan."
            )
        }
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studyTutorInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val notesSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Clear study notes title"),
                "summary" to Schema.string(description = "2 to 3 sentence plain-English overview"),
                "keyConcepts" to Schema.array(
                    description = "4 to 6 key concepts or vocabulary terms",
                    items = Schema.obj(
                        properties = mapOf(
                            "term" to Schema.string(description = "Concept or term name"),
                            "explanation" to Schema.string(description = "Concise, student-friendly explanation")
                        )
                    )
                ),
                "importantFacts" to Schema.array(
                    description = "4 to 6 essential facts, formulas, or rules to remember",
                    items = Schema.string()
                ),
                "studyTips" to Schema.array(
                    description = "2 to 3 practical memory tricks or exam tips",
                    items = Schema.string()
                )
            )
        )
    }

    private fun createNotesModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studyTutorInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = notesSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryNotesModel by lazy {
        createNotesModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackNotesModel by lazy {
        createNotesModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val quizSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "quizTitle" to Schema.string(description = "Title for the multiple-choice quiz"),
                "questions" to Schema.array(
                    description = "List of multiple-choice questions",
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Clear question stem"),
                            "options" to Schema.array(
                                description = "Exactly 4 plausible answer choices",
                                items = Schema.string()
                            ),
                            "correctIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the correct option"),
                            "explanation" to Schema.string(description = "Short explanation of why the correct option is right")
                        )
                    )
                )
            )
        )
    }

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studyTutorInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQuizModel by lazy {
        createQuizModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamTopicExplanation(
        topic: String,
        level: ExplanationLevel,
        focusNote: String,
        onChunk: (String) -> Unit
    ): String {
        val focusClause = if (focusNote.isNotBlank()) {
            "\nSpecific focus or question from the student: $focusNote"
        } else {
            ""
        }
        val prompt = """
            Explain the topic "$topic" at a ${level.label} level (${level.promptHint}).$focusClause
            
            Organize your response with these exact clear section headings (using ### Heading):
            ### Big Picture
            ### How It Works
            ### Everyday Analogy
            ### Key Takeaways
            ### Watch Out For
            
            Use concise bullet points (- item) where helpful. Keep paragraphs short and readable on mobile.
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateStudyNotes(
        sourceInput: String,
        style: NotesStyle
    ): GeneratedStudyNotes {
        val prompt = """
            Create student study notes in the "${style.label}" style (${style.promptHint}) for the following topic or study material:
            
            "$sourceInput"
            
            Make sure every concept, fact, and tip is accurate, memorable, and easy to revise before a test.
        """.trimIndent()

        val jsonString = runWithFallback(primaryNotesModel, fallbackNotesModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("The AI returned empty study notes. Please try again.")
        }

        val json = JSONObject(jsonString)
        val title = json.optString("title", sourceInput.take(50))
        val summary = json.optString("summary", "")

        val conceptsJson = json.optJSONArray("keyConcepts")
        val concepts = buildList {
            if (conceptsJson != null) {
                for (i in 0 until conceptsJson.length()) {
                    val obj = conceptsJson.optJSONObject(i) ?: continue
                    val term = obj.optString("term").trim()
                    val explanation = obj.optString("explanation").trim()
                    if (term.isNotEmpty() && explanation.isNotEmpty()) {
                        add(NoteConcept(term = term, explanation = explanation))
                    }
                }
            }
        }

        val factsJson = json.optJSONArray("importantFacts")
        val facts = buildList {
            if (factsJson != null) {
                for (i in 0 until factsJson.length()) {
                    val fact = factsJson.optString(i).trim()
                    if (fact.isNotEmpty()) add(fact)
                }
            }
        }

        val tipsJson = json.optJSONArray("studyTips")
        val tips = buildList {
            if (tipsJson != null) {
                for (i in 0 until tipsJson.length()) {
                    val tip = tipsJson.optString(i).trim()
                    if (tip.isNotEmpty()) add(tip)
                }
            }
        }

        return GeneratedStudyNotes(
            title = title,
            summary = summary,
            keyConcepts = concepts,
            importantFacts = facts,
            studyTips = tips
        )
    }

    suspend fun generateQuiz(
        topic: String,
        difficulty: QuizDifficulty,
        questionCount: Int
    ): GeneratedQuiz {
        val prompt = """
            Generate a $questionCount-question multiple-choice quiz on "$topic" at ${difficulty.label} difficulty.
            Each question MUST have exactly 4 distinct answer choices and a valid zero-based correctIndex (0, 1, 2, or 3).
            Include a clear 1-2 sentence explanation for why the correct answer is right.
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("The AI returned an empty quiz. Please try again.")
        }

        val json = JSONObject(jsonString)
        val quizTitle = json.optString("quizTitle", "$topic Quiz")
        val questionsJson = json.optJSONArray("questions")
            ?: throw IllegalStateException("No quiz questions were generated.")

        val questions = buildList {
            for (i in 0 until questionsJson.length()) {
                val obj = questionsJson.optJSONObject(i) ?: continue
                val stem = obj.optString("question").trim()
                val optionsArray = obj.optJSONArray("options") ?: continue
                val options = (0 until optionsArray.length())
                    .map { optionsArray.optString(it).trim() }
                    .filter { it.isNotEmpty() }
                if (stem.isNotEmpty() && options.size >= 2) {
                    val rawIndex = obj.optInt("correctIndex", 0)
                    val safeIndex = rawIndex.coerceIn(0, options.lastIndex)
                    val explanation = obj.optString("explanation", "")
                    add(
                        QuizQuestion(
                            question = stem,
                            options = options.take(4),
                            correctIndex = safeIndex.coerceAtMost(3),
                            explanation = explanation
                        )
                    )
                }
            }
        }

        if (questions.isEmpty()) {
            throw IllegalStateException("Could not parse any valid questions. Please try another topic.")
        }

        return GeneratedQuiz(title = quizTitle, questions = questions)
    }

    suspend fun streamQaReply(
        historyMessages: List<QaMessage>,
        userQuestion: String,
        subject: SubjectFilter,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory = historyMessages
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val prompt = if (subject == SubjectFilter.ALL) {
            userQuestion
        } else {
            "[Subject context: ${subject.label}] $userQuestion"
        }

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
