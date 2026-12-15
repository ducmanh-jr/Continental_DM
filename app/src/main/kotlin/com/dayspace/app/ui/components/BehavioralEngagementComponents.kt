package com.dayspace.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayspace.app.data.audio.FlowSoundMode
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.CompanionMood
import com.dayspace.app.domain.model.DailyMomentChip
import com.dayspace.app.domain.model.DailyMomentumSnapshot
import com.dayspace.app.domain.model.FreshStartPrompt
import com.dayspace.app.domain.model.MemoryFlashback
import com.dayspace.app.domain.model.ResurfacedKnowledge
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.WeeklyWrappedReport
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@Composable
fun DailyMomentumProgressCard(
    snapshot: DailyMomentumSnapshot,
    isEnglish: Boolean,
    onOpenEveningClosure: () -> Unit,
    onOpenWeeklyWrapped: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    val animatedProgress by animateFloatAsState(
        targetValue = (snapshot.progressPercent / 100f).coerceIn(0.15f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "momentumRingProgress"
    )
    val (moodIcon, moodColor, moodLabel) = when (snapshot.mood) {
        CompanionMood.PROUD -> Triple(
            Icons.Filled.EmojiEvents,
            DaySpaceTheme.colors.success,
            if (isEnglish) "Go · Proud" else "Go · Tự hào"
        )
        CompanionMood.FOCUSED -> Triple(
            Icons.Filled.Timer,
            primaryColor,
            if (isEnglish) "Go · Focused" else "Go · Tập trung"
        )
        CompanionMood.ENERGIZED -> Triple(
            Icons.Filled.Bolt,
            DaySpaceTheme.colors.warning,
            if (isEnglish) "Go · Energized" else "Go · Sung sức"
        )
        CompanionMood.NIGHT_CARE -> Triple(
            Icons.Filled.Bedtime,
            primaryColor,
            if (isEnglish) "Go · Evening Care" else "Go · Nhắc nghỉ"
        )
        CompanionMood.GENTLE_NUDGE -> Triple(
            Icons.Filled.AutoAwesome,
            primaryColor,
            if (isEnglish) "Go · Ready" else "Go · Sẵn sàng"
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.85.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 6.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (snapshot.isComplete) moodColor else primaryColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    AnimatedCounterText(
                        value = "${snapshot.progressPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = moodColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = moodIcon,
                                    contentDescription = null,
                                    tint = moodColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = moodLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = moodColor
                                )
                            }
                        }
                        if (snapshot.isOverdrive) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DaySpaceTheme.colors.success.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isEnglish) "Overdrive · Flow" else "Vượt ngưỡng · Flow",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.success,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isEnglish) snapshot.headlineEn else snapshot.headlineVi,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = if (isEnglish) snapshot.zeigarnikCtaEn else snapshot.zeigarnikCtaVi,
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenEveningClosure,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NightsStay,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEnglish) "Close Day 60s" else "Khép ngày 60s",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = onOpenWeeklyWrapped,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEnglish) "Week Story" else "Tổng kết tuần",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TodayMomentsStrip(
    moments: List<DailyMomentChip>,
    isEnglish: Boolean,
    onChipClick: (DailyMomentChip) -> Unit,
    modifier: Modifier = Modifier
) {
    if (moments.isEmpty()) return
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (isEnglish) "Today's Moments (tap to insert)" else "Khoảnh khắc hôm nay (chạm để chèn)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = DaySpaceTheme.colors.textSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            moments.forEach { chip ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .bouncyPress(0.95f)
                        .clickable {
                            performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                            onChipClick(chip)
                        }
                ) {
                    Text(
                        text = chip.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MemoryFlashbackBanner(
    flashback: MemoryFlashback,
    isEnglish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fileExists = remember(flashback.image.localFilePath) {
        flashback.image.localFilePath.isNotBlank() && File(flashback.image.localFilePath).exists()
    }
    if (!fileExists) return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncyPress(0.97f)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DaySpaceSafeImage(
                path = flashback.image.localFilePath,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isEnglish) "Memory Flashback" else "Hồi ức bất ngờ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = if (isEnglish) flashback.captionEn else flashback.captionVi,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EveningClosureRitualSheet(
    tasks: List<TaskEntity>,
    todayMoments: List<DailyMomentChip>,
    existingTodayJournal: DailyJournalEntity?,
    isEnglish: Boolean,
    onToggleTaskDone: (TaskEntity) -> Unit,
    onSaveClosureJournal: (DailyJournalEntity) -> Unit,
    onTriggerCelebration: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val todayKey = remember { LocalDate.now().toString() }

    var step by remember { mutableIntStateOf(0) } // 0: tasks, 1: reflection + rating, 2: tomorrow 3 goals
    var rating by remember(existingTodayJournal?.id) {
        mutableIntStateOf((existingTodayJournal?.rating ?: 4).coerceIn(1, 5))
    }
    var reflectionNote by remember(existingTodayJournal?.id) {
        mutableStateOf(existingTodayJournal?.freeNotes.orEmpty())
    }
    var goal1 by remember(existingTodayJournal?.id) {
        mutableStateOf(existingTodayJournal?.tomorrowGoal1.orEmpty())
    }
    var goal2 by remember(existingTodayJournal?.id) {
        mutableStateOf(existingTodayJournal?.tomorrowGoal2.orEmpty())
    }
    var goal3 by remember(existingTodayJournal?.id) {
        mutableStateOf(existingTodayJournal?.tomorrowGoal3.orEmpty())
    }

    val openTasks = remember(tasks) {
        tasks.filter { it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
            .take(6)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isEnglish) "60s Evening Closure" else "Khép Ngày 60 Giây",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = if (isEnglish) "Step ${step + 1} of 3" else "Bước ${step + 1} / 3",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .width(if (idx == step) 24.dp else 10.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (idx <= step) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.6.dp, color = DaySpaceTheme.colors.divider)

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "eveningClosureStep"
            ) { activeStep ->
                when (activeStep) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isEnglish) "1. Wrap up today's open tasks" else "1. Xác nhận các đầu việc hôm nay",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        if (openTasks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = DaySpaceTheme.colors.success.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = DaySpaceTheme.colors.success
                                    )
                                    Text(
                                        text = if (isEnglish) "All tasks are cleared! Ready to reflect." else "Cậu chủ đã xử lý hết việc mở rồi! Sang bước đúc kết thôi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DaySpaceTheme.colors.textPrimary
                                    )
                                }
                            }
                        } else {
                            openTasks.forEach { task ->
                                val isDone = task.status == TaskStatus.DONE.name
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = DaySpaceTheme.colors.surfaceSubtle,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                                            onToggleTaskDone(task)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isDone) DaySpaceTheme.colors.success else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DaySpaceTheme.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (isEnglish) "2. Rate today & capture 1 line" else "2. Chấm điểm hôm nay & 1 dòng đúc kết",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            (1..5).forEach { star ->
                                IconButton(onClick = {
                                    performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                                    rating = star
                                }) {
                                    Icon(
                                        imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarOutline,
                                        contentDescription = null,
                                        tint = if (star <= rating) DaySpaceTheme.colors.folderAmber else DaySpaceTheme.colors.textSecondary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                        TodayMomentsStrip(
                            moments = todayMoments,
                            isEnglish = isEnglish,
                            onChipClick = { chip ->
                                reflectionNote = if (reflectionNote.isBlank()) {
                                    chip.insertText
                                } else {
                                    "$reflectionNote\n${chip.insertText}"
                                }
                            }
                        )
                        OutlinedTextField(
                            value = reflectionNote,
                            onValueChange = { reflectionNote = it },
                            label = { Text(if (isEnglish) "One key takeaway today" else "Một điều đáng nhớ hôm nay") },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isEnglish) "3. Lock in 3 priorities for tomorrow" else "3. Chốt 3 mục tiêu cho sáng mai",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        OutlinedTextField(
                            value = goal1,
                            onValueChange = { goal1 = it },
                            label = { Text(if (isEnglish) "Priority #1" else "Mục tiêu #1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = goal2,
                            onValueChange = { goal2 = it },
                            label = { Text(if (isEnglish) "Priority #2" else "Mục tiêu #2") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = goal3,
                            onValueChange = { goal3 = it },
                            label = { Text(if (isEnglish) "Priority #3" else "Mục tiêu #3") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        if (step > 0) step -= 1 else onDismiss()
                    }
                ) {
                    Text(
                        if (step > 0) {
                            if (isEnglish) "Back" else "Quay lại"
                        } else {
                            if (isEnglish) "Later" else "Để sau"
                        }
                    )
                }
                Button(
                    onClick = {
                        if (step < 2) {
                            performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                            step += 1
                        } else {
                            val base = existingTodayJournal ?: DailyJournalEntity(dateKey = todayKey)
                            onSaveClosureJournal(
                                base.copy(
                                    dateKey = todayKey,
                                    freeNotes = reflectionNote.trim(),
                                    tomorrowGoal1 = goal1.trim(),
                                    tomorrowGoal2 = goal2.trim(),
                                    tomorrowGoal3 = goal3.trim(),
                                    rating = rating
                                )
                            )
                            scope.launch { playCelebrationHaptic(haptic) }
                            onTriggerCelebration()
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        when {
                            step < 2 -> if (isEnglish) "Next" else "Tiếp theo"
                            else -> if (isEnglish) "Close Day" else "Khép ngày viên mãn"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyWrappedStoryDialog(
    report: WeeklyWrappedReport,
    isEnglish: Boolean,
    onNavigatePlans: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageCount = 5
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Story progress bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(pageCount) { idx ->
                        val active = idx <= pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "CONTINENTAL WEEKLY WRAPPED" else "TỔNG KẾT TUẦN · CONTINENTAL",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = DaySpaceTheme.colors.textPrimary
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (page) {
                            0 -> WrappedCardContainer {
                                WrappedIconBadge(Icons.Filled.Bolt)
                                Text(
                                    text = if (isEnglish) "Your 7-Day Momentum" else "Nhịp Độ 7 Ngày Qua",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    WrappedMetricBlock(
                                        value = "${report.tasksCompleted}",
                                        label = if (isEnglish) "Tasks" else "Việc xong"
                                    )
                                    WrappedMetricBlock(
                                        value = "${report.totalFocusMinutes}m",
                                        label = "Deep Work"
                                    )
                                    WrappedMetricBlock(
                                        value = "${report.habitCheckIns}",
                                        label = if (isEnglish) "Habits" else "Thói quen"
                                    )
                                }
                            }

                            1 -> WrappedCardContainer {
                                WrappedIconBadge(Icons.Filled.EmojiEvents)
                                Text(
                                    text = if (isEnglish) "YOUR WEEKLY ARCHETYPE" else "BẢN SẮC TUẦN NÀY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (isEnglish) report.archetypeTitleEn else report.archetypeTitleVi,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = DaySpaceTheme.colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isEnglish) report.archetypeTaglineEn else report.archetypeTaglineVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }

                            2 -> WrappedCardContainer {
                                WrappedIconBadge(Icons.Filled.LocalFireDepartment)
                                Text(
                                    text = if (isEnglish) "Discipline Anchor" else "Điểm Tựa Kỷ Luật",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (report.topHabitTitle.isNotBlank()) report.topHabitTitle
                                    else if (isEnglish) "Ready to build your first streak"
                                    else "Sẵn sàng xây chuỗi thói quen đầu tiên",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isEnglish) "${report.topHabitStreak}-day active streak" else "Chuỗi ${report.topHabitStreak} ngày bền bỉ",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                            }

                            3 -> WrappedCardContainer {
                                val hasPhoto = remember(report.highlightPhotoPath) {
                                    !report.highlightPhotoPath.isNullOrBlank() &&
                                        File(report.highlightPhotoPath).exists()
                                }
                                if (hasPhoto) {
                                    DaySpaceSafeImage(
                                        path = report.highlightPhotoPath.orEmpty(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                    )
                                } else {
                                    WrappedIconBadge(Icons.Filled.PhotoLibrary)
                                }
                                Text(
                                    text = if (isEnglish) "Memories & Reflection" else "Ký Ức & Suy Ngẫm",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (isEnglish) {
                                        "${report.journalsCount} journal entries · ${report.photosCount} new photos"
                                    } else {
                                        "${report.journalsCount} trang nhật ký · ${report.photosCount} ảnh lưu giữ"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }

                            else -> WrappedCardContainer {
                                WrappedIconBadge(Icons.Filled.SelfImprovement)
                                Text(
                                    text = if (isEnglish) "Note from Butler Go" else "Lời Nhắn Từ Quản Gia Go",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (isEnglish) report.butlerNoteEn else report.butlerNoteVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onNavigatePlans()
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(if (isEnglish) "Plan Next Week" else "Lập Kế Hoạch Tuần Mới")
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = pagerState.currentPage > 0,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    ) {
                        Text(if (isEnglish) "Previous" else "Trước")
                    }
                    Text(
                        text = "${pagerState.currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                    Button(
                        onClick = {
                            performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                            if (pagerState.currentPage < pageCount - 1) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            } else {
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            if (pagerState.currentPage < pageCount - 1) {
                                if (isEnglish) "Next" else "Tiếp"
                            } else {
                                if (isEnglish) "Done" else "Xong"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrappedCardContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(26.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun WrappedIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun WrappedMetricBlock(
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DaySpaceTheme.colors.textSecondary
        )
    }
}

@Composable
fun ResurfacedKnowledgeCard(
    item: ResurfacedKnowledge,
    isEnglish: Boolean,
    onAcknowledge: () -> Unit,
    onDismissItem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .fillMaxWidth()
            .border(0.8.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isEnglish) item.sourceLabelEn else item.sourceLabelVi,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
                Text(
                    text = if (isEnglish) "${item.daysAgo}d ago" else "${item.daysAgo} ngày trước",
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.excerpt,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismissItem) {
                    Text(
                        text = if (isEnglish) "Later" else "Để sau",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = {
                        performLayeredHaptic(haptic, HapticTier.CELEBRATION_BURST)
                        onAcknowledge()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isEnglish) "Still resonates" else "Vẫn rất thấm",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun FreshStartBanner(
    prompt: FreshStartPrompt,
    isEnglish: Boolean,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    if (compact) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = modifier
                .border(0.9.dp, primaryColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onAction)
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = if (isEnglish) prompt.badgeEn else prompt.badgeVi,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1
                    )
                    Text(
                        text = if (isEnglish) prompt.ctaEn else prompt.ctaVi,
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isEnglish) "Dismiss" else "Đóng",
                        tint = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = primaryColor.copy(alpha = 0.09f),
        modifier = modifier
            .fillMaxWidth()
            .border(0.9.dp, primaryColor.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isEnglish) prompt.badgeEn else prompt.badgeVi,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Text(
                    text = if (isEnglish) prompt.titleEn else prompt.titleVi,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
            }
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isEnglish) prompt.ctaEn else prompt.ctaVi,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = if (isEnglish) "Dismiss" else "Đóng",
                    tint = DaySpaceTheme.colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun FlowEntryDialog(
    initialTitle: String,
    isEnglish: Boolean,
    onStartSession: (title: String, minutes: Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialMinutes: Int = 25,
    selectedSoundMode: FlowSoundMode = FlowSoundMode.OFF,
    soundVolume: Float = 0.7f,
    onSelectSoundMode: (FlowSoundMode) -> Unit = {},
    onChangeSoundVolume: (Float) -> Unit = {},
    onStartWithReward: ((title: String, minutes: Int, rewardNote: String) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    var sessionTitle by remember(initialTitle) {
        mutableStateOf(initialTitle.ifBlank { if (isEnglish) "Deep Focus" else "Tập trung sâu" })
    }
    var selectedMinutes by remember(initialMinutes) {
        mutableIntStateOf(if (initialMinutes in listOf(10, 25, 50)) initialMinutes else 25)
    }
    var temptationReward by remember { mutableStateOf("") }
    var isBreathingPhase by remember { mutableStateOf(false) }
    var breathSecondsLeft by remember { mutableIntStateOf(6) }
    var breathScaleTarget by remember { mutableFloatStateOf(0.75f) }

    val animatedBreathScale by animateFloatAsState(
        targetValue = breathScaleTarget,
        animationSpec = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
        label = "flowBreathScale"
    )

    val launchNow: () -> Unit = {
        val cleanTitle = sessionTitle.trim().ifBlank { if (isEnglish) "Deep Focus" else "Tập trung sâu" }
        val rewardHandler = onStartWithReward
        if (rewardHandler != null) {
            rewardHandler(cleanTitle, selectedMinutes, temptationReward.trim())
        } else {
            onStartSession(cleanTitle, selectedMinutes)
        }
    }

    LaunchedEffect(isBreathingPhase) {
        if (!isBreathingPhase) return@LaunchedEffect
        for (sec in 6 downTo 1) {
            breathSecondsLeft = sec
            breathScaleTarget = if (sec > 3) 1.18f else 0.72f
            if (sec == 6 || sec == 3) {
                performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
            }
            delay(1000L)
        }
        performLayeredHaptic(haptic, HapticTier.MEDIUM_HABIT)
        launchNow()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 14.dp,
            modifier = modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 18.dp)
                .border(0.8.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(26.dp))
        ) {
            if (isBreathingPhase) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = if (breathSecondsLeft > 3) {
                            if (isEnglish) "Breathe in slowly..." else "Hít sâu chậm rãi..."
                        } else {
                            if (isEnglish) "Breathe out gently..." else "Thở ra nhẹ nhàng..."
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .graphicsLayer {
                                    scaleX = animatedBreathScale
                                    scaleY = animatedBreathScale
                                }
                                .clip(CircleShape)
                                .background(primaryColor.copy(alpha = 0.16f))
                                .border(2.dp, primaryColor.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${breathSecondsLeft}s",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryColor
                            )
                        }
                    }
                    Text(
                        text = "${sessionTitle.trim().ifBlank { "Deep Focus" }} · ${selectedMinutes}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = launchNow) {
                        Text(if (isEnglish) "Skip breath & start" else "Bỏ qua & vào ngay")
                    }
                }
            } else {
                val presets = listOf(
                    Triple(
                        10,
                        if (isEnglish) "10m Gentle" else "10p Nhẹ nhàng",
                        if (isEnglish) "Low friction start" else "Chống trì hoãn"
                    ),
                    Triple(
                        25,
                        if (isEnglish) "25m Focus" else "25p Chuẩn",
                        if (isEnglish) "Pomodoro Flow" else "Nhịp Flow cân bằng"
                    ),
                    Triple(
                        50,
                        if (isEnglish) "50m Deep" else "50p Sâu",
                        if (isEnglish) "Immersion block" else "Đắm chìm hoàn toàn"
                    )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Spa,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isEnglish) "Enter Flow State" else "Vào trạng thái Flow",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedTextField(
                        value = sessionTitle,
                        onValueChange = { sessionTitle = it },
                        label = { Text(if (isEnglish) "Single focus target" else "Mục tiêu duy nhất lúc này") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (mins, label, sub) ->
                            val selected = selectedMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) primaryColor.copy(alpha = 0.13f) else DaySpaceTheme.colors.surfaceSubtle,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 1.4.dp else 0.8.dp,
                                        color = if (selected) primaryColor else DaySpaceTheme.colors.divider,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                                        selectedMinutes = mins
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) primaryColor else DaySpaceTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = DaySpaceTheme.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isEnglish) "Ambient soundscape" else "Âm thanh kích hoạt Flow",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowSoundMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedSoundMode == mode,
                                onClick = { onSelectSoundMode(mode) },
                                label = { Text(if (isEnglish) mode.labelEn else mode.labelVi, fontSize = 12.sp) }
                            )
                        }
                    }
                    if (selectedSoundMode != FlowSoundMode.OFF) {
                        Slider(
                            value = soundVolume.coerceIn(0.1f, 1f),
                            onValueChange = onChangeSoundVolume,
                            valueRange = 0.1f..1f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = temptationReward,
                        onValueChange = { temptationReward = it },
                        label = {
                            Text(
                                if (isEnglish) "Temptation bundle (reward after)" else "Tự thưởng sau phiên (Temptation Bundling)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val rewardChips = if (isEnglish) {
                            listOf("Coffee break", "15m music", "5m eye rest")
                        } else {
                            listOf("Uống cà phê", "15p nghe nhạc", "Nghỉ mắt 5p")
                        }
                        rewardChips.forEach { chip ->
                            FilterChip(
                                selected = temptationReward == chip,
                                onClick = { temptationReward = if (temptationReward == chip) "" else chip },
                                label = { Text(chip, fontSize = 12.sp) }
                            )
                        }
                    }

                    Button(
                        onClick = { isBreathingPhase = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEnglish) "6s Mindful Breath & Start" else "Hít thở 6 giây & Bắt đầu",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = launchNow) {
                            Text(if (isEnglish) "Start immediately" else "Bắt đầu ngay")
                        }
                    }
                }
            }
        }
    }
}
