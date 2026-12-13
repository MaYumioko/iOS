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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.radiationsafety.quiz.engine.QuizEngine
import com.radiationsafety.quiz.model.AnswerStatus
import com.radiationsafety.quiz.model.DisplayedOption
import com.radiationsafety.quiz.model.Question
import com.radiationsafety.quiz.model.QuestionCategory
import com.radiationsafety.quiz.model.ResolvedQuestionOptions
import com.radiationsafety.quiz.ui.theme.BasicBadgeColor
import com.radiationsafety.quiz.ui.theme.CorrectGreen
import com.radiationsafety.quiz.ui.theme.CorrectGreenBg
import com.radiationsafety.quiz.ui.theme.LawBadgeColor
import com.radiationsafety.quiz.ui.theme.PartialAmber
import com.radiationsafety.quiz.ui.theme.PartialAmberBg
import com.radiationsafety.quiz.ui.theme.PublicBadgeColor
import com.radiationsafety.quiz.ui.theme.WrongRed
import com.radiationsafety.quiz.ui.theme.WrongRedBg

@Composable
fun QuestionCard(
    question: Question,
    displayNumber: Int,
    selectedOptions: Set<String>,
    showAnswer: Boolean,
    isSubmitted: Boolean,
    isFavorite: Boolean,
    isFlagged: Boolean = false,
    showFlagButton: Boolean = false,
    wrongCount: Int = 0,
    optionOrder: List<String>? = null,
    shuffleOptionsEnabled: Boolean = false,
    onSelectOption: (String) -> Unit,
    onSubmitMulti: (() -> Unit)? = null,
    onRedo: (() -> Unit)? = null,
    onToggleFavorite: () -> Unit,
    onToggleFlag: (() -> Unit)? = null,
    onToggleShuffleOptions: (() -> Unit)? = null,
    onOpenTopic: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var zoomImage by remember { mutableStateOf<Pair<String, String?>?>(null) }
    val resolvedOptions = remember(question.id, optionOrder) {
        QuizEngine.resolveQuestionOptions(question, optionOrder)
    }

    zoomImage?.let { (file, cap) ->
        ImageZoomDialog(
            imageFileName = file,
            caption = cap,
            onDismiss = { zoomImage = null },
        )
    }

    val scrollState = rememberScrollState()
    val categoryColor = when (question.questionCategory) {
        QuestionCategory.PUBLIC_IMAGE -> PublicBadgeColor
        QuestionCategory.SPEC_BASIC -> BasicBadgeColor
        QuestionCategory.SPEC_LAW -> LawBadgeColor
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Metadata badge row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = categoryColor.copy(alpha = 0.14f),
            ) {
                Text(
                    text = question.questionCategory.shortName,
                    color = categoryColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = if (question.isMulti) "多选题 · 4分" else "单选题 · 2分",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            if (wrongCount > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = WrongRedBg,
                ) {
                    Text(
                        text = "错 ${wrongCount} 次",
                        color = WrongRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (showFlagButton && onToggleFlag != null) {
                IconButton(
                    onClick = onToggleFlag,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (isFlagged) Icons.Rounded.Flag else Icons.Rounded.OutlinedFlag,
                        contentDescription = "标记疑难",
                        tint = if (isFlagged) PublicBadgeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "收藏试题",
                    tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Question stem
        Text(
            text = "$displayNumber. ${question.stem}",
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 16.5.sp,
                lineHeight = 25.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "原题号：${question.questionCategory.shortName} 第 ${question.number} 题",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (onToggleShuffleOptions != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (shuffleOptionsEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    },
                    border = if (shuffleOptionsEnabled) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    } else {
                        null
                    },
                    onClick = onToggleShuffleOptions,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "打乱答案序号",
                            tint = if (shuffleOptionsEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (shuffleOptionsEnabled) "选项乱序：开" else "打乱选项",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (shuffleOptionsEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            } else if (resolvedOptions.isShuffled) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "选项已乱序",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Stem images (with white diagram backdrop + tap to zoom)
        if (question.stemImages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            question.stemImages.forEachIndexed { idx, fileName ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { zoomImage = fileName to "题干配图 ${if (question.stemImages.size > 1) idx + 1 else ""}（双指可缩放）" },
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = "file:///android_asset/images/$fileName",
                            contentDescription = "题干配图",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 300.dp)
                                .padding(8.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(topStart = 10.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier.align(Alignment.BottomEnd),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "放大查看",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("查看大图", color = Color.White, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Options section
        if (question.hasOptionImages) {
            // 2-column responsive visual option grid for image-option questions
            val rows = resolvedOptions.options.chunked(2)
            rows.forEach { rowOpts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowOpts.forEach { opt ->
                        ImageOptionCard(
                            option = opt,
                            isMulti = question.isMulti,
                            isSelected = opt.originalLabel in selectedOptions,
                            isCorrectOption = opt.originalLabel in question.answerSet,
                            showAnswer = showAnswer,
                            onSelect = { onSelectOption(opt.originalLabel) },
                            onZoom = { img -> zoomImage = img to "选项 ${opt.displayLabel}${if (opt.text.isNotBlank()) "：${opt.text}" else ""}" },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowOpts.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        } else {
            // Standard text option rows
            resolvedOptions.options.forEach { opt ->
                TextOptionRow(
                    option = opt,
                    isMulti = question.isMulti,
                    isSelected = opt.originalLabel in selectedOptions,
                    isCorrectOption = opt.originalLabel in question.answerSet,
                    showAnswer = showAnswer,
                    onSelect = { onSelectOption(opt.originalLabel) },
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Confirm button for Multi-choice in Practice mode (when not yet submitted and not in Study mode)
        if (question.isMulti && !showAnswer && onSubmitMulti != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onSubmitMulti,
                enabled = selectedOptions.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = if (selectedOptions.isEmpty()) "请选择至少一项后提交" else "确认提交（已选 ${resolvedOptions.formatLabelsForDisplay(selectedOptions)}）",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Answer & Scoring feedback banner
        if (showAnswer) {
            Spacer(modifier = Modifier.height(10.dp))
            AnswerFeedbackCard(
                question = question,
                resolvedOptions = resolvedOptions,
                selectedOptions = selectedOptions,
                isSubmitted = isSubmitted,
                onRedo = onRedo,
            )

            if (question.hasExplanation) {
                Spacer(modifier = Modifier.height(12.dp))
                KnowledgeExplanationCard(
                    question = question,
                    resolvedOptions = resolvedOptions,
                    onOpenTopic = onOpenTopic,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun TextOptionRow(
    option: DisplayedOption,
    isMulti: Boolean,
    isSelected: Boolean,
    isCorrectOption: Boolean,
    showAnswer: Boolean,
    onSelect: () -> Unit,
) {
    val (containerColor, borderColor, badgeBg, badgeFg) = resolveOptionColors(
        isSelected = isSelected,
        isCorrectOption = isCorrectOption,
        showAnswer = showAnswer,
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected || (showAnswer && isCorrectOption)) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !showAnswer, onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(if (isMulti) RoundedCornerShape(7.dp) else CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.displayLabel,
                    color = badgeFg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = option.text,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (showAnswer) {
                Spacer(modifier = Modifier.width(6.dp))
                when {
                    isCorrectOption && isSelected -> Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "正确",
                        tint = CorrectGreen,
                        modifier = Modifier.size(20.dp),
                    )
                    !isCorrectOption && isSelected -> Icon(
                        Icons.Rounded.Close,
                        contentDescription = "选错",
                        tint = WrongRed,
                        modifier = Modifier.size(20.dp),
                    )
                    isCorrectOption && !isSelected -> Icon(
                        Icons.Rounded.Check,
                        contentDescription = "正确答案",
                        tint = CorrectGreen,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageOptionCard(
    option: DisplayedOption,
    isMulti: Boolean,
    isSelected: Boolean,
    isCorrectOption: Boolean,
    showAnswer: Boolean,
    onSelect: () -> Unit,
    onZoom: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val (containerColor, borderColor, badgeBg, badgeFg) = resolveOptionColors(
        isSelected = isSelected,
        isCorrectOption = isCorrectOption,
        showAnswer = showAnswer,
    )

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isSelected || (showAnswer && isCorrectOption)) 2.dp else 1.dp, borderColor),
        modifier = modifier.clickable(enabled = !showAnswer, onClick = onSelect),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            // White image box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White),
            ) {
                if (!option.image.isNullOrBlank()) {
                    AsyncImage(
                        model = "file:///android_asset/images/${option.image}",
                        contentDescription = "选项 ${option.displayLabel}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                            .padding(4.dp),
                    )
                    IconButton(
                        onClick = { onZoom(option.image) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "放大选项图",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(if (isMulti) RoundedCornerShape(6.dp) else CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.displayLabel,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = option.text.ifBlank { "选项 ${option.displayLabel}" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (showAnswer && isCorrectOption) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "正确",
                        tint = CorrectGreen,
                        modifier = Modifier.size(18.dp),
                    )
                } else if (showAnswer && isSelected && !isCorrectOption) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "错选",
                        tint = WrongRed,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private data class OptionColors(
    val container: Color,
    val border: Color,
    val badgeBg: Color,
    val badgeFg: Color,
)

@Composable
private fun resolveOptionColors(
    isSelected: Boolean,
    isCorrectOption: Boolean,
    showAnswer: Boolean,
): OptionColors {
    val cs = MaterialTheme.colorScheme
    if (!showAnswer) {
        return if (isSelected) {
            OptionColors(
                container = cs.primaryContainer.copy(alpha = 0.65f),
                border = cs.primary,
                badgeBg = cs.primary,
                badgeFg = cs.onPrimary,
            )
        } else {
            OptionColors(
                container = cs.surface,
                border = cs.outlineVariant,
                badgeBg = cs.surfaceVariant,
                badgeFg = cs.onSurfaceVariant,
            )
        }
    }

    return when {
        isCorrectOption && isSelected -> OptionColors(
            container = CorrectGreenBg.copy(alpha = 0.65f),
            border = CorrectGreen,
            badgeBg = CorrectGreen,
            badgeFg = Color.White,
        )
        !isCorrectOption && isSelected -> OptionColors(
            container = WrongRedBg.copy(alpha = 0.7f),
            border = WrongRed,
            badgeBg = WrongRed,
            badgeFg = Color.White,
        )
        isCorrectOption && !isSelected -> OptionColors(
            container = CorrectGreenBg.copy(alpha = 0.35f),
            border = CorrectGreen.copy(alpha = 0.7f),
            badgeBg = CorrectGreen,
            badgeFg = Color.White,
        )
        else -> OptionColors(
            container = cs.surface,
            border = cs.outlineVariant,
            badgeBg = cs.surfaceVariant,
            badgeFg = cs.onSurfaceVariant,
        )
    }
}

@Composable
private fun AnswerFeedbackCard(
    question: Question,
    resolvedOptions: ResolvedQuestionOptions,
    selectedOptions: Set<String>,
    isSubmitted: Boolean,
    onRedo: (() -> Unit)?,
) {
    val scoring = if (isSubmitted) QuizEngine.scoreQuestion(question, selectedOptions) else null
    val displayCorrectAnswer = resolvedOptions.formatLabelsForDisplay(question.answer)
    val displayUserAnswer = if (selectedOptions.isEmpty()) "未选" else resolvedOptions.formatLabelsForDisplay(selectedOptions)
    val (bgColor, accentColor, headline) = when {
        scoring == null -> Triple(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.primary,
            "背题模式 · 参考答案",
        )
        scoring.status == AnswerStatus.CORRECT -> Triple(
            CorrectGreenBg.copy(alpha = 0.75f),
            CorrectGreen,
            "回答正确  +${scoring.points} 分",
        )
        scoring.status == AnswerStatus.PARTIAL -> Triple(
            PartialAmberBg.copy(alpha = 0.85f),
            PartialAmber,
            "少选部分得分  +${scoring.points} / ${scoring.maxPoints} 分",
        )
        scoring.status == AnswerStatus.UNANSWERED -> Triple(
            WrongRedBg.copy(alpha = 0.65f),
            WrongRed,
            "未作答  0 / ${scoring.maxPoints} 分",
        )
        else -> Triple(
            WrongRedBg.copy(alpha = 0.75f),
            WrongRed,
            "回答错误  0 / ${scoring.maxPoints} 分",
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (scoring?.status) {
                        null -> Icons.AutoMirrored.Rounded.MenuBook
                        AnswerStatus.CORRECT -> Icons.Rounded.CheckCircle
                        AnswerStatus.PARTIAL -> Icons.Rounded.WarningAmber
                        AnswerStatus.WRONG, AnswerStatus.UNANSWERED -> Icons.Rounded.ErrorOutline
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = headline,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (onRedo != null && isSubmitted) {
                    OutlinedButton(
                        onClick = onRedo,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(32.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("重做", fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "正确答案：$displayCorrectAnswer",
                    fontWeight = FontWeight.Bold,
                    color = CorrectGreen,
                    fontSize = 14.5.sp,
                )
                if (isSubmitted) {
                    Text(
                        text = "你的作答：$displayUserAnswer",
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.5.sp,
                    )
                }
            }

            if (resolvedOptions.isShuffled) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "选项已打乱 · 原题答案：${question.formattedAnswer}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (question.isMulti) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "评分说明：多选题每题 4 分，全对得 4 分，少选每个正确项得 1 分，错选不得分。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun KnowledgeExplanationCard(
    question: Question,
    resolvedOptions: ResolvedQuestionOptions,
    onOpenTopic: ((String) -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val canJumpTopic = onOpenTopic != null && question.topic.isNotBlank()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = cs.primary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "知识点解析",
                    color = cs.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
            }

            // Topic tag (clickable to jump to topic practice when callback is provided)
            if (question.topic.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cs.primaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
                    modifier = if (canJumpTopic) {
                        Modifier.clickable { onOpenTopic?.invoke(question.topic) }
                    } else {
                        Modifier
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = question.topic,
                            color = cs.onPrimaryContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (canJumpTopic) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "专题练",
                                color = cs.primary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "跳转专题练习",
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // Explanation body
            if (question.explanation.isNotBlank()) {
                if (resolvedOptions.isShuffled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cs.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "选项已乱序（${resolvedOptions.mappingSummary()}），解析中若提及字母对应原题序号。",
                            style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = question.explanation,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 23.sp,
                    ),
                    color = cs.onSurface,
                )
            }

            // Key tip / mnemonic callout
            if (question.keyTip.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cs.secondaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = "考点速记",
                            tint = cs.secondary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "考点速记",
                                color = cs.secondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = question.keyTip,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = cs.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            // Standard / Regulation reference
            if (question.reference.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Gavel,
                        contentDescription = "法规与标准依据",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "依据：${question.reference}",
                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 18.sp),
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
