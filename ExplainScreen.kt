package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ExplanationLevel
import com.example.model.StudyTab
import com.example.model.TextAiState
import com.example.ui.components.AiErrorBanner
import com.example.ui.components.AiLoadingCard
import com.example.ui.components.FormattedStudyText
import com.example.ui.components.SectionHeaderBanner
import com.example.ui.components.StreamingBadge
import com.example.ui.theme.DeepIndigo
import com.example.viewmodel.StudyBuddyUiState
import kotlinx.coroutines.launch

private val EXPLAIN_SAMPLES = listOf(
    "How Machine Learning Works",
    "Cellular Respiration",
    "Supply and Demand",
    "Recursion in Python"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExplainScreen(
    uiState: StudyBuddyUiState,
    snackbarHostState: SnackbarHostState,
    onTopicChange: (String) -> Unit,
    onFocusChange: (String) -> Unit,
    onLevelChange: (ExplanationLevel) -> Unit,
    onGenerate: () -> Unit,
    onLaunchInTab: (String, StudyTab) -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackHome)

    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeaderBanner(
                title = stringResource(R.string.explain_title),
                subtitle = stringResource(R.string.explain_subtitle),
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                accentColor = DeepIndigo,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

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
                        value = uiState.explainTopic,
                        onValueChange = onTopicChange,
                        label = { Text("Topic to explain") },
                        placeholder = { Text("e.g. Black holes, Object-Oriented Programming") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explain_topic_input"),
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    OutlinedTextField(
                        value = uiState.explainFocus,
                        onValueChange = onFocusChange,
                        label = { Text("Specific angle or question (optional)") },
                        placeholder = { Text("e.g. Give a coding example, focus on key formulas") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("explain_focus_input"),
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onGenerate()
                            }
                        )
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Explanation Depth",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ExplanationLevel.entries.forEach { level ->
                                val selected = uiState.explainLevel == level
                                FilterChip(
                                    selected = selected,
                                    onClick = { onLevelChange(level) },
                                    label = { Text(level.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("explain_level_${level.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onGenerate()
                        },
                        enabled = uiState.explainState !is TextAiState.Loading &&
                            uiState.explainState !is TextAiState.Streaming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("explain_submit_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Explain Topic")
                    }
                }
            }
        }

        if (uiState.explainState is TextAiState.Idle) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Popular Topics",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EXPLAIN_SAMPLES.forEach { sample ->
                            AssistChip(
                                onClick = {
                                    onTopicChange(sample)
                                    onGenerate()
                                },
                                label = { Text(sample) }
                            )
                        }
                    }
                }
            }
        }

        when (val state = uiState.explainState) {
            TextAiState.Idle -> Unit
            TextAiState.Loading -> {
                item {
                    AiLoadingCard(
                        message = "Breaking down ${uiState.explainTopic}…",
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
            is TextAiState.Streaming, is TextAiState.Success -> {
                val contentText = if (state is TextAiState.Streaming) state.text else (state as TextAiState.Success).text
                val isStreaming = state is TextAiState.Streaming

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.explainTopic.trim().ifEmpty { "Explanation" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isStreaming) {
                                    StreamingBadge()
                                } else {
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(contentText))
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Explanation copied to clipboard")
                                            }
                                        },
                                        modifier = Modifier.testTag("explain_copy_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy explanation"
                                        )
                                    }
                                }
                            }

                            FormattedStudyText(
                                rawText = contentText,
                                accentColor = MaterialTheme.colorScheme.primary
                            )

                            if (!isStreaming) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onLaunchInTab(uiState.explainTopic, StudyTab.NOTES) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("explain_to_notes_button"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Make Notes")
                                    }
                                    OutlinedButton(
                                        onClick = { onLaunchInTab(uiState.explainTopic, StudyTab.QUIZ) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("explain_to_quiz_button"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Quiz,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Take Quiz")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is TextAiState.Error -> {
                item {
                    AiErrorBanner(
                        message = state.message,
                        onRetry = onGenerate
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
