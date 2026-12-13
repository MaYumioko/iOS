package com.radiationsafety.quiz.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.engine.QuizEngine
import com.radiationsafety.quiz.model.AnswerStatus
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.ui.theme.CorrectGreen
import com.radiationsafety.quiz.ui.theme.CorrectGreenBg
import com.radiationsafety.quiz.ui.theme.PartialAmber
import com.radiationsafety.quiz.ui.theme.PartialAmberBg
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import com.radiationsafety.quiz.ui.theme.WrongRed
import com.radiationsafety.quiz.ui.theme.WrongRedBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnswerSheetBottomSheet(
    questions: List<Question>,
    currentIndex: Int,
    answers: Map<String, Set<String>>,
    flaggedIds: Set<String> = emptySet(),
    isExamLiveMode: Boolean,
    onJumpTo: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            val answeredCount = questions.count { !answers[it.id].isNullOrEmpty() }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "答题卡",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "已答 $answeredCount / ${questions.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isExamLiveMode) {
                    LegendDot(MaterialTheme.colorScheme.primary, "已答")
                    LegendDot(MaterialTheme.colorScheme.surfaceVariant, "未答")
                    LegendDot(PublicBadgeColor, "疑难标记")
                } else {
                    LegendDot(CorrectGreen, "正确")
                    LegendDot(PartialAmber, "漏选")
                    LegendDot(WrongRed, "错题")
                    LegendDot(MaterialTheme.colorScheme.surfaceVariant, "未答")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 360.dp),
            ) {
                itemsIndexed(questions) { idx, q ->
                    val sel = answers[q.id].orEmpty()
                    val isFlagged = q.id in flaggedIds
                    val isCurrent = idx == currentIndex

                    val (bg, fg) = if (isExamLiveMode) {
                        when {
                            sel.isNotEmpty() -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    } else {
                        if (sel.isEmpty()) {
                            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            when (QuizEngine.scoreQuestion(q, sel).status) {
                                AnswerStatus.CORRECT -> CorrectGreenBg to CorrectGreen
                                AnswerStatus.PARTIAL -> PartialAmberBg to PartialAmber
                                else -> WrongRedBg to WrongRed
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onJumpTo(idx)
                                onDismiss()
                            },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = when {
                                isCurrent -> BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface)
                                isFlagged -> BorderStroke(1.5.dp, PublicBadgeColor)
                                else -> null
                            },
                            modifier = Modifier.matchParentSize(),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    color = fg,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                        // Tiny amber dot for flagged questions or public-bank indicator
                        if (isFlagged) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(PublicBadgeColor),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
