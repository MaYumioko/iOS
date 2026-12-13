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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.CorrectGreen
import com.radiationsafety.quiz.ui.theme.CorrectGreenBg
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import com.radiationsafety.quiz.ui.theme.WrongRed
import com.radiationsafety.quiz.ui.theme.WrongRedBg
import com.radiationsafety.quiz.viewmodel.AppUiState

enum class TopicDomain(val label: String, val shortLabel: String, val accent: Color) {
    PHYSICS("物理基础与生物效应", "物理与效应", BasicBadgeColor),
    PROTECTION("辐射防护与监测技术", "防护与监测", PublicBadgeColor),
    LAW("法律法规与事故应急", "法规与应急", LawBadgeColor),
}

data class StandardTopicMeta(
    val order: Int,
    val name: String,
    val domain: TopicDomain,
)

val STANDARD_KNOWLEDGE_TOPICS: List<StandardTopicMeta> = listOf(
    StandardTopicMeta(1, "原子结构与核素", TopicDomain.PHYSICS),
    StandardTopicMeta(2, "电离与非电离辐射", TopicDomain.PHYSICS),
    StandardTopicMeta(3, "射线性质与相互作用", TopicDomain.PHYSICS),
    StandardTopicMeta(4, "放射性衰变与半衰期", TopicDomain.PHYSICS),
    StandardTopicMeta(5, "天然与人工辐射源", TopicDomain.PHYSICS),
    StandardTopicMeta(6, "辐射量与单位", TopicDomain.PHYSICS),
    StandardTopicMeta(7, "生物效应与辐射敏感性", TopicDomain.PHYSICS),
    StandardTopicMeta(8, "辐射防护基本原则", TopicDomain.PROTECTION),
    StandardTopicMeta(9, "剂量限值与工作场所分区", TopicDomain.PROTECTION),
    StandardTopicMeta(10, "外照射防护与屏蔽", TopicDomain.PROTECTION),
    StandardTopicMeta(11, "内照射防护与废物管理", TopicDomain.PROTECTION),
    StandardTopicMeta(12, "辐射探测器原理与分类", TopicDomain.PROTECTION),
    StandardTopicMeta(13, "仪器性能与监测仪表读数", TopicDomain.PROTECTION),
    StandardTopicMeta(14, "场所、环境与流出物监测", TopicDomain.PROTECTION),
    StandardTopicMeta(15, "个人剂量监测与管理", TopicDomain.PROTECTION),
    StandardTopicMeta(16, "法规体系与监管职责", TopicDomain.LAW),
    StandardTopicMeta(17, "放射源与射线装置分类", TopicDomain.LAW),
    StandardTopicMeta(18, "辐射安全许可证与环评", TopicDomain.LAW),
    StandardTopicMeta(19, "豁免管理与进出口转让", TopicDomain.LAW),
    StandardTopicMeta(20, "辐射安全保卫与操作规范", TopicDomain.LAW),
    StandardTopicMeta(21, "辐射事故分级与应急响应", TopicDomain.LAW),
)

private enum class TopicSortMode(val label: String) {
    SYLLABUS("大纲顺序"),
    WEAK_FIRST("错题优先"),
    LOW_MASTERY("掌握率低优先"),
}

