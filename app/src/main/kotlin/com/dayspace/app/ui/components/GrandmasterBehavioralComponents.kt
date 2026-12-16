package com.dayspace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayspace.app.domain.model.ApexBehavioralEngine
import com.dayspace.app.domain.model.EmotionWord
import com.dayspace.app.domain.model.LifeHeatmapSummary
import com.dayspace.app.domain.model.MoodCheckInEntry
import com.dayspace.app.domain.model.MoodQuadrant
import com.dayspace.app.domain.model.PhoenixRecoveryState
import com.dayspace.app.domain.model.UlyssesPact
import com.dayspace.app.domain.model.UlyssesPactStatus
import com.dayspace.app.domain.model.UlyssesPactType
import com.dayspace.app.ui.theme.DaySpaceTheme

@Composable
fun LifeHeatmapCard(
    summary: LifeHeatmapSummary,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    val baseEmptyColor = DaySpaceTheme.colors.surfaceSubtle
    val weeks = remember(summary.days) { summary.days.chunked(7) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnglish) "84-Day Life Matrix" else "Lưới Kỷ Luật 84 Ngày",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Text(
                    text = if (isEnglish) {
                        "${summary.activeDaysCount}/84 active days · Seinfeld Chain"
                    } else {
                        "${summary.activeDaysCount}/84 ngày có dấu ấn · Chuỗi Seinfeld"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Now ${summary.currentChain}d" else "Chuỗi ${summary.currentChain}n",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Text(
                    text = if (isEnglish) "Best ${summary.bestChain}d" else "Đỉnh ${summary.bestChain}n",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = amberColor
                )
            }
        }

        // 12 columns (weeks) x 7 rows (days) popping crisply off clean canvas
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weeks.forEach { weekCol ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekCol.forEach { day ->
                        val cellColor = when (day.intensity) {
                            0 -> baseEmptyColor
                            1 -> primaryColor.copy(alpha = 0.25f)
                            2 -> primaryColor.copy(alpha = 0.48f)
                            3 -> primaryColor.copy(alpha = 0.74f)
                            else -> primaryColor
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(13.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cellColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MoodCompassCard(
    todayMood: MoodCheckInEntry?,
    isEnglish: Boolean,
    onOpenCompass: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp
) {
    val word = remember(todayMood?.emotionId) {
        todayMood?.let { ApexBehavioralEngine.findEmotionWord(it.emotionId) }
    }
    val accent = when (todayMood?.quadrant) {
        MoodQuadrant.HIGH_PLEASANT -> DaySpaceTheme.colors.success
        MoodQuadrant.LOW_PLEASANT -> MaterialTheme.colorScheme.primary
        MoodQuadrant.HIGH_UNPLEASANT -> DaySpaceTheme.colors.warning
        MoodQuadrant.LOW_UNPLEASANT, null -> MaterialTheme.colorScheme.tertiary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.985f)
            .clickable(onClick = onOpenCompass)
            .padding(horizontal = horizontalPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Explore,
            contentDescription = null,
            tint = if (word != null) accent else DaySpaceTheme.colors.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isEnglish) "Mood Compass" else "La Bàn Cảm Xúc",
                style = MaterialTheme.typography.bodyLarge,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = if (word != null) {
                    if (isEnglish) "Checked in today · ${word.labelEn}" else "Đã định danh hôm nay · ${word.labelVi}"
                } else {
                    if (isEnglish) "Name feelings precisely across 16 states" else "Gọi tên cảm xúc tinh tế qua 16 sắc thái"
                },
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (word != null) {
            Text(
                text = if (isEnglish) word.labelEn else word.labelVi,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodCompassDialog(
    recentLogs: List<MoodCheckInEntry>,
    isEnglish: Boolean,
    onSelectEmotion: (EmotionWord) -> Unit,
    onStartSuggestedFocus: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    var selectedWord by remember(recentLogs.lastOrNull()?.id) {
        mutableStateOf(recentLogs.lastOrNull()?.let { ApexBehavioralEngine.findEmotionWord(it.emotionId) })
    }

    fun quadrantTint(q: MoodQuadrant): Color = when (q) {
        MoodQuadrant.HIGH_PLEASANT -> Color(0xFF10B981)
        MoodQuadrant.LOW_PLEASANT -> Color(0xFF0F6CBD)
        MoodQuadrant.HIGH_UNPLEASANT -> Color(0xFFF59E0B)
        MoodQuadrant.LOW_UNPLEASANT -> Color(0xFF8B5CF6)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Affect Labeling Compass" else "La Bàn Định Danh Cảm Xúc",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEnglish) "Putting exact words on feelings calms the brain" else "Gọi đúng tên cảm xúc giúp làm dịu phản ứng căng thẳng tức thì",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 500.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MoodQuadrant.entries.forEachIndexed { qIdx, quadrant ->
                        val qColor = quadrantTint(quadrant)
                        val words = remember(quadrant) {
                            ApexBehavioralEngine.moodCompassWords.filter { it.quadrant == quadrant }
                        }
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(qColor)
                                )
                                Text(
                                    text = if (isEnglish) quadrant.labelEn else quadrant.labelVi,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                words.forEach { w ->
                                    val active = selectedWord?.id == w.id
                                    Text(
                                        text = if (isEnglish) w.labelEn else w.labelVi,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color.White else DaySpaceTheme.colors.textPrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (active) qColor else MaterialTheme.colorScheme.surface)
                                            .border(
                                                width = if (active) 0.dp else 0.75.dp,
                                                color = if (active) Color.Transparent else DaySpaceTheme.colors.divider,
                                                shape = RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                performLayeredHaptic(haptic, HapticTier.MEDIUM_HABIT)
                                                selectedWord = w
                                                onSelectEmotion(w)
                                            }
                                            .padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        if (qIdx < MoodQuadrant.entries.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                        }
                    }

                    selectedWord?.let { activeWord ->
                        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(primaryColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) {
                                        "Selected: ${activeWord.labelEn}"
                                    } else {
                                        "Đã định danh: ${activeWord.labelVi}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )
                                Text(
                                    text = if (isEnglish) activeWord.regulationTipEn else activeWord.regulationTipVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onStartSuggestedFocus(activeWord.suggestedFocusMinutes)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (isEnglish) {
                                            "Start ${activeWord.suggestedFocusMinutes}m Calibrating Flow"
                                        } else {
                                            "Chạy nhịp Flow điều tiết · ${activeWord.suggestedFocusMinutes} phút"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UlyssesPactCard(
    activePact: UlyssesPact?,
    progressCount: Int,
    totalXp: Int,
    isEnglish: Boolean,
    onOpenPactDialog: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp
) {
    val amberColor = DaySpaceTheme.colors.folderAmber
    val accent = if (activePact != null) amberColor else DaySpaceTheme.colors.textSecondary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.985f)
            .clickable(onClick = onOpenPactDialog)
            .padding(horizontal = horizontalPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Gavel,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isEnglish) "Ulysses Pact" else "Khế Ước Cam Kết",
                style = MaterialTheme.typography.bodyLarge,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = if (activePact != null) {
                    if (isEnglish) activePact.type.titleEn else activePact.type.titleVi
                } else {
                    if (isEnglish) "Stake XP for double return ($totalXp XP)" else "Cược XP cam kết · Thưởng x2 ($totalXp XP)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (activePact != null) {
            Text(
                text = "$progressCount/${activePact.type.targetCount}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = amberColor,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun UlyssesPactDialog(
    pacts: List<UlyssesPact>,
    activeProgress: Int,
    totalXp: Int,
    isEnglish: Boolean,
    onCreatePact: (UlyssesPactType, Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    val activePact = pacts.firstOrNull { it.status == UlyssesPactStatus.ACTIVE }
    var selectedType by remember { mutableStateOf(UlyssesPactType.STREAK_3D) }
    var stakeAmount by remember { mutableIntStateOf(50) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEnglish) "Ulysses Pre-Commitment" else "Khế Ước Cam Kết (Ulysses Pact)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEnglish) "Put skin in the game · Available: $totalXp XP" else "Đặt cược kỷ luật · Vốn hiện có: $totalXp XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 490.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activePact != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(amberColor)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) "Active Contract · +${activePact.rewardXp} XP at stake" else "Khế Ước Đang Hiệu Lực · Thưởng +${activePact.rewardXp} XP",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = amberColor
                                )
                                Text(
                                    text = if (isEnglish) activePact.type.titleEn else activePact.type.titleVi,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (isEnglish) activePact.type.descEn else activePact.type.descVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                                LinearProgressIndicator(
                                    progress = { (activeProgress.toFloat() / activePact.type.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    color = amberColor,
                                    trackColor = DaySpaceTheme.colors.divider,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                                Text(
                                    text = if (isEnglish) {
                                        "Progress: $activeProgress/${activePact.type.targetCount} · Ends ${activePact.endDateKey}"
                                    } else {
                                        "Tiến độ: $activeProgress/${activePact.type.targetCount} · Hạn chót ${activePact.endDateKey}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (isEnglish) "Choose a 4-day challenge" else "Chọn thử thách 4 ngày",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            UlyssesPactType.entries.forEachIndexed { idx, pactType ->
                                val isSelected = selectedType == pactType
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedType = pactType }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) primaryColor else DaySpaceTheme.colors.textSecondary.copy(alpha = 0.55f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isEnglish) pactType.titleEn else pactType.titleVi,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) primaryColor else DaySpaceTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = if (isEnglish) pactType.descEn else pactType.descVi,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                }
                                if (idx < UlyssesPactType.entries.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(50, 100, 150).forEach { xp ->
                                val selected = stakeAmount == xp
                                Text(
                                    text = "$xp XP → x2",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primaryColor else DaySpaceTheme.colors.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) primaryColor.copy(alpha = 0.11f) else Color.Transparent)
                                        .clickable { stakeAmount = xp }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                performLayeredHaptic(haptic, HapticTier.CELEBRATION_BURST)
                                onCreatePact(selectedType, stakeAmount)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isEnglish) {
                                    "Sign Pact (Stake $stakeAmount XP · Win ${stakeAmount * 2} XP)"
                                } else {
                                    "Ký Khế Ước (Cược $stakeAmount XP · Thắng ${stakeAmount * 2} XP)"
                                }
                            )
                        }
                    }

                    val history = pacts.filter { it.status != UlyssesPactStatus.ACTIVE }.asReversed().take(5)
                    if (history.isNotEmpty()) {
                        HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                        Text(
                            text = if (isEnglish) "Past Pacts" else "Lịch sử Khế ước",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        history.forEach { old ->
                            val won = old.status == UlyssesPactStatus.WON
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEnglish) old.type.titleEn else old.type.titleVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (won) "+${old.rewardXp} XP" else "-${old.stakeXp} XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (won) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhoenixRecoveryBanner(
    state: PhoenixRecoveryState,
    isEnglish: Boolean,
    onStartMicroRecovery: () -> Unit,
    onClaimRecovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(amberColor)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = null,
                    tint = amberColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isEnglish) state.titleEn else state.titleVi,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary
                )
            }
            Text(
                text = if (isEnglish) state.messageEn else state.messageVi,
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClaimRecovery) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = amberColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "+${state.bonusXp} XP",
                        fontWeight = FontWeight.Bold,
                        color = amberColor
                    )
                }
                TextButton(onClick = onStartMicroRecovery) {
                    Icon(
                        imageVector = Icons.Filled.SelfImprovement,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isEnglish) "10m Gentle Restart" else "Tái khởi 10 phút",
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

