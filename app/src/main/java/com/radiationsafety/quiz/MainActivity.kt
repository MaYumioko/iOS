package com.radiationsafety.quiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.radiationsafety.quiz.model.ExamConfig
import com.radiationsafety.quiz.ui.screens.ExamHistoryScreen
import com.radiationsafety.quiz.ui.screens.ExamResultScreen
import com.radiationsafety.quiz.ui.screens.ExamScreen
import com.radiationsafety.quiz.ui.screens.ExamSetupScreen
import com.radiationsafety.quiz.ui.screens.FavoritesScreen
import com.radiationsafety.quiz.ui.screens.HomeScreen
import com.radiationsafety.quiz.ui.screens.PracticeScreen
import com.radiationsafety.quiz.ui.screens.SearchScreen
import com.radiationsafety.quiz.ui.screens.TopicsScreen
import com.radiationsafety.quiz.ui.screens.WrongBookScreen
import com.radiationsafety.quiz.ui.theme.RadiationSafetyTheme
import com.radiationsafety.quiz.viewmodel.QuizViewModel

object Routes {
    const val HOME = "home"
    const val PRACTICE = "practice"
    const val EXAM_SETUP = "exam_setup"
    const val EXAM_LIVE = "exam_live"
    const val EXAM_RESULT = "exam_result"
    const val WRONG_BOOK = "wrong_book"
    const val FAVORITES = "favorites"
    const val TOPICS = "topics"
    const val EXAM_HISTORY = "exam_history"
    const val SEARCH = "search"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RadiationSafetyApp()
        }
    }
}

