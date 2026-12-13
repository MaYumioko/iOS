package com.radiationsafety.quiz.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.ui.components.AnswerSheetBottomSheet
import com.radiationsafety.quiz.ui.components.PracticeCountDialog
import com.radiationsafety.quiz.ui.components.QuestionCard
import com.radiationsafety.quiz.viewmodel.AppUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onSetIndex: (Int) -> Unit,
    onToggleStudyMode: () -> Unit,
    onToggleShuffleOptions: () -> Unit,
    onSelectOption: (Question, String) -> Unit,
    onSubmitMulti: (Question) -> Unit,
    onRedoQuestion: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
    onResizeDeck: (Int) -> Unit,
) {
    val session = uiState.practice
    val questions = session.questions

    if (questions.isEmpty()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(session.title.ifBlank { "刷题练习" }) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                        }
                    },
                )
            },
        ) { pad ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                contentAlignment = Alignment.Center,
            ) {
                Text("当前题单暂无题目", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }

    key(session.deckKey, session.sessionRevision) {
        var showAnswerSheet by remember { mutableStateOf(false) }
        var showCountDialog by remember { mutableStateOf(false) }
        val poolSize = session.sourcePool.size.coerceAtLeast(questions.size)
        val canAdjustCount = !session.isExamReview && !session.deckKey.startsWith("preview_") && poolSize > 1
        val categoryCaps = remember(uiState.allQuestions) {
            intArrayOf(
                uiState.allQuestions.count { it.category == QuestionCategory.PUBLIC_IMAGE.key },
                uiState.allQuestions.count { it.category == QuestionCategory.SPEC_BASIC.key },
                uiState.allQuestions.count { it.category == QuestionCategory.SPEC_LAW.key },
            )
        }
        val pagerState = rememberPagerState(
            initialPage = session.currentIndex.coerceIn(0, questions.lastIndex),
            pageCount = { questions.size },
        )
        val scope = rememberCoroutineScope()

        LaunchedEffect(pagerState.currentPage) {
            if (pagerState.currentPage != session.currentIndex) {
                onSetIndex(pagerState.currentPage)
            }
        }

        if (showCountDialog && canAdjustCount) {
            PracticeCountDialog(
                title = "调节本次刷题数",
                subtitle = if (session.isSmartWeighted) {
                    "调整后按当前三科占比重新抽题，并保存为智能刷题默认题量"
                } else {
                    "当前题池共 $poolSize 题，可自由增减本次刷题题量（保留已作答记录）"
                },
                initialCount = questions.size,
                maxCount = poolSize,
                defaultResetCount = if (session.isSmartWeighted) 50 else poolSize,
                allowUnlimited = false,
                subjectRatios = if (session.isSmartWeighted) uiState.progress.subjectRatios else null,
                categoryCaps = if (session.isSmartWeighted) categoryCaps else null,
                confirmLabel = if (session.isSmartWeighted) "重新抽题" else "应用题量",
                onDismiss = { showCountDialog = false },
                onConfirm = onResizeDeck,
            )
        }

        if (showAnswerSheet) {
            AnswerSheetBottomSheet(
                questions = questions,
                currentIndex = pagerState.currentPage,
                answers = session.submittedAnswers,
                isExamLiveMode = false,
                onJumpTo = { idx ->
                    scope.launch { pagerState.animateScrollToPage(idx) }
                },
                onDismiss = { showAnswerSheet = false },
            )
        }

        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                )
                                if (session.subtitle.isNotBlank()) {
                                    Text(
                                        text = session.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                            }
                        },
                        actions = {
                            if (canAdjustCount) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    onClick = { showCountDialog = true },
                                    modifier = Modifier.padding(end = 6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "调节题目数",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "${questions.size}题",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            if (!session.isExamReview) {
                                FilterChip(
                                    selected = session.studyMode,
                                    onClick = onToggleStudyMode,
                                    label = { Text("背题", fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (session.studyMode) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                            }
                        },
                    )
                    LinearProgressIndicator(
                        progress = { (pagerState.currentPage + 1).toFloat() / questions.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Column {
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TextButton(
                                onClick = {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                },
                                enabled = pagerState.currentPage > 0,
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                                Text("上一题")
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                onClick = { showAnswerSheet = true },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.GridView,
                                        contentDescription = "答题卡",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${pagerState.currentPage + 1} / ${questions.size}",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    if (pagerState.currentPage < questions.lastIndex) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                },
                                enabled = pagerState.currentPage < questions.lastIndex,
                            ) {
                                Text("下一题")
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) { pageIdx ->
                val q = questions[pageIdx]
                val isSubmitted = q.id in session.submittedAnswers
                val selected = if (isSubmitted) {
                    session.submittedAnswers[q.id].orEmpty()
                } else {
                    session.pendingSelections[q.id].orEmpty()
                }
                val showAnswer = session.studyMode || session.isExamReview || isSubmitted
                val alreadyInThisTopic = q.topic.isNotBlank() && session.deckKey.startsWith("topic_${q.topic}_")
                val canToggleShuffle = !session.isExamReview && !session.deckKey.startsWith("preview_")

                QuestionCard(
                    question = q,
                    displayNumber = pageIdx + 1,
                    selectedOptions = selected,
                    showAnswer = showAnswer,
                    isSubmitted = isSubmitted,
                    isFavorite = q.id in uiState.progress.favoriteIds,
                    wrongCount = uiState.progress.wrongCountMap[q.id] ?: 0,
                    optionOrder = session.optionOrders[q.id],
                    shuffleOptionsEnabled = uiState.progress.shuffleOptions,
                    onSelectOption = { label -> onSelectOption(q, label) },
                    onSubmitMulti = if (!session.studyMode && !session.isExamReview && !isSubmitted) {
                        { onSubmitMulti(q) }
                    } else {
                        null
                    },
                    onRedo = if (!session.isExamReview && isSubmitted) {
                        { onRedoQuestion(q.id) }
                    } else {
                        null
                    },
                    onToggleFavorite = { onToggleFavorite(q.id) },
                    onToggleShuffleOptions = if (canToggleShuffle) onToggleShuffleOptions else null,
                    onOpenTopic = if (!alreadyInThisTopic && q.topic.isNotBlank()) {
                        { topic -> onOpenTopic(topic) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
