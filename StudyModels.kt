package com.example.model

enum class StudyTab {
    HOME,
    EXPLAIN,
    NOTES,
    QUIZ,
    QA
}

enum class ExplanationLevel(val label: String, val promptHint: String) {
    BEGINNER("Beginner", "simple everyday language, relatable analogies, zero unexplained jargon"),
    INTERMEDIATE("High School", "clear academic explanation with concrete examples and key definitions"),
    ADVANCED("Deep Dive", "rigorous university-level breakdown with underlying principles and nuance")
}

enum class NotesStyle(val label: String, val promptHint: String) {
    SUMMARY("Concise Summary", "clear executive summary with core takeaways"),
    BULLETS("Structured Outline", "organized bullet-style revision concepts and definitions"),
    CHEAT_SHEET("Exam Cheat Sheet", "high-yield facts, formulas, quick-recall rules, and common traps")
}

enum class QuizDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Challenge")
}

enum class SubjectFilter(val label: String) {
    ALL("General"),
    SCIENCE("Science"),
    MATH("Math"),
    CODING("Coding"),
    HISTORY("History"),
    LITERATURE("Literature")
}

data class NoteConcept(
    val term: String,
    val explanation: String
)

data class GeneratedStudyNotes(
    val title: String,
    val summary: String,
    val keyConcepts: List<NoteConcept>,
    val importantFacts: List<String>,
    val studyTips: List<String>
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedQuiz(
    val title: String,
    val questions: List<QuizQuestion>
)

data class QaMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface TextAiState {
    data object Idle : TextAiState
    data object Loading : TextAiState
    data class Streaming(val text: String) : TextAiState
    data class Success(val text: String) : TextAiState
    data class Error(val message: String) : TextAiState
}

sealed interface NotesUiState {
    data object Idle : NotesUiState
    data object Loading : NotesUiState
    data class Success(val notes: GeneratedStudyNotes) : NotesUiState
    data class Error(val message: String) : NotesUiState
}

sealed interface QuizUiState {
    data object Idle : QuizUiState
    data object Loading : QuizUiState
    data class Ready(val quiz: GeneratedQuiz) : QuizUiState
    data class Error(val message: String) : QuizUiState
}
