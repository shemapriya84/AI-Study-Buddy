package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StudyAiRepository
import com.example.model.ExplanationLevel
import com.example.model.NotesStyle
import com.example.model.NotesUiState
import com.example.model.QaMessage
import com.example.model.QuizDifficulty
import com.example.model.QuizUiState
import com.example.model.StudyTab
import com.example.model.SubjectFilter
import com.example.model.TextAiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudyBuddyViewModel"

data class StudyBuddyUiState(
    val currentTab: StudyTab = StudyTab.HOME,
    val isDarkThemeOverride: Boolean? = null,
    val quickSearchTopic: String = "",
    val recentTopics: List<String> = emptyList(),
    val topicsExplainedCount: Int = 0,
    val notesCreatedCount: Int = 0,
    val quizzesCompletedCount: Int = 0,
    // Topic Explainer
    val explainTopic: String = "",
    val explainFocus: String = "",
    val explainLevel: ExplanationLevel = ExplanationLevel.BEGINNER,
    val explainState: TextAiState = TextAiState.Idle,
    // Study Notes
    val notesInput: String = "",
    val notesStyle: NotesStyle = NotesStyle.BULLETS,
    val notesState: NotesUiState = NotesUiState.Idle,
    // Quiz
    val quizTopic: String = "",
    val quizDifficulty: QuizDifficulty = QuizDifficulty.MEDIUM,
    val quizQuestionCount: Int = 5,
    val quizState: QuizUiState = QuizUiState.Idle,
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val quizScore: Int = 0,
    val isQuizFinished: Boolean = false,
    val answeredCorrectlyHistory: List<Boolean> = emptyList(),
    // Q&A Chat
    val qaSubject: SubjectFilter = SubjectFilter.ALL,
    val qaInput: String = "",
    val qaMessages: List<QaMessage> = emptyList(),
    val isQaGenerating: Boolean = false,
    val qaError: String? = null
)

