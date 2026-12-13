package com.radiationsafety.quiz.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.ui.components.AnswerSheetBottomSheet
import com.radiationsafety.quiz.ui.components.QuestionCard
import com.radiationsafety.quiz.ui.theme.WrongRed
import com.radiationsafety.quiz.ui.theme.WrongRedBg
import com.radiationsafety.quiz.viewmodel.AppUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    uiState: AppUiState,
    onSetIndex: (Int) -> Unit,
    onSelectOption: (Question, String) -> Unit,
    onToggleFlag: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSubmitExam: () -> Unit,
    onAbandonExam: () -> Unit,
    onExamAutoFinished: () -> Unit,
) {
    val exam = uiState.exam
    val questions = exam.questions
    var showAnswerSheet by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var hasNavigatedToResult by remember { mutableStateOf(false) }

    // Navigate to result cleanly once (both manual submit and timeout set exam.isFinished = true)
    LaunchedEffect(exam.isFinished) {
        if (exam.isFinished && !hasNavigatedToResult) {
            hasNavigatedToResult = true
            onExamAutoFinished()
        }
    }

    BackHandler(enabled = exam.isActive) {
        showExitDialog = true
    }

    if (questions.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = exam.currentIndex.coerceIn(0, questions.lastIndex),
        pageCount = { questions.size },
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != exam.currentIndex) {
            onSetIndex(pagerState.currentPage)
        }
    }

    val answeredCount = questions.count { !exam.answers[it.id].isNullOrEmpty() }
    val unansweredCount = questions.size - answeredCount
    val isUrgent = !exam.config.untimed && exam.remainingSeconds < 300

    if (showAnswerSheet) {
        AnswerSheetBottomSheet(
            questions = questions,
            currentIndex = pagerState.currentPage,
            answers = exam.answers,
            flaggedIds = exam.flaggedIds,
            isExamLiveMode = true,
            onJumpTo = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } },
            onDismiss = { showAnswerSheet = false },
        )
    }

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            title = { Text("确认交卷？") },
            text = {
                Text(
                    buildString {
                        append("已作答 $answeredCount / ${questions.size} 题。")
                        if (unansweredCount > 0) {
                            append("\n还有 $unansweredCount 道题未作答，未答题将记 0 分。")
                        }
                        if (exam.flaggedIds.isNotEmpty()) {
                            append("\n你标记了 ${exam.flaggedIds.size} 道疑难题目。")
                        }
                        append("\n交卷后立即公布总分及分模块解析。")
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        onSubmitExam()
                    },
                ) {
                    Text("立即交卷")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) { Text("继续检查") }
            },
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("退出模拟考试？") },
            text = { Text("当前考试正在计时中，退出将放弃本次作答且不计入成绩记录。你也可以选择直接交卷判分。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onAbandonExam()
                    },
                ) {
                    Text("放弃退出", color = WrongRed)
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showExitDialog = false }) { Text("继续考试") }
                    TextButton(
                        onClick = {
                            showExitDialog = false
                            onSubmitExam()
                        },
                    ) { Text("直接交卷") }
                }
            },
        )
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isUrgent) WrongRedBg else MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "剩余时间",
                                    tint = if (isUrgent) WrongRed else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (exam.config.untimed) {
                                        "正计时 ${formatSeconds(exam.elapsedSeconds)}"
                                    } else {
                                        formatSeconds(exam.remainingSeconds)
                                    },
                                    color = if (isUrgent) WrongRed else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { showExitDialog = true }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "退出考试")
                        }
                    },
                    actions = {
                        Button(
                            onClick = { showSubmitDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier.padding(end = 10.dp),
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("交卷", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    },
                )
                LinearProgressIndicator(
                    progress = { answeredCount.toFloat() / questions.size.toFloat() },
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
                                    text = "${pagerState.currentPage + 1}/${questions.size}（已答 $answeredCount）",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                            }
                        }

                        if (pagerState.currentPage == questions.lastIndex) {
                            TextButton(onClick = { showSubmitDialog = true }) {
                                Text("交卷", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                },
                            ) {
                                Text("下一题")
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                            }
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
            val selected = exam.answers[q.id].orEmpty()

            QuestionCard(
                question = q,
                displayNumber = pageIdx + 1,
                selectedOptions = selected,
                showAnswer = false,
                isSubmitted = false,
                isFavorite = q.id in uiState.progress.favoriteIds,
                isFlagged = q.id in exam.flaggedIds,
                showFlagButton = true,
                optionOrder = exam.optionOrders[q.id],
                onSelectOption = { label -> onSelectOption(q, label) },
                onSubmitMulti = null,
                onToggleFavorite = { onToggleFavorite(q.id) },
                onToggleFlag = { onToggleFlag(q.id) },
            )
        }
    }
}

fun formatSeconds(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%02d:%02d".format(m, s)
    }
}
