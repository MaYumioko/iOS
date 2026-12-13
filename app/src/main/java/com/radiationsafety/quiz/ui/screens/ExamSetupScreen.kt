package com.radiationsafety.quiz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.radiationsafety.quiz.engine.QuizEngine
import com.radiationsafety.quiz.model.ExamConfig
import com.radiationsafety.quiz.model.SubjectRatios
import com.radiationsafety.quiz.ui.components.SubjectRatioEditorContent
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamSetupScreen(
    savedRatios: SubjectRatios,
    shuffleOptions: Boolean,
    onUpdateRatios: (SubjectRatios) -> Unit,
    onToggleShuffleOptions: (Boolean) -> Unit,
    onBack: () -> Unit,
    onStartExam: (ExamConfig) -> Unit,
) {
    // 0 = Standard (50), 1 = Full Bank (623), 2 = Quick (25), 3 = Intensive (100), 4 = Custom
    var selectedPreset by remember { mutableIntStateOf(0) }
    var customCount by remember { mutableFloatStateOf(50f) }
    var customMinutes by remember { mutableFloatStateOf(60f) }
    var prioritizeWeak by remember { mutableStateOf(false) }

    val activeConfig = when (selectedPreset) {
        0 -> ExamConfig.STANDARD.withRatios(savedRatios).copy(prioritizeWeakQuestions = prioritizeWeak, shuffleOptions = shuffleOptions)
        1 -> ExamConfig.FULL_ALL.copy(prioritizeWeakQuestions = prioritizeWeak, shuffleOptions = shuffleOptions)
        2 -> ExamConfig.QUICK_25.withRatios(savedRatios).copy(prioritizeWeakQuestions = prioritizeWeak, shuffleOptions = shuffleOptions)
        3 -> ExamConfig.FULL_100.withRatios(savedRatios).copy(prioritizeWeakQuestions = prioritizeWeak, shuffleOptions = shuffleOptions)
        else -> ExamConfig(
            title = "自定义模拟卷（${customCount.roundToInt()}题）",
            totalQuestions = customCount.roundToInt(),
            durationMinutes = customMinutes.roundToInt(),
            passPercent = 75,
            prioritizeWeakQuestions = prioritizeWeak,
            shuffleOptions = shuffleOptions,
        ).withRatios(savedRatios)
    }

    val quota = remember(activeConfig) { QuizEngine.computeExamQuota(activeConfig) }
    val passScore = ceil(quota.maxScore * (activeConfig.passPercent / 100.0)).toInt()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("模拟考试配置") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 4.dp) {
                Column {
                    HorizontalDivider()
                    Button(
                        onClick = { onStartExam(activeConfig) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .height(52.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeConfig.untimed) {
                                "开始全量模拟考（${quota.totalQuestions} 题 · ${quota.maxScore} 分 · 不限时）"
                            } else {
                                "开始模拟考试（${quota.totalQuestions} 题 · ${quota.maxScore} 分 · ${activeConfig.durationMinutes} 分钟）"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("选择试卷模式", style = MaterialTheme.typography.titleMedium)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PresetOptionCard(
                        title = "标准考核卷（推荐）",
                        subtitle = "50 题 / 120 分 / 60 分钟 · 40 单选 + 10 多选（90 分及格）",
                        tag = "官方标准",
                        selected = selectedPreset == 0,
                        onClick = { selectedPreset = 0 },
                    )
                    PresetOptionCard(
                        title = "全量通关模式（全部 623 题）",
                        subtitle = "覆盖两套题库全部 379 单选 + 244 多选 / 满分 1734 分 / 正计时不限时",
                        tag = "全量 623 题",
                        selected = selectedPreset == 1,
                        onClick = { selectedPreset = 1 },
                    )
                    PresetOptionCard(
                        title = "快速模拟卷",
                        subtitle = "25 题 / 60 分 / 30 分钟 · 20 单选 + 5 多选，适合碎片时间自测",
                        tag = "半程速测",
                        selected = selectedPreset == 2,
                        onClick = { selectedPreset = 2 },
                    )
                    PresetOptionCard(
                        title = "考前强化冲刺卷",
                        subtitle = "100 题 / 240 分 / 90 分钟 · 80 单选 + 20 多选，双倍题量高强度",
                        tag = "高强度",
                        selected = selectedPreset == 3,
                        onClick = { selectedPreset = 3 },
                    )
                    PresetOptionCard(
                        title = "自定义题量与时长",
                        subtitle = "自由调整 20~100 题（80% 单选 + 20% 多选），结合各科占比灵活组卷",
                        tag = "灵活配置",
                        selected = selectedPreset == 4,
                        onClick = { selectedPreset = 4 },
                    )
                }
            }

            if (selectedPreset == 4) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("自定义参数", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("总题量：${customCount.roundToInt()} 题", fontWeight = FontWeight.Medium)
                            Slider(
                                value = customCount,
                                onValueChange = { customCount = (it / 10f).roundToInt() * 10f },
                                valueRange = 20f..100f,
                                steps = 7,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("考试时长：${customMinutes.roundToInt()} 分钟", fontWeight = FontWeight.Medium)
                            Slider(
                                value = customMinutes,
                                onValueChange = { customMinutes = (it / 10f).roundToInt() * 10f },
                                valueRange = 20f..120f,
                                steps = 9,
                            )
                        }
                    }
                }
            }

            // Subject Ratio Customization Card (for all proportional exam modes)
            if (!activeConfig.isFullBank) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "各科出题占比调整",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!savedRatios.isOfficialDefault) {
                                    TextButton(onClick = { onUpdateRatios(SubjectRatios.OFFICIAL) }) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("恢复 30/42/28", fontSize = 12.sp)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            SubjectRatioEditorContent(
                                ratios = savedRatios,
                                onChange = onUpdateRatios,
                            )
                        }
                    }
                }
            }

            // Live Blueprint Preview
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (activeConfig.isFullBank) {
                                "全量题库完整覆盖（两套题库无遗漏）"
                            } else {
                                "本卷精确题量与分值预览"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Dynamic proportional bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            if (quota.publicTotal > 0) {
                                Box(modifier = Modifier.weight(quota.publicTotal.toFloat()).height(10.dp).background(PublicBadgeColor))
                            }
                            if (quota.specBasicTotal > 0) {
                                Box(modifier = Modifier.weight(quota.specBasicTotal.toFloat()).height(10.dp).background(BasicBadgeColor))
                            }
                            if (quota.specLawTotal > 0) {
                                Box(modifier = Modifier.weight(quota.specLawTotal.toFloat()).height(10.dp).background(LawBadgeColor))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        QuotaRow(
                            color = PublicBadgeColor,
                            label = "公共图片题库",
                            detail = "${quota.publicSingle} 单选 + ${quota.publicMulti} 多选 = ${quota.publicTotal} 题",
                            points = "${quota.publicPoints} 分 (${quota.publicTotal * 100 / quota.totalQuestions}%)",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        QuotaRow(
                            color = BasicBadgeColor,
                            label = "专业 · 辐射防护基础",
                            detail = "${quota.specBasicSingle} 单选 + ${quota.specBasicMulti} 多选 = ${quota.specBasicTotal} 题",
                            points = "${quota.specBasicPoints} 分 (${quota.specBasicTotal * 100 / quota.totalQuestions}%)",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        QuotaRow(
                            color = LawBadgeColor,
                            label = "专业 · 辐射安全法规",
                            detail = "${quota.specLawSingle} 单选 + ${quota.specLawMulti} 多选 = ${quota.specLawTotal} 题",
                            points = "${quota.specLawPoints} 分 (${quota.specLawTotal * 100 / quota.totalQuestions}%)",
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "题型合计：${quota.singleTotal} 单选 + ${quota.multiTotal} 多选",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            )
                            Text(
                                text = "满分 ${quota.maxScore} 分 · ${passScore} 分及格",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 13.5.sp,
                            )
                        }
                    }
                }
            }

            // Weak questions & shuffle options toggles
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("优先抽取错题与未做题", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    text = "开启后按当前各科占比优先从薄弱题抽卷",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = prioritizeWeak,
                                onCheckedChange = { prioritizeWeak = it },
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("打乱选项顺序", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    text = "随机重排各题 A–E 选项与答案序号，交卷按实际内容判分",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = shuffleOptions,
                                onCheckedChange = onToggleShuffleOptions,
                            )
                        }
                    }
                }
            }

            // Official Scoring Rules Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Rule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("考核判分规则", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "• 单选题：每题 2 分，不选、错选均不得分。\n" +
                                "• 多选题：每题 4 分，全部选对得 4 分；少选每个正确选项得 1 分；错选不得分。\n" +
                                "• 合格标准：达到总分 75% 即为合格（标准 120 分卷 90 分及格）。\n" +
                                "• 交卷后系统自动判分、生成分模块成绩单，并将错题/漏选题自动收录至错题本。",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetOptionCard(
    title: String,
    subtitle: String,
    tag: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) cs.primaryContainer.copy(alpha = 0.55f) else cs.surface,
        ),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) cs.primary else cs.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) cs.primary else cs.surfaceVariant,
                    ) {
                        Text(
                            text = tag,
                            color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = cs.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "已选", tint = cs.primary)
            }
        }
    }
}

@Composable
private fun QuotaRow(
    color: Color,
    label: String,
    detail: String,
    points: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            Text(text = detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(text = points, fontWeight = FontWeight.Bold, color = color, fontSize = 13.5.sp)
    }
}
