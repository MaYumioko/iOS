package com.radiationsafety.quiz.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.engine.QuizEngine
import com.radiationsafety.quiz.model.SubjectRatios
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import kotlin.math.roundToInt

private val CANDIDATE_PRESETS = listOf(10, 20, 30, 50, 80, 100, 150, 200)

/**
 * 可复用的刷题题目数调节弹窗：
 * - 支持快捷预设 + 滑块 + ± 微调；
 * - 当 [allowUnlimited] 为 true 时，返回 0 表示「全部（不限题量）」；
 * - 当提供 [subjectRatios] 与 [categoryCaps] 时，实时预览三科精确抽题数。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeCountDialog(
    title: String = "调节刷题题目数",
    subtitle: String? = null,
    initialCount: Int,
    maxCount: Int,
    defaultResetCount: Int? = 50,
    allowUnlimited: Boolean = false,
    subjectRatios: SubjectRatios? = null,
    categoryCaps: IntArray? = null,
    confirmLabel: String = "确认生效",
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val safeMax = maxCount.coerceAtLeast(1)
    val effectiveMin = if (safeMax >= 5) 5 else 1
    val step = if (safeMax >= 40) 5 else 1

    // Internal draft always uses 1..safeMax; safeMax corresponds to "全部" when allowUnlimited is true
    val initialDraft = if (allowUnlimited && (initialCount <= 0 || initialCount >= safeMax)) {
        safeMax
    } else {
        initialCount.coerceIn(effectiveMin, safeMax)
    }

    var draft by remember(initialCount, safeMax) { mutableIntStateOf(initialDraft) }
    val presets = remember(safeMax) {
        CANDIDATE_PRESETS.filter { it in effectiveMin until safeMax }
    }

    val isFull = draft >= safeMax
    val breakdown = remember(draft, subjectRatios, categoryCaps) {
        if (subjectRatios != null && categoryCaps != null) {
            QuizEngine.computeWeightedPracticeCounts(draft, subjectRatios, categoryCaps)
        } else {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (defaultResetCount != null) {
                    val resetTarget = if (allowUnlimited && defaultResetCount <= 0) {
                        safeMax
                    } else {
                        defaultResetCount.coerceIn(effectiveMin, safeMax)
                    }
                    if (draft != resetTarget) {
                        TextButton(onClick = { draft = resetTarget }) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (allowUnlimited && defaultResetCount <= 0) "恢复全部" else "默认 ${resetTarget}题",
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Quick presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = draft == preset,
                            onClick = { draft = preset },
                            label = { Text("${preset}题", fontSize = 12.sp) },
                        )
                    }
                    FilterChip(
                        selected = isFull,
                        onClick = { draft = safeMax },
                        label = {
                            Text(
                                text = if (allowUnlimited) "全部不限 (${safeMax}题)" else "全量 (${safeMax}题)",
                                fontSize = 12.sp,
                            )
                        },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Big readout + stepper buttons
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = { draft = (draft - step).coerceAtLeast(effectiveMin) },
                            enabled = draft > effectiveMin,
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "减少题目数")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (allowUnlimited && isFull) "全部不限" else "$draft 题",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "当前可选范围 $effectiveMin ~ $safeMax 题",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { draft = (draft + step).coerceAtMost(safeMax) },
                            enabled = draft < safeMax,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "增加题目数")
                        }
                    }
                }

                if (safeMax > effectiveMin) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Slider(
                        value = draft.toFloat(),
                        onValueChange = { raw ->
                            val rounded = if (step > 1 && raw < safeMax - 2f) {
                                ((raw / step).roundToInt() * step).coerceIn(effectiveMin, safeMax)
                            } else {
                                raw.roundToInt().coerceIn(effectiveMin, safeMax)
                            }
                            draft = rounded
                        },
                        valueRange = effectiveMin.toFloat()..safeMax.toFloat(),
                    )
                }

                // Live 3-subject allocation preview when ratios are provided
                if (breakdown != null && draft > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        if (breakdown[0] > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(breakdown[0].toFloat())
                                    .height(8.dp)
                                    .background(PublicBadgeColor),
                            )
                        }
                        if (breakdown[1] > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(breakdown[1].toFloat())
                                    .height(8.dp)
                                    .background(BasicBadgeColor),
                            )
                        }
                        if (breakdown[2] > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(breakdown[2].toFloat())
                                    .height(8.dp)
                                    .background(LawBadgeColor),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        CountLegend(PublicBadgeColor, "图片 ${breakdown[0]}题")
                        CountLegend(BasicBadgeColor, "基础 ${breakdown[1]}题")
                        CountLegend(LawBadgeColor, "法规 ${breakdown[2]}题")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val result = if (allowUnlimited && draft >= safeMax) 0 else draft
                    onConfirm(result)
                    onDismiss()
                },
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun CountLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
