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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.model.SubjectRatios
import com.radiationsafety.quiz.model.ThemeMode
import com.radiationsafety.quiz.model.TypeFilter
import com.radiationsafety.quiz.ui.components.PracticeCountDialog
import com.radiationsafety.quiz.ui.components.SubjectRatioDialog
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.CorrectGreen
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import com.radiationsafety.quiz.ui.theme.TealPrimary
import com.radiationsafety.quiz.ui.theme.TealPrimaryDark
import com.radiationsafety.quiz.ui.theme.WrongRed
import com.radiationsafety.quiz.viewmodel.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: AppUiState,
    onOpenExamSetup: () -> Unit,
    onStartFullBankExam: () -> Unit,
    onStartSmartPractice: () -> Unit,
    onUpdateRatios: (SubjectRatios) -> Unit,
    onUpdateSmartPracticeCount: (Int) -> Unit,
    onUpdateCategoryPracticeLimit: (Int) -> Unit,
    onToggleShuffleOptions: (Boolean) -> Unit,
    onStartCategory: (QuestionCategory?, TypeFilter, Boolean, Boolean, Int?) -> Unit,
    onOpenWrongBook: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTopics: () -> Unit,
    onOpenExamHistory: () -> Unit,
    onOpenSearch: () -> Unit,
    onCycleTheme: () -> Unit,
    onResetProgress: () -> Unit,
) {
    var selectedTypeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showRatioDialog by remember { mutableStateOf(false) }
    var showSmartCountDialog by remember { mutableStateOf(false) }
    var showCategoryLimitDialog by remember { mutableStateOf(false) }

    val progress = uiState.progress
    val ratios = progress.subjectRatios
    val totalCount = uiState.allQuestions.size.coerceAtLeast(1)
    val smartCount = progress.smartPracticeCount.coerceIn(1, totalCount)
    val smartCountShort = if (smartCount >= uiState.allQuestions.size) "全量" else "${smartCount}题"
    val categoryLimit = progress.categoryPracticeLimit
    val activeCategoryLimit: Int? = if (categoryLimit > 0) categoryLimit else null
    val categoryCaps = remember(uiState.allQuestions) {
        intArrayOf(
            uiState.allQuestions.count { it.category == QuestionCategory.PUBLIC_IMAGE.key },
            uiState.allQuestions.count { it.category == QuestionCategory.SPEC_BASIC.key },
            uiState.allQuestions.count { it.category == QuestionCategory.SPEC_LAW.key },
        )
    }
    val masteredCount = progress.masteredIds.size
    val wrongCount = progress.wrongCountMap.size
    val favCount = progress.favoriteIds.size
    val accuracy = if (progress.totalAttemptedCount > 0) {
        (progress.totalCorrectCount * 100 / progress.totalAttemptedCount)
    } else {
        0
    }
    val bestExamScore = progress.examHistory.maxOfOrNull { it.earnedScore }
    val passedExams = progress.examHistory.count { it.passed }
    val topicCount = uiState.topicCounts.size.coerceAtLeast(STANDARD_KNOWLEDGE_TOPICS.size)
    val weakTopicCount = remember(uiState.allQuestions, progress.wrongCountMap) {
        uiState.allQuestions
            .filter { it.id in progress.wrongCountMap && it.topic.isNotBlank() }
            .map { it.topic }
            .toSet()
            .size
    }

    if (showRatioDialog) {
        SubjectRatioDialog(
            initialRatios = ratios,
            onDismiss = { showRatioDialog = false },
            onConfirm = onUpdateRatios,
        )
    }

    if (showSmartCountDialog) {
        PracticeCountDialog(
            title = "调节智能刷题题目数",
            subtitle = "按当前三科占比（${ratios.publicPercent}/${ratios.specBasicPercent}/${ratios.specLawPercent}%）优先抽取错题与未掌握题",
            initialCount = smartCount,
            maxCount = uiState.allQuestions.size,
            defaultResetCount = 50,
            allowUnlimited = false,
            subjectRatios = ratios,
            categoryCaps = categoryCaps,
            confirmLabel = "保存并生效",
            onDismiss = { showSmartCountDialog = false },
            onConfirm = onUpdateSmartPracticeCount,
        )
    }

    if (showCategoryLimitDialog) {
        PracticeCountDialog(
            title = "调节分库单次刷题数",
            subtitle = "作用于下方分库顺序与随机刷题；设为「全部不限」时按完整题库断点续刷",
            initialCount = categoryLimit,
            maxCount = uiState.allQuestions.size,
            defaultResetCount = 0,
            allowUnlimited = true,
            confirmLabel = "保存并生效",
            onDismiss = { showCategoryLimitDialog = false },
            onConfirm = onUpdateCategoryPracticeLimit,
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("清空学习记录？") },
            text = { Text("将清除所有刷题进度、错题本、收藏夹和模拟考试记录，此操作不可恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                ) {
                    Text("确认清空", color = WrongRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("取消") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "辐射安全考核刷题",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "科研、生产及其他 + 公共图片题库（2022版）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Rounded.Search, contentDescription = "搜题")
                    }
                    IconButton(onClick = onCycleTheme) {
                        Icon(
                            imageVector = when (progress.themeMode) {
                                ThemeMode.DARK -> Icons.Rounded.LightMode
                                else -> Icons.Rounded.DarkMode
                            },
                            contentDescription = "切换深色/浅色主题",
                        )
                    }
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "更多选项")
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "主题：${
                                            when (progress.themeMode) {
                                                ThemeMode.SYSTEM -> "跟随系统"
                                                ThemeMode.LIGHT -> "浅色模式"
                                                ThemeMode.DARK -> "深色模式"
                                            }
                                        }"
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onCycleTheme()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "打乱选项顺序：${if (progress.shuffleOptions) "已开启" else "已关闭"}"
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleShuffleOptions(!progress.shuffleOptions)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("清空全部学习记录", color = WrongRed) },
                                onClick = {
                                    showMoreMenu = false
                                    showResetConfirm = true
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Hero Mastery Overview Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(TealPrimaryDark, TealPrimary, Color(0xFF0E7490))
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "总掌握进度",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 13.sp,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "$masteredCount",
                                        color = Color.White,
                                        fontSize = 32.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = " / ${uiState.allQuestions.size} 题",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 15.sp,
                                        modifier = Modifier.padding(bottom = 5.dp),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.16f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = if (bestExamScore != null) "${bestExamScore}分" else "--",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "模考最高",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { (masteredCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFFFBBF24),
                            trackColor = Color.White.copy(alpha = 0.22f),
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            HeroStatItem("累计正确率", if (progress.totalAttemptedCount > 0) "$accuracy%" else "--")
                            HeroStatItem("待攻克错题", "${wrongCount} 题")
                            HeroStatItem("模考通过", "${passedExams}/${progress.examHistory.size} 次")
                        }
                    }
                }
            }

            // 2. Primary Action Cards: Mock Exam + Smart 30% Weighted Practice
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenExamSetup),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "模拟考试模式",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = PublicBadgeColor.copy(alpha = 0.15f),
                                    ) {
                                        Text(
                                            text = "公共 ${ratios.publicPercent}%",
                                            color = PublicBadgeColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        onClick = { showRatioDialog = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Tune,
                                                contentDescription = "调整各科占比",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "调占比",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "标准 50 题 / 120 分 / 60 分钟 · 40 单选 + 10 多选（90 分及格）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Live 3-part ratio visual bar
                        RatioStripBar(ratios = ratios)

                        Spacer(modifier = Modifier.height(10.dp))

                        // Inline Smart Practice question count adjuster
                        PracticeCountQuickBar(
                            label = "刷题题量",
                            currentCount = smartCount,
                            totalCount = uiState.allQuestions.size,
                            allowUnlimited = false,
                            presets = listOf(20, 30, 50, 100),
                            onSelectPreset = onUpdateSmartPracticeCount,
                            onOpenCustom = { showSmartCountDialog = true },
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Global shuffle answer option order switch
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (progress.shuffleOptions) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                            },
                            border = if (progress.shuffleOptions) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleShuffleOptions(!progress.shuffleOptions) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = null,
                                    tint = if (progress.shuffleOptions) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "打乱选项顺序",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                    )
                                    Text(
                                        text = "随机重排 A–E 选项与答案序号，防背字母",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = progress.shuffleOptions,
                                    onCheckedChange = onToggleShuffleOptions,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenExamSetup,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("标准模拟考", fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = onStartSmartPractice,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("智能刷题 · $smartCountShort", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dedicated Full-Bank 623-question mode bar
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onStartCategory(null, TypeFilter.ALL, false, false, null) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("全量刷题（623题）", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = onStartFullBankExam,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("全量模拟考（623题）", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // 3. Quick Utility Tiles (Wrong Book, Favorites, Study Mode, Exam History)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickTile(
                        title = "错题本",
                        badge = "${wrongCount} 题",
                        icon = Icons.Rounded.ErrorOutline,
                        tint = WrongRed,
                        onClick = onOpenWrongBook,
                        modifier = Modifier.weight(1f),
                    )
                    QuickTile(
                        title = "收藏夹",
                        badge = "${favCount} 题",
                        icon = Icons.Rounded.Bookmark,
                        tint = PublicBadgeColor,
                        onClick = onOpenFavorites,
                        modifier = Modifier.weight(1f),
                    )
                    QuickTile(
                        title = "背题模式",
                        badge = "答案+解析",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        tint = CorrectGreen,
                        onClick = { onStartCategory(null, selectedTypeFilter, false, true, null) },
                        modifier = Modifier.weight(1f),
                    )
                    QuickTile(
                        title = "模考记录",
                        badge = "${progress.examHistory.size} 场",
                        icon = Icons.Rounded.History,
                        tint = LawBadgeColor,
                        onClick = onOpenExamHistory,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 3.5. Knowledge Topics Entry Banner Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, LawBadgeColor.copy(alpha = 0.32f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenTopics),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(LawBadgeColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = null,
                                tint = LawBadgeColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "知识点专题精练",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = LawBadgeColor.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = "${topicCount} 专题 · 全解析",
                                        color = LawBadgeColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (weakTopicCount > 0) {
                                    "当前 ${weakTopicCount} 个专题含待攻克错题 · 支持刷题与精读解析"
                                } else {
                                    "623 题逐题精析 + 速记口诀 + 法规依据 · 按考点查漏补缺"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "进入知识点专题",
                            tint = LawBadgeColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // 4. Section Header + Type Filter Chips + Session Question Limit Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "分库专项刷题",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TypeFilter.entries.forEach { tf ->
                                FilterChip(
                                    selected = selectedTypeFilter == tf,
                                    onClick = { selectedTypeFilter = tf },
                                    label = { Text(tf.label, fontSize = 12.sp) },
                                )
                            }
                        }
                    }
                    PracticeCountQuickBar(
                        label = "单次题量",
                        currentCount = categoryLimit,
                        totalCount = uiState.allQuestions.size,
                        allowUnlimited = true,
                        presets = listOf(0, 20, 30, 50),
                        onSelectPreset = onUpdateCategoryPracticeLimit,
                        onOpenCustom = { showCategoryLimitDialog = true },
                    )
                }
            }

            // 5. Three Question Bank Cards + Full Bank
            item {
                val pubList = uiState.allQuestions.filter { it.category == QuestionCategory.PUBLIC_IMAGE.key }
                val pubMastered = pubList.count { it.id in progress.masteredIds }
                BankDeckCard(
                    title = "公共题库 · 电离辐射图片题",
                    subtitle = "单选 94 题 + 多选 110 题 · 考卷占比 30%",
                    done = pubMastered,
                    total = pubList.size,
                    accent = PublicBadgeColor,
                    icon = Icons.Rounded.Image,
                    onSequential = { onStartCategory(QuestionCategory.PUBLIC_IMAGE, selectedTypeFilter, false, false, activeCategoryLimit) },
                    onRandom = { onStartCategory(QuestionCategory.PUBLIC_IMAGE, selectedTypeFilter, true, false, activeCategoryLimit) },
                )
            }

            item {
                val basicList = uiState.allQuestions.filter { it.category == QuestionCategory.SPEC_BASIC.key }
                val basicMastered = basicList.count { it.id in progress.masteredIds }
                BankDeckCard(
                    title = "科研生产 · 电离辐射安全与防护基础",
                    subtitle = "单选 217 题 + 多选 80 题（含 8 道图片题）· 专业占 60%",
                    done = basicMastered,
                    total = basicList.size,
                    accent = BasicBadgeColor,
                    icon = Icons.Rounded.Science,
                    onSequential = { onStartCategory(QuestionCategory.SPEC_BASIC, selectedTypeFilter, false, false, activeCategoryLimit) },
                    onRandom = { onStartCategory(QuestionCategory.SPEC_BASIC, selectedTypeFilter, true, false, activeCategoryLimit) },
                )
            }

            item {
                val lawList = uiState.allQuestions.filter { it.category == QuestionCategory.SPEC_LAW.key }
                val lawMastered = lawList.count { it.id in progress.masteredIds }
                BankDeckCard(
                    title = "科研生产 · 核技术利用辐射安全法律法规",
                    subtitle = "单选 68 题 + 多选 54 题 · 专业占 40%",
                    done = lawMastered,
                    total = lawList.size,
                    accent = LawBadgeColor,
                    icon = Icons.Rounded.Gavel,
                    onSequential = { onStartCategory(QuestionCategory.SPEC_LAW, selectedTypeFilter, false, false, activeCategoryLimit) },
                    onRandom = { onStartCategory(QuestionCategory.SPEC_LAW, selectedTypeFilter, true, false, activeCategoryLimit) },
                )
            }

            item {
                BankDeckCard(
                    title = "全库合集 · 全部 623 题",
                    subtitle = "涵盖公共图片题库与科研生产及其他完整题库",
                    done = masteredCount,
                    total = uiState.allQuestions.size,
                    accent = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.Quiz,
                    onSequential = { onStartCategory(null, selectedTypeFilter, false, false, activeCategoryLimit) },
                    onRandom = { onStartCategory(null, selectedTypeFilter, true, false, activeCategoryLimit) },
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PracticeCountQuickBar(
    label: String,
    currentCount: Int,
    totalCount: Int,
    allowUnlimited: Boolean,
    presets: List<Int>,
    onSelectPreset: (Int) -> Unit,
    onOpenCustom: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val isCustomSelected = currentCount !in presets
    val customDisplay = when {
        allowUnlimited && currentCount <= 0 -> "全部"
        !allowUnlimited && currentCount >= totalCount -> "全量"
        else -> "${currentCount}题"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = cs.onSurfaceVariant,
        )
        presets.forEach { preset ->
            val selected = currentCount == preset
            val chipText = if (preset == 0) "全部" else "${preset}题"
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (selected) cs.primaryContainer else cs.surfaceVariant.copy(alpha = 0.7f),
                border = if (selected) BorderStroke(1.dp, cs.primary.copy(alpha = 0.55f)) else null,
                modifier = Modifier.clickable { onSelectPreset(preset) },
            ) {
                Text(
                    text = chipText,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isCustomSelected) cs.secondaryContainer else cs.surfaceVariant,
            border = if (isCustomSelected) BorderStroke(1.dp, cs.secondary.copy(alpha = 0.6f)) else null,
            onClick = onOpenCustom,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Tune,
                    contentDescription = "自定义题量",
                    tint = if (isCustomSelected) cs.secondary else cs.primary,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (isCustomSelected) customDisplay else "自定义",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCustomSelected) cs.onSecondaryContainer else cs.primary,
                )
            }
        }
    }
}

@Composable
private fun HeroStatItem(label: String, value: String) {
    Column {
        Text(text = value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(text = label, color = Color.White.copy(alpha = 0.78f), fontSize = 11.5.sp)
    }
}

@Composable
fun RatioStripBar(
    ratios: SubjectRatios = SubjectRatios.OFFICIAL,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            if (ratios.publicPercent > 0) {
                Box(modifier = Modifier.weight(ratios.publicPercent.toFloat()).height(8.dp).background(PublicBadgeColor))
            }
            if (ratios.specBasicPercent > 0) {
                Box(modifier = Modifier.weight(ratios.specBasicPercent.toFloat()).height(8.dp).background(BasicBadgeColor))
            }
            if (ratios.specLawPercent > 0) {
                Box(modifier = Modifier.weight(ratios.specLawPercent.toFloat()).height(8.dp).background(LawBadgeColor))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RatioLegend(PublicBadgeColor, "公共图片 ${ratios.publicPercent}%")
            RatioLegend(BasicBadgeColor, "专业基础 ${ratios.specBasicPercent}%")
            RatioLegend(LawBadgeColor, "法律法规 ${ratios.specLawPercent}%")
        }
    }
}

@Composable
private fun RatioLegend(color: Color, label: String) {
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
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuickTile(
    title: String,
    badge: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                text = badge,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BankDeckCard(
    title: String,
    subtitle: String,
    done: Int,
    total: Int,
    accent: Color,
    icon: ImageVector,
    onSequential: () -> Unit,
    onRandom: () -> Unit,
) {
    val ratio = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSequential),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRandom) {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = "随机刷此题库",
                        tint = accent,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.14f),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "$done / $total",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