@Composable
fun RadiationSafetyApp(viewModel: QuizViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()

    RadiationSafetyTheme(themeMode = uiState.progress.themeMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("正在加载 623 道辐射安全试题...")
                    }
                }
                return@Surface
            }

            if (uiState.loadError != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "题库加载异常：${uiState.loadError}",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                return@Surface
            }

            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        uiState = uiState,
                        onOpenExamSetup = { navController.navigate(Routes.EXAM_SETUP) },
                        onStartFullBankExam = {
                            viewModel.startMockExam(
                                ExamConfig.FULL_ALL.copy(shuffleOptions = uiState.progress.shuffleOptions)
                            )
                            navController.navigate(Routes.EXAM_LIVE)
                        },
                        onStartSmartPractice = {
                            viewModel.startWeightedSmartPractice(studyMode = false)
                            navController.navigate(Routes.PRACTICE)
                        },
                        onUpdateRatios = { viewModel.updateSubjectRatios(it) },
                        onUpdateSmartPracticeCount = { viewModel.updateSmartPracticeCount(it) },
                        onUpdateCategoryPracticeLimit = { viewModel.updateCategoryPracticeLimit(it) },
                        onToggleShuffleOptions = { viewModel.setShuffleOptions(it) },
                        onStartCategory = { category, typeFilter, shuffled, studyMode, limit ->
                            viewModel.startCategoryPractice(
                                category = category,
                                typeFilter = typeFilter,
                                shuffled = shuffled,
                                studyMode = studyMode,
                                questionLimit = limit,
                            )
                            navController.navigate(Routes.PRACTICE)
                        },
                        onOpenWrongBook = { navController.navigate(Routes.WRONG_BOOK) },
                        onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                        onOpenTopics = { navController.navigate(Routes.TOPICS) },
                        onOpenExamHistory = { navController.navigate(Routes.EXAM_HISTORY) },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onCycleTheme = { viewModel.cycleThemeMode() },
                        onResetProgress = { viewModel.resetAllProgress() },
                    )
                }

                composable(Routes.PRACTICE) {
                    PracticeScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onSetIndex = { viewModel.setPracticeIndex(it) },
                        onToggleStudyMode = { viewModel.togglePracticeStudyMode() },
                        onToggleShuffleOptions = { viewModel.toggleShuffleOptions() },
                        onSelectOption = { q, label -> viewModel.selectPracticeOption(q, label) },
                        onSubmitMulti = { q -> viewModel.submitMultiPracticeAnswer(q) },
                        onRedoQuestion = { id -> viewModel.redoPracticeQuestion(id) },
                        onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                        onOpenTopic = { topic ->
                            viewModel.startTopicPractice(topic = topic, studyMode = false)
                        },
                        onResizeDeck = { newCount ->
                            viewModel.resizeCurrentPracticeDeck(newCount)
                        },
                    )
                }

                composable(Routes.TOPICS) {
                    TopicsScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onStartTopicPractice = { topic, studyMode ->
                            viewModel.startTopicPractice(
                                topic = topic,
                                studyMode = studyMode,
                                resumeFromSaved = !studyMode,
                            )
                            navController.navigate(Routes.PRACTICE)
                        },
                    )
                }

                composable(Routes.EXAM_SETUP) {
                    ExamSetupScreen(
                        savedRatios = uiState.progress.subjectRatios,
                        shuffleOptions = uiState.progress.shuffleOptions,
                        onUpdateRatios = { viewModel.updateSubjectRatios(it) },
                        onToggleShuffleOptions = { viewModel.setShuffleOptions(it) },
                        onBack = { navController.popBackStack() },
                        onStartExam = { config ->
                            viewModel.startMockExam(config)
                            navController.navigate(Routes.EXAM_LIVE) {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        },
                    )
                }

                composable(Routes.EXAM_LIVE) {
                    ExamScreen(
                        uiState = uiState,
                        onSetIndex = { viewModel.setExamIndex(it) },
                        onSelectOption = { q, label -> viewModel.selectExamOption(q, label) },
                        onToggleFlag = { id -> viewModel.toggleExamFlag(id) },
                        onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                        onSubmitExam = {
                            viewModel.submitMockExam()
                        },
                        onAbandonExam = {
                            viewModel.abandonMockExam()
                            navController.popBackStack(Routes.HOME, inclusive = false)
                        },
                        onExamAutoFinished = {
                            navController.navigate(Routes.EXAM_RESULT) {
                                launchSingleTop = true
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        },
                    )
                }

                composable(Routes.EXAM_RESULT) {
                    ExamResultScreen(
                        record = uiState.latestExamRecord,
                        onBackHome = { navController.popBackStack(Routes.HOME, inclusive = false) },
                        onReviewAll = { rec ->
                            viewModel.openExamReview(rec, onlyIncorrect = false)
                            navController.navigate(Routes.PRACTICE)
                        },
                        onReviewWrongOnly = { rec ->
                            viewModel.openExamReview(rec, onlyIncorrect = true)
                            navController.navigate(Routes.PRACTICE)
                        },
                        onRetakeExam = {
                            navController.navigate(Routes.EXAM_SETUP) {
                                popUpTo(Routes.HOME) { inclusive = false }
                            }
                        },
                    )
                }

                composable(Routes.WRONG_BOOK) {
                    WrongBookScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onStartPractice = { cat, studyMode ->
                            viewModel.startWrongBookPractice(categoryFilter = cat, studyMode = studyMode)
                            navController.navigate(Routes.PRACTICE)
                        },
                        onInspectQuestion = { q, list ->
                            viewModel.openSingleQuestionPreview(q, list, title = "错题详情")
                            navController.navigate(Routes.PRACTICE)
                        },
                        onOpenTopic = { topic ->
                            viewModel.startTopicPractice(topic = topic, studyMode = false)
                            navController.navigate(Routes.PRACTICE)
                        },
                        onRemoveQuestion = { id -> viewModel.removeFromWrongBook(id) },
                        onClearAll = { viewModel.clearWrongBook() },
                        onToggleAutoRemove = { viewModel.setRemoveWrongWhenMastered(it) },
                    )
                }

                composable(Routes.FAVORITES) {
                    FavoritesScreen(
                        uiState = uiState,
                        onBack = { navController.popBackStack() },
                        onStartPractice = { cat ->
                            viewModel.startFavoritesPractice(categoryFilter = cat)
                            navController.navigate(Routes.PRACTICE)
                        },
                        onInspectQuestion = { q, list ->
                            viewModel.openSingleQuestionPreview(q, list, title = "收藏详情")
                            navController.navigate(Routes.PRACTICE)
                        },
                        onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                    )
                }

                composable(Routes.EXAM_HISTORY) {
                    ExamHistoryScreen(
                        records = uiState.progress.examHistory,
                        onBack = { navController.popBackStack() },
                        onOpenRecord = { rec ->
                            viewModel.selectExamRecord(rec)
                            navController.navigate(Routes.EXAM_RESULT)
                        },
                        onDeleteRecord = { id -> viewModel.deleteExamRecord(id) },
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        topicCounts = uiState.topicCounts,
                        onBack = { navController.popBackStack() },
                        onSearch = { query, cat -> viewModel.searchQuestions(query, cat) },
                        onInspectQuestion = { q, list ->
                            viewModel.openSingleQuestionPreview(q, list, title = "搜题结果")
                            navController.navigate(Routes.PRACTICE)
                        },
                        onOpenTopic = { topic ->
                            viewModel.startTopicPractice(topic = topic, studyMode = false)
                            navController.navigate(Routes.PRACTICE)
                        },
                    )
                }
            }
        }
    }
}
