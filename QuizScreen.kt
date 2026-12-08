package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.QuizDifficulty
import com.example.model.QuizQuestion
import com.example.model.QuizUiState
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.SectionHeaderBanner
import com.example.ui.theme.AmberGold
import com.example.ui.theme.SageTeal
import com.example.ui.theme.TerracottaCoral
import com.example.viewmodel.StudyBuddyUiState

private val QUIZ_SAMPLES = listOf(
    "Solar System",
    "Python Basics",
    "Human Anatomy",
    "World Geography"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(
    uiState: StudyBuddyUiState,
    onTopicChange: (String) -> Unit,
    onDifficultyChange: (QuizDifficulty) -> Unit,
    onCountChange: (Int) -> Unit,
    onGenerateQuiz: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onRetakeQuiz: () -> Unit,
    onNewQuiz: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackHome)

    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeaderBanner(
                title = stringResource(R.string.quiz_title),
                subtitle = stringResource(R.string.quiz_subtitle),
                icon = Icons.Rounded.Quiz,
                accentColor = TerracottaCoral,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
            )
        }

        when (val state = uiState.quizState) {
            QuizUiState.Idle, is QuizUiState.Error -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.quizTopic,
                                onValueChange = onTopicChange,
                                label = { Text("Quiz topic") },
                                placeholder = { Text("e.g. Algebra, Periodic Table, Java Loops") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_topic_input"),
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        onGenerateQuiz()
                                    }
                                )
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Difficulty",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QuizDifficulty.entries.forEach { difficulty ->
                                        FilterChip(
                                            selected = uiState.quizDifficulty == difficulty,
                                            onClick = { onDifficultyChange(difficulty) },
                                            label = { Text(difficulty.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            ),
                                            modifier = Modifier.testTag("quiz_diff_${difficulty.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Number of Questions",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(3, 5, 7).forEach { count ->
                                        FilterChip(
                                            selected = uiState.quizQuestionCount == count,
                                            onClick = { onCountChange(count) },
                                            label = { Text("$count Questions") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            ),
                                            modifier = Modifier.testTag("quiz_count_$count")
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    onGenerateQuiz()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("quiz_generate_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Build Quiz")
                            }
                        }
                    }
                }

                if (state is QuizUiState.Error) {
                    item {
                        AiErrorBanner(
                            message = state.message,
                            onRetry = onGenerateQuiz
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Quick Quiz Topics",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QUIZ_SAMPLES.forEach { sample ->
                                AssistChip(
                                    onClick = {
                                        onTopicChange(sample)
                                        onGenerateQuiz()
                                    },
                                    label = { Text(sample) }
                                )
                            }
                        }
                    }
                }
            }

            QuizUiState.Loading -> {
                item {
                    AiLoadingCard(
                        message = "Crafting a ${uiState.quizQuestionCount}-question quiz on ${uiState.quizTopic}…",
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            is QuizUiState.Ready -> {
                val quiz = state.quiz
                if (uiState.isQuizFinished) {
                    item {
                        QuizSummaryCard(
                            quizTitle = quiz.title,
                            score = uiState.quizScore,
                            total = quiz.questions.size,
                            onRetake = onRetakeQuiz,
                            onNewQuiz = onNewQuiz
                        )
                    }
                } else {
                    val question = quiz.questions[uiState.currentQuestionIndex]
                    item {
                        ActiveQuizCard(
                            quizTitle = quiz.title,
                            questionIndex = uiState.currentQuestionIndex,
                            totalQuestions = quiz.questions.size,
                            currentScore = uiState.quizScore,
                            question = question,
                            selectedOptionIndex = uiState.selectedOptionIndex,
                            onSelectOption = onSelectOption,
                            onNextQuestion = onNextQuestion,
                            onExitQuiz = onNewQuiz
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ActiveQuizCard(
    quizTitle: String,
    questionIndex: Int,
    totalQuestions: Int,
    currentScore: Int,
    question: QuizQuestion,
    selectedOptionIndex: Int?,
    onSelectOption: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onExitQuiz: () -> Unit
) {
    val optionLetters = listOf("A", "B", "C", "D")
    val hasAnswered = selectedOptionIndex != null

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = quizTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "Score: $currentScore",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Question ${questionIndex + 1} of $totalQuestions",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${(((questionIndex + 1).toFloat() / totalQuestions) * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                LinearProgressIndicator(
                    progress = { (questionIndex + 1).toFloat() / totalQuestions.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Text(
                text = question.question,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                question.options.forEachIndexed { index, optionText ->
                    val isSelected = selectedOptionIndex == index
                    val isCorrect = index == question.correctIndex

                    val containerColor = when {
                        !hasAnswered -> MaterialTheme.colorScheme.surfaceContainerLow
                        isCorrect -> MaterialTheme.colorScheme.secondaryContainer
                        isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f)
                    }
                    val borderColor = when {
                        !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                        isCorrect -> SageTeal
                        isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }

                    Surface(
                        onClick = { if (!hasAnswered) onSelectOption(index) },
                        enabled = !hasAnswered,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_option_$index"),
                        shape = MaterialTheme.shapes.medium,
                        color = containerColor,
                        border = BorderStroke(if (isCorrect && hasAnswered || isSelected) 1.5.dp else 1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    hasAnswered && isCorrect -> SageTeal
                                    hasAnswered && isSelected -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = if (!hasAnswered) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = optionLetters.getOrElse(index) { "${index + 1}" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (hasAnswered && (isCorrect || isSelected)) {
                                            Color.White
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }

                            Text(
                                text = optionText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )

                            if (hasAnswered && isCorrect) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Correct answer",
                                    tint = SageTeal
                                )
                            } else if (hasAnswered && isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Incorrect answer",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = hasAnswered) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val gotItRight = selectedOptionIndex == question.correctIndex
                        Text(
                            text = if (gotItRight) "Nice work! That's right." else "Not quite — here's why:",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (gotItRight) SageTeal else MaterialTheme.colorScheme.tertiary
                        )
                        if (question.explanation.isNotBlank()) {
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExitQuiz,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("quiz_change_topic_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("New Topic")
                }

                Button(
                    onClick = onNextQuestion,
                    enabled = hasAnswered,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_next_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(if (questionIndex + 1 >= totalQuestions) "See Results" else "Next Question")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizSummaryCard(
    quizTitle: String,
    score: Int,
    total: Int,
    onRetake: () -> Unit,
    onNewQuiz: () -> Unit
) {
    val pct = if (total > 0) (score * 100) / total else 0
    val encouragement = when {
        pct >= 80 -> "Outstanding mastery! You really know your stuff."
        pct >= 60 -> "Solid job! Review the tricky ones and try once more."
        else -> "Great warm-up! Try generating study notes on this topic next."
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = AmberGold.copy(alpha = 0.18f),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Quiz complete trophy",
                        tint = AmberGold,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Text(
                text = "Quiz Complete!",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = quizTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "$score / $total  ($pct%)",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                )
            }

            Text(
                text = encouragement,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRetake,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_retake_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retake")
                }
                Button(
                    onClick = onNewQuiz,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quiz_new_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("New Quiz")
                }
            }
        }
    }
}
