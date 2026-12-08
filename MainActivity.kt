package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.StudyTab
import com.example.ui.screens.ExplainScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.QaScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.theme.StudyBuddyTheme
import com.example.viewmodel.StudyBuddyViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: StudyBuddyViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = uiState.isDarkThemeOverride ?: systemDark

            StudyBuddyTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    StudyBuddyApp(
                        viewModel = viewModel,
                        isDarkTheme = darkTheme
                    )
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: StudyTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(StudyTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(StudyTab.EXPLAIN, R.string.nav_explain, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_explain"),
    NavDestination(StudyTab.NOTES, R.string.nav_notes, Icons.Filled.EditNote, Icons.Outlined.EditNote, "nav_notes"),
    NavDestination(StudyTab.QUIZ, R.string.nav_quiz, Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_quiz"),
    NavDestination(StudyTab.QA, R.string.nav_qa, Icons.Filled.Forum, Icons.Outlined.Forum, "nav_qa")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyBuddyApp(
    viewModel: StudyBuddyViewModel,
    isDarkTheme: Boolean
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleDarkTheme(isDarkTheme) },
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDarkTheme) "Switch to light theme" else "Switch to dark theme"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()

                    Crossfade(
                        targetState = uiState.currentTab,
                        label = "StudyTabCrossfade"
                    ) { activeTab ->
                        when (activeTab) {
                            StudyTab.HOME -> HomeScreen(
                                uiState = uiState,
                                onQuickTopicChange = viewModel::updateQuickSearchTopic,
                                onSelectTab = viewModel::selectTab,
                                onLaunchTopicInTab = viewModel::launchTopicInTab,
                                modifier = contentModifier
                            )
                            StudyTab.EXPLAIN -> ExplainScreen(
                                uiState = uiState,
                                snackbarHostState = snackbarHostState,
                                onTopicChange = viewModel::updateExplainTopic,
                                onFocusChange = viewModel::updateExplainFocus,
                                onLevelChange = viewModel::selectExplainLevel,
                                onGenerate = viewModel::generateExplanation,
                                onLaunchInTab = viewModel::launchTopicInTab,
                                onBackHome = { viewModel.selectTab(StudyTab.HOME) },
                                modifier = contentModifier
                            )
                            StudyTab.NOTES -> NotesScreen(
                                uiState = uiState,
                                snackbarHostState = snackbarHostState,
                                onInputChange = viewModel::updateNotesInput,
                                onStyleChange = viewModel::selectNotesStyle,
                                onGenerate = viewModel::generateNotes,
                                onBackHome = { viewModel.selectTab(StudyTab.HOME) },
                                modifier = contentModifier
                            )
                            StudyTab.QUIZ -> QuizScreen(
                                uiState = uiState,
                                onTopicChange = viewModel::updateQuizTopic,
                                onDifficultyChange = viewModel::selectQuizDifficulty,
                                onCountChange = viewModel::selectQuizQuestionCount,
                                onGenerateQuiz = viewModel::generateQuiz,
                                onSelectOption = viewModel::selectQuizOption,
                                onNextQuestion = viewModel::advanceQuizQuestion,
                                onRetakeQuiz = viewModel::retakeCurrentQuiz,
                                onNewQuiz = viewModel::resetQuizToSetup,
                                onBackHome = { viewModel.selectTab(StudyTab.HOME) },
                                modifier = contentModifier
                            )
                            StudyTab.QA -> QaScreen(
                                uiState = uiState,
                                onSubjectChange = viewModel::selectQaSubject,
                                onInputChange = viewModel::updateQaInput,
                                onSendQuestion = viewModel::sendQaQuestion,
                                onClearChat = viewModel::clearQaChat,
                                onBackHome = { viewModel.selectTab(StudyTab.HOME) },
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }
}