private data class TopicStatItem(
    val meta: StandardTopicMeta,
    val totalCount: Int,
    val masteredCount: Int,
    val wrongCount: Int,
    val publicCount: Int,
    val basicCount: Int,
    val lawCount: Int,
) {
    val masteryRatio: Float
        get() = if (totalCount > 0) (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f

    val masteryPercent: Int
        get() = if (totalCount > 0) (masteredCount * 100 / totalCount) else 0
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicsScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onStartTopicPractice: (topic: String, studyMode: Boolean) -> Unit,
) {
    var selectedDomain by remember { mutableStateOf<TopicDomain?>(null) }
    var onlyWithWrong by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(TopicSortMode.SYLLABUS) }

    val masteredIds = uiState.progress.masteredIds
    val wrongIds = uiState.progress.wrongCountMap.keys

    val allTopicStats = remember(uiState.allQuestions, masteredIds, wrongIds) {
        val grouped = uiState.allQuestions
            .filter { it.topic.isNotBlank() }
            .groupBy { it.topic }

        val knownNames = STANDARD_KNOWLEDGE_TOPICS.map { it.name }.toSet()
        val extraMetas = grouped.keys
            .filter { it !in knownNames }
            .sorted()
            .mapIndexed { idx, name ->
                StandardTopicMeta(
                    order = STANDARD_KNOWLEDGE_TOPICS.size + idx + 1,
                    name = name,
                    domain = TopicDomain.PHYSICS,
                )
            }

        (STANDARD_KNOWLEDGE_TOPICS + extraMetas).map { meta ->
            val qs = grouped[meta.name].orEmpty()
            TopicStatItem(
                meta = meta,
                totalCount = qs.size,
                masteredCount = qs.count { it.id in masteredIds },
                wrongCount = qs.count { it.id in wrongIds },
                publicCount = qs.count { it.category == QuestionCategory.PUBLIC_IMAGE.key },
                basicCount = qs.count { it.category == QuestionCategory.SPEC_BASIC.key },
                lawCount = qs.count { it.category == QuestionCategory.SPEC_LAW.key },
            )
        }
    }

    val displayedTopics = remember(allTopicStats, selectedDomain, onlyWithWrong, sortMode) {
        allTopicStats
            .filter { selectedDomain == null || it.meta.domain == selectedDomain }
            .filter { !onlyWithWrong || it.wrongCount > 0 }
            .let { list ->
                when (sortMode) {
                    TopicSortMode.SYLLABUS -> list.sortedBy { it.meta.order }
                    TopicSortMode.WEAK_FIRST -> list.sortedWith(
                        compareByDescending<TopicStatItem> { it.wrongCount }
                            .thenBy { it.masteryRatio }
                            .thenBy { it.meta.order }
                    )
                    TopicSortMode.LOW_MASTERY -> list.sortedWith(
                        compareBy<TopicStatItem> { it.masteryRatio }
                            .thenByDescending { it.wrongCount }
                            .thenBy { it.meta.order }
                    )
                }
            }
    }

    val fullyMasteredTopicCount = allTopicStats.count { it.totalCount > 0 && it.masteredCount == it.totalCount }
    val weakTopicCount = allTopicStats.count { it.wrongCount > 0 }
    val totalQuestions = uiState.allQuestions.size.coerceAtLeast(1)
    val totalMastered = masteredIds.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "知识点专题（${allTopicStats.size} 专题）",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "623 题全配原理解析、口诀与法规依据",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Domain & Weak filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedDomain == null && !onlyWithWrong,
                        onClick = {
                            selectedDomain = null
                            onlyWithWrong = false
                        },
                        label = { Text("全部 (${allTopicStats.size})", fontSize = 12.5.sp) },
                    )
                }
                items(TopicDomain.entries) { domain ->
                    val cnt = allTopicStats.count { it.meta.domain == domain }
                    FilterChip(
                        selected = selectedDomain == domain,
                        onClick = {
                            selectedDomain = if (selectedDomain == domain) null else domain
                        },
                        label = { Text("${domain.shortLabel} ($cnt)", fontSize = 12.5.sp) },
                    )
                }
                item {
                    FilterChip(
                        selected = onlyWithWrong,
                        onClick = { onlyWithWrong = !onlyWithWrong },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (onlyWithWrong) WrongRed else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        label = { Text("含错题 ($weakTopicCount)", fontSize = 12.5.sp) },
                    )
                }
            }

            // Sort bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = "排序",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                TopicSortMode.entries.forEach { mode ->
                    val active = sortMode == mode
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier.clickable { sortMode = mode },
                    ) {
                        Text(
                            text = mode.label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (displayedTopics.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (onlyWithWrong) "太棒了！当前筛选下没有含错题的专题" else "暂无匹配的知识点专题",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Compact summary card at top
                    item(key = "topics_summary_header") {
                        TopicsSummaryCard(
                            totalTopics = allTopicStats.size,
                            fullyMasteredTopics = fullyMasteredTopicCount,
                            weakTopics = weakTopicCount,
                            totalMastered = totalMastered,
                            totalQuestions = totalQuestions,
                        )
                    }

                    items(displayedTopics, key = { it.meta.name }) { item ->
                        TopicDeckCard(
                            item = item,
                            onPractice = { onStartTopicPractice(item.meta.name, false) },
                            onStudyExplanations = { onStartTopicPractice(item.meta.name, true) },
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun TopicsSummaryCard(
    totalTopics: Int,
    fullyMasteredTopics: Int,
    weakTopics: Int,
    totalMastered: Int,
    totalQuestions: Int,
) {
    val cs = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cs.primaryContainer.copy(alpha = 0.52f)),
        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.School,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "考纲知识图谱总览",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = cs.onPrimaryContainer,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${totalMastered * 100 / totalQuestions}% 已掌握",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (totalMastered.toFloat() / totalQuestions.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = cs.primary,
                trackColor = cs.surface.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "已通关专题：$fullyMasteredTopics / $totalTopics",
                    fontSize = 12.sp,
                    color = cs.onPrimaryContainer,
                )
                Text(
                    text = if (weakTopics > 0) "待补弱专题：$weakTopics 个" else "全部专题暂无错题",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (weakTopics > 0) WrongRed else CorrectGreen,
                )
            }
        }
    }
}

@Composable
private fun TopicDeckCard(
    item: TopicStatItem,
    onPractice: () -> Unit,
    onStudyExplanations: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val accent = item.meta.domain.accent
    val compositionParts = buildList {
        if (item.publicCount > 0) add("图片 ${item.publicCount}")
        if (item.basicCount > 0) add("基础 ${item.basicCount}")
        if (item.lawCount > 0) add("法规 ${item.lawCount}")
    }
    val compositionText = if (compositionParts.isNotEmpty()) {
        "共 ${item.totalCount} 题 · ${compositionParts.joinToString(" / ")}"
    } else {
        "共 ${item.totalCount} 题"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        border = BorderStroke(
            width = if (item.wrongCount > 0) 1.2.dp else 1.dp,
            color = if (item.wrongCount > 0) WrongRed.copy(alpha = 0.35f) else cs.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = item.totalCount > 0, onClick = onPractice),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.meta.order.toString().padStart(2, '0'),
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.meta.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = compositionText,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                when {
                    item.wrongCount > 0 -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WrongRedBg,
                        ) {
                            Text(
                                text = "错 ${item.wrongCount} 题",
                                color = WrongRed,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    item.totalCount > 0 && item.masteredCount == item.totalCount -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CorrectGreenBg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = CorrectGreen,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "已掌握",
                                    color = CorrectGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = item.meta.domain.shortLabel,
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mastery progress row
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { item.masteryRatio },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (item.masteredCount == item.totalCount && item.totalCount > 0) CorrectGreen else accent,
                    trackColor = accent.copy(alpha = 0.14f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "掌握 ${item.masteredCount}/${item.totalCount} (${item.masteryPercent}%)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action row: Topic Practice & Study Explanations
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPractice,
                    enabled = item.totalCount > 0,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("专题刷题", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onStudyExplanations,
                    enabled = item.totalCount > 0,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("精读解析", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
