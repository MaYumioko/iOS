package com.radiationsafety.quiz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.model.ExamRecord
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.CorrectGreen
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import com.radiationsafety.quiz.ui.theme.WrongRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultScreen(
    record: ExamRecord?,
    onBackHome: () -> Unit,
    onReviewAll: (ExamRecord) -> Unit,
    onReviewWrongOnly: (ExamRecord) -> Unit,
    onRetakeExam: () -> Unit,
) {
    if (record == null) {
        LaunchedEffect(Unit) { onBackHome() }
        return
    }

    val passGradient = if (record.passed) {
        listOf(Color(0xFF0F5132), CorrectGreen, Color(0xFF16A34A))
    } else {
        listOf(Color(0xFF7F1D1D), WrongRed, Color(0xFFEA580C))
    }

    val wrongOrPartialCount = record.categoryBreakdown.sumOf { it.wrongCount + it.partialCount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("模拟考成绩单") },
                navigationIcon = {
                    IconButton(onClick = onBackHome) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回首页")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero score banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(passGradient))
                        .padding(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.2f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (record.passed) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (record.passed) "考核合格（≥ ${record.passScore} 分）" else "暂未及格（及格线 ${record.passScore} 分）",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${record.earnedScore}",
                                color = Color.White,
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = " / ${record.maxScore} 分",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 9.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "${record.title} · 用时 ${formatSeconds(record.durationSeconds)}",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp,
                        )
                    }
                }
            }

            // Question type breakdown
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryMetricCard(
                        title = "单选题（2分/题）",
                        mainValue = "${record.singleCorrect} / ${record.singleTotal}",
                        subValue = "得 ${record.singleCorrect * 2} / ${record.singleTotal * 2} 分",
                        modifier = Modifier.weight(1f),
                    )
                    SummaryMetricCard(
                        title = "多选题（4分/题）",
                        mainValue = "全对 ${record.multiFullCorrect} · 漏选 ${record.multiPartial}",
                        subValue = "共 ${record.multiTotal} 题（满分 ${record.multiTotal * 4} 分）",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Per-bank breakdown card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("分模块得分分析", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))

                        record.categoryBreakdown.forEachIndexed { idx, catSummary ->
                            val category = QuestionCategory.fromKey(catSummary.categoryKey)
                            val accent = when (category) {
                                QuestionCategory.PUBLIC_IMAGE -> PublicBadgeColor
                                QuestionCategory.SPEC_BASIC -> BasicBadgeColor
                                QuestionCategory.SPEC_LAW -> LawBadgeColor
                            }
                            val scoreRatio = if (catSummary.maxPoints > 0) {
                                catSummary.earnedPoints.toFloat() / catSummary.maxPoints.toFloat()
                            } else 0f

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = category.shortName,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${catSummary.earnedPoints} / ${catSummary.maxPoints} 分",
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        fontSize = 14.sp,
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { scoreRatio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.14f),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "共 ${catSummary.totalQuestions} 题：全对 ${catSummary.fullCorrectCount} · 少选 ${catSummary.partialCount} · 错/漏 ${catSummary.wrongCount}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (idx != record.categoryBreakdown.lastIndex) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }

            // Action Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (wrongOrPartialCount > 0) {
                        Button(
                            onClick = { onReviewWrongOnly(record) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WrongRed,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("查看错题与漏选题解析（$wrongOrPartialCount 题）", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Button(
                        onClick = { onReviewAll(record) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("查看全部 ${record.totalQuestions} 题详细解析", fontWeight = FontWeight.SemiBold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRetakeExam,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("再来一套")
                        }
                        OutlinedButton(
                            onClick = onBackHome,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("返回首页")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    title: String,
    mainValue: String,
    subValue: String,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = mainValue, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subValue, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}
