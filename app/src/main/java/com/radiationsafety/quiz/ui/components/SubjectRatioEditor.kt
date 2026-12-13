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
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.model.SubjectRatios
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import kotlin.math.roundToInt

private data class RatioPreset(val label: String, val ratios: SubjectRatios)

private val RATIO_PRESETS = listOf(
    RatioPreset("官方默认 30/42/28", SubjectRatios.OFFICIAL),
    RatioPreset("均衡 34/33/33", SubjectRatios.BALANCED),
    RatioPreset("图片强化 50/30/20", SubjectRatios.IMAGE_FOCUS),
    RatioPreset("法规强化 20/30/50", SubjectRatios.LAW_FOCUS),
    RatioPreset("纯专业 0/60/40", SubjectRatios.SPEC_ONLY),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectRatioEditorContent(
    ratios: SubjectRatios,
    onChange: (SubjectRatios) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxSpec = (100 - ratios.publicPercent).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        // Quick preset chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            RATIO_PRESETS.forEach { preset ->
                FilterChip(
                    selected = ratios == preset.ratios,
                    onClick = { onChange(preset.ratios) },
                    label = { Text(preset.label, fontSize = 11.5.sp) },
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live 3-color proportional bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (ratios.publicPercent > 0) {
                Box(
                    modifier = Modifier
                        .weight(ratios.publicPercent.toFloat())
                        .height(10.dp)
                        .background(PublicBadgeColor),
                )
            }
            if (ratios.specBasicPercent > 0) {
                Box(
                    modifier = Modifier
                        .weight(ratios.specBasicPercent.toFloat())
                        .height(10.dp)
                        .background(BasicBadgeColor),
                )
            }
            if (ratios.specLawPercent > 0) {
                Box(
                    modifier = Modifier
                        .weight(ratios.specLawPercent.toFloat())
                        .height(10.dp)
                        .background(LawBadgeColor),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Slider 1: Public Image Bank (0..100%)
        RatioSliderRow(
            label = "公共图片题库",
            percent = ratios.publicPercent,
            maxPercent = 100,
            color = PublicBadgeColor,
            onValueChange = { onChange(ratios.withPublicPercent(it)) },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Slider 2: Specialized Basic (0..(100 - public))
        RatioSliderRow(
            label = "专业 · 辐射防护基础",
            percent = ratios.specBasicPercent,
            maxPercent = maxSpec,
            color = BasicBadgeColor,
            enabled = maxSpec > 0,
            onValueChange = { onChange(ratios.withSpecBasicPercent(it)) },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Slider 3: Specialized Law (0..(100 - public), automatically complements basic)
        RatioSliderRow(
            label = "专业 · 辐射安全法规",
            percent = ratios.specLawPercent,
            maxPercent = maxSpec,
            color = LawBadgeColor,
            enabled = maxSpec > 0,
            onValueChange = { onChange(ratios.withSpecLawPercent(it)) },
        )

        Text(
            text = "提示：拖动任意滑块或点按 ± 微调，三科占比自动保持合计 100%（可设为 0% 排除某科）。",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun RatioSliderRow(
    label: String,
    percent: Int,
    maxPercent: Int,
    color: Color,
    enabled: Boolean = true,
    onValueChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { if (percent > 0) onValueChange((percent - 5).coerceAtLeast(0)) },
                enabled = enabled && percent > 0,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "减少", modifier = Modifier.size(16.dp))
            }
            Text(
                text = "${percent}%",
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.width(42.dp),
            )
            IconButton(
                onClick = { if (percent < maxPercent) onValueChange((percent + 5).coerceAtMost(maxPercent)) },
                enabled = enabled && percent < maxPercent,
                modifier = Modifier.size(28.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "增加", modifier = Modifier.size(16.dp))
            }
        }
        if (maxPercent > 0) {
            Slider(
                value = percent.toFloat(),
                onValueChange = { onValueChange(it.roundToInt()) },
                valueRange = 0f..maxPercent.toFloat(),
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = color,
                    activeTrackColor = color,
                    inactiveTrackColor = color.copy(alpha = 0.2f),
                ),
                modifier = Modifier.height(30.dp),
            )
        }
    }
}

@Composable
fun SubjectRatioDialog(
    initialRatios: SubjectRatios,
    onDismiss: () -> Unit,
    onConfirm: (SubjectRatios) -> Unit,
) {
    var draft by remember(initialRatios) { mutableStateOf(initialRatios) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "调整各科出题占比",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (!draft.isOfficialDefault) {
                    TextButton(onClick = { draft = SubjectRatios.OFFICIAL }) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("恢复默认", fontSize = 12.sp)
                    }
                }
            }
        },
        text = {
            SubjectRatioEditorContent(
                ratios = draft,
                onChange = { draft = it },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(draft)
                    onDismiss()
                },
            ) {
                Text("保存并生效", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