class StudyBuddyViewModel(
    private val repository: StudyAiRepository = StudyAiRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudyBuddyUiState())
    val uiState: StateFlow<StudyBuddyUiState> = _uiState.asStateFlow()

    private var explainJob: Job? = null
    private var notesJob: Job? = null
    private var quizJob: Job? = null
    private var qaJob: Job? = null
    private var messageIdCounter = 1L

    fun selectTab(tab: StudyTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        _uiState.update { it.copy(isDarkThemeOverride = !currentlyDark) }
    }

    fun updateQuickSearchTopic(value: String) {
        _uiState.update { it.copy(quickSearchTopic = value) }
    }

    fun launchTopicInTab(topic: String, targetTab: StudyTab) {
        val cleanTopic = topic.trim()
        _uiState.update { state ->
            when (targetTab) {
                StudyTab.EXPLAIN -> state.copy(
                    currentTab = targetTab,
                    explainTopic = if (cleanTopic.isNotEmpty()) cleanTopic else state.explainTopic
                )
                StudyTab.NOTES -> state.copy(
                    currentTab = targetTab,
                    notesInput = if (cleanTopic.isNotEmpty()) cleanTopic else state.notesInput
                )
                StudyTab.QUIZ -> state.copy(
                    currentTab = targetTab,
                    quizTopic = if (cleanTopic.isNotEmpty()) cleanTopic else state.quizTopic
                )
                StudyTab.QA -> state.copy(
                    currentTab = targetTab,
                    qaInput = if (cleanTopic.isNotEmpty()) "Explain $cleanTopic simply" else state.qaInput
                )
                StudyTab.HOME -> state.copy(currentTab = StudyTab.HOME)
            }
        }
        if (cleanTopic.isNotEmpty()) {
            when (targetTab) {
                StudyTab.EXPLAIN -> generateExplanation()
                StudyTab.NOTES -> generateNotes()
                StudyTab.QUIZ -> generateQuiz()
                else -> Unit
            }
        }
    }

    private fun recordRecentTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty() || clean.length > 60) return
        _uiState.update { state ->
            val updated = (listOf(clean) + state.recentTopics.filterNot { it.equals(clean, ignoreCase = true) }).take(6)
            state.copy(recentTopics = updated)
        }
    }

    // --- Topic Explainer ---

    fun updateExplainTopic(topic: String) {
        _uiState.update { it.copy(explainTopic = topic) }
    }

    fun updateExplainFocus(focus: String) {
        _uiState.update { it.copy(explainFocus = focus) }
    }

    fun selectExplainLevel(level: ExplanationLevel) {
        _uiState.update { it.copy(explainLevel = level) }
    }

    fun generateExplanation() {
        val topic = _uiState.value.explainTopic.trim()
        if (topic.isEmpty()) {
            _uiState.update { it.copy(explainState = TextAiState.Error("Please enter a topic you would like explained.")) }
            return
        }
        val level = _uiState.value.explainLevel
        val focus = _uiState.value.explainFocus.trim()
        recordRecentTopic(topic)

        explainJob?.cancel()
        explainJob = viewModelScope.launch {
            _uiState.update { it.copy(explainState = TextAiState.Loading) }
            try {
                val result = repository.streamTopicExplanation(
                    topic = topic,
                    level = level,
                    focusNote = focus,
                    onChunk = { partial ->
                        _uiState.update { it.copy(explainState = TextAiState.Streaming(partial)) }
                    }
                )
                if (result.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            explainState = TextAiState.Success(result),
                            topicsExplainedCount = it.topicsExplainedCount + 1
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(explainState = TextAiState.Error("The AI returned an empty explanation. Please try again."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Topic explanation timed out", e)
                _uiState.update {
                    it.copy(explainState = TextAiState.Error("The explanation took too long. Please check your connection and try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Topic explanation failed", e)
                _uiState.update {
                    it.copy(explainState = TextAiState.Error(e.localizedMessage ?: "Failed to generate explanation."))
                }
            }
        }
    }

    // --- Study Notes Generator ---

    fun updateNotesInput(input: String) {
        _uiState.update { it.copy(notesInput = input) }
    }

    fun selectNotesStyle(style: NotesStyle) {
        _uiState.update { it.copy(notesStyle = style) }
    }

    fun generateNotes() {
        val source = _uiState.value.notesInput.trim()
        if (source.isEmpty()) {
            _uiState.update { it.copy(notesState = NotesUiState.Error("Please enter a topic or paste text to turn into notes.")) }
            return
        }
        val style = _uiState.value.notesStyle
        if (source.length <= 50) recordRecentTopic(source)

        notesJob?.cancel()
        notesJob = viewModelScope.launch {
            _uiState.update { it.copy(notesState = NotesUiState.Loading) }
            try {
                val notes = repository.generateStudyNotes(source, style)
                _uiState.update {
                    it.copy(
                        notesState = NotesUiState.Success(notes),
                        notesCreatedCount = it.notesCreatedCount + 1
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Notes generation timed out", e)
                _uiState.update {
                    it.copy(notesState = NotesUiState.Error("Generating notes timed out. Please try a shorter excerpt or retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Notes generation failed", e)
                _uiState.update {
                    it.copy(notesState = NotesUiState.Error(e.localizedMessage ?: "Could not generate study notes."))
                }
            }
        }
    }

    // --- Multiple-Choice Quiz Generator ---

    fun updateQuizTopic(topic: String) {
        _uiState.update { it.copy(quizTopic = topic) }
    }

    fun selectQuizDifficulty(difficulty: QuizDifficulty) {
        _uiState.update { it.copy(quizDifficulty = difficulty) }
    }

    fun selectQuizQuestionCount(count: Int) {
        _uiState.update { it.copy(quizQuestionCount = count) }
    }

    fun generateQuiz() {
        val topic = _uiState.value.quizTopic.trim()
        if (topic.isEmpty()) {
            _uiState.update { it.copy(quizState = QuizUiState.Error("Please enter a topic for your quiz.")) }
            return
        }
        val difficulty = _uiState.value.quizDifficulty
        val count = _uiState.value.quizQuestionCount
        recordRecentTopic(topic)

        quizJob?.cancel()
        quizJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    quizState = QuizUiState.Loading,
                    currentQuestionIndex = 0,
                    selectedOptionIndex = null,
                    quizScore = 0,
                    isQuizFinished = false,
                    answeredCorrectlyHistory = emptyList()
                )
            }
            try {
                val quiz = repository.generateQuiz(topic, difficulty, count)
                _uiState.update { it.copy(quizState = QuizUiState.Ready(quiz)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _uiState.update {
                    it.copy(quizState = QuizUiState.Error("Quiz generation timed out. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _uiState.update {
                    it.copy(quizState = QuizUiState.Error(e.localizedMessage ?: "Failed to build quiz."))
                }
            }
        }
    }

    fun selectQuizOption(optionIndex: Int) {
        val state = _uiState.value
        if (state.selectedOptionIndex != null || state.isQuizFinished) return
        val ready = state.quizState as? QuizUiState.Ready ?: return
        val currentQ = ready.quiz.questions.getOrNull(state.currentQuestionIndex) ?: return
        val isCorrect = optionIndex == currentQ.correctIndex
        _uiState.update {
            it.copy(
                selectedOptionIndex = optionIndex,
                quizScore = if (isCorrect) it.quizScore + 1 else it.quizScore,
                answeredCorrectlyHistory = it.answeredCorrectlyHistory + isCorrect
            )
        }
    }

    fun advanceQuizQuestion() {
        val state = _uiState.value
        val ready = state.quizState as? QuizUiState.Ready ?: return
        val nextIndex = state.currentQuestionIndex + 1
        if (nextIndex >= ready.quiz.questions.size) {
            _uiState.update {
                it.copy(
                    isQuizFinished = true,
                    quizzesCompletedCount = it.quizzesCompletedCount + 1
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = nextIndex,
                    selectedOptionIndex = null
                )
            }
        }
    }

    fun retakeCurrentQuiz() {
        _uiState.update {
            it.copy(
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                quizScore = 0,
                isQuizFinished = false,
                answeredCorrectlyHistory = emptyList()
            )
        }
    }

    fun resetQuizToSetup() {
        _uiState.update {
            it.copy(
                quizState = QuizUiState.Idle,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                quizScore = 0,
                isQuizFinished = false,
                answeredCorrectlyHistory = emptyList()
            )
        }
    }

    // --- Interactive Q&A Chat ---

    fun selectQaSubject(subject: SubjectFilter) {
        _uiState.update { it.copy(qaSubject = subject) }
    }

    fun updateQaInput(text: String) {
        _uiState.update { it.copy(qaInput = text, qaError = null) }
    }

    fun sendQaQuestion(customPrompt: String? = null) {
        val questionText = (customPrompt ?: _uiState.value.qaInput).trim()
        if (questionText.isEmpty()) {
            _uiState.update { it.copy(qaError = "Please enter a question to ask your Study Buddy.") }
            return
        }
        if (_uiState.value.isQaGenerating) return

        val historyBeforeTurn = _uiState.value.qaMessages
        val subject = _uiState.value.qaSubject
        val userMsgId = messageIdCounter++
        val aiMsgId = messageIdCounter++

        val userMsg = QaMessage(id = userMsgId, isUser = true, text = questionText)
        val placeholderAiMsg = QaMessage(id = aiMsgId, isUser = false, text = "", isStreaming = true)

        _uiState.update {
            it.copy(
                qaInput = if (customPrompt == null) "" else it.qaInput,
                qaMessages = it.qaMessages + userMsg + placeholderAiMsg,
                isQaGenerating = true,
                qaError = null
            )
        }

        qaJob?.cancel()
        qaJob = viewModelScope.launch {
            try {
                val finalReply = repository.streamQaReply(
                    historyMessages = historyBeforeTurn,
                    userQuestion = questionText,
                    subject = subject,
                    onChunk = { partial ->
                        _uiState.update { state ->
                            state.copy(
                                qaMessages = state.qaMessages.map { msg ->
                                    if (msg.id == aiMsgId) msg.copy(text = partial, isStreaming = true) else msg
                                }
                            )
                        }
                    }
                )
                if (finalReply.isBlank()) {
                    _uiState.update { state ->
                        state.copy(
                            qaMessages = state.qaMessages.filterNot { it.id == aiMsgId },
                            isQaGenerating = false,
                            qaError = "The AI returned an empty response. Please try asking again."
                        )
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            qaMessages = state.qaMessages.map { msg ->
                                if (msg.id == aiMsgId) msg.copy(text = finalReply, isStreaming = false) else msg
                            },
                            isQaGenerating = false
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Q&A reply timed out", e)
                _uiState.update { state ->
                    state.copy(
                        qaMessages = state.qaMessages.filterNot { it.id == aiMsgId && it.text.isBlank() }
                            .map { if (it.id == aiMsgId) it.copy(isStreaming = false) else it },
                        isQaGenerating = false,
                        qaError = "Response timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Q&A reply failed", e)
                _uiState.update { state ->
                    state.copy(
                        qaMessages = state.qaMessages.filterNot { it.id == aiMsgId && it.text.isBlank() }
                            .map { if (it.id == aiMsgId) it.copy(isStreaming = false) else it },
                        isQaGenerating = false,
                        qaError = e.localizedMessage ?: "Unable to answer right now. Please try again."
                    )
                }
            }
        }
    }

    fun clearQaChat() {
        qaJob?.cancel()
        _uiState.update {
            it.copy(
                qaMessages = emptyList(),
                isQaGenerating = false,
                qaError = null
            )
        }
    }
}
