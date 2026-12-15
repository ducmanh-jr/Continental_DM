package com.dayspace.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    val baseEmptyColor = DaySpaceTheme.colors.surfaceSubtle
    val weeks = remember(summary.days) { summary.days.chunked(7) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = modifier
            .fillMaxWidth()
            .border(0.9.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = primaryColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isEnglish) "Now ${summary.currentChain}d" else "Chuỗi ${summary.currentChain}n",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DaySpaceTheme.colors.folderAmber.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (isEnglish) "Best ${summary.bestChain}d" else "Đỉnh ${summary.bestChain}n",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.folderAmber,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 12 columns (weeks) x 7 rows (days)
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
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cellColor)
                            )
                        }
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
    modifier: Modifier = Modifier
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

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.09f),
        modifier = modifier
            .border(0.85.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenCompass)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isEnglish) "Mood Compass" else "La Bàn Cảm Xúc",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1
                )
            }
            Text(
                text = if (word != null) {
                    if (isEnglish) "Today: ${word.labelEn}" else "Hôm nay: ${word.labelVi}"
                } else {
                    if (isEnglish) "Name it to tame it (16 states)" else "Gọi tên cảm xúc (16 sắc thái)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (word != null) accent else DaySpaceTheme.colors.textSecondary,
                maxLines = 2
            )
        }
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
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .border(0.8.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MoodQuadrant.entries.forEach { quadrant ->
                        val qColor = quadrantTint(quadrant)
                        val words = remember(quadrant) {
                            ApexBehavioralEngine.moodCompassWords.filter { it.quadrant == quadrant }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = qColor.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.8.dp, qColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isEnglish) quadrant.labelEn else quadrant.labelVi,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = qColor
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    words.forEach { w ->
                                        val active = selectedWord?.id == w.id
                                        FilterChip(
                                            selected = active,
                                            onClick = {
                                                performLayeredHaptic(haptic, HapticTier.MEDIUM_HABIT)
                                                selectedWord = w
                                                onSelectEmotion(w)
                                            },
                                            label = { Text(if (isEnglish) w.labelEn else w.labelVi) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    selectedWord?.let { activeWord ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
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
                                    color = MaterialTheme.colorScheme.primary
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
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    val accent = if (activePact != null) amberColor else primaryColor

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.09f),
        modifier = modifier
            .border(0.85.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPactDialog)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Gavel,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isEnglish) "Ulysses Pact" else "Khế Ước Cam Kết",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary,
                    maxLines = 1
                )
            }
            if (activePact != null) {
                Text(
                    text = if (isEnglish) {
                        "${activePact.type.titleEn}: $progressCount/${activePact.type.targetCount}"
                    } else {
                        "${activePact.type.titleVi}: $progressCount/${activePact.type.targetCount}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 2
                )
            } else {
                Text(
                    text = if (isEnglish) {
                        "Stake XP · Double return ($totalXp XP)"
                    } else {
                        "Cược XP cam kết · Thưởng x2 ($totalXp XP)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    maxLines = 2
                )
            }
        }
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
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .border(0.8.dp, DaySpaceTheme.colors.divider, RoundedCornerShape(26.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activePact != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = amberColor.copy(alpha = 0.11f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, amberColor.copy(alpha = 0.40f), RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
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
                        UlyssesPactType.entries.forEach { pactType ->
                            val isSelected = selectedType == pactType
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) primaryColor.copy(alpha = 0.11f) else DaySpaceTheme.colors.surfaceSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (isSelected) 1.3.dp else 0.8.dp,
                                        color = if (isSelected) primaryColor else DaySpaceTheme.colors.divider,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedType = pactType }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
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
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(50, 100, 150).forEach { xp ->
                                FilterChip(
                                    selected = stakeAmount == xp,
                                    onClick = { stakeAmount = xp },
                                    label = { Text("${xp} XP → x2") }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                performLayeredHaptic(haptic, HapticTier.CELEBRATION_BURST)
                                onCreatePact(selectedType, stakeAmount)
                            },
                            shape = RoundedCornerShape(14.dp),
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
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = amberColor.copy(alpha = 0.11f),
        modifier = modifier
            .fillMaxWidth()
            .border(0.9.dp, amberColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(amberColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = amberColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) state.titleEn else state.titleVi,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = if (isEnglish) state.messageEn else state.messageVi,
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
                    onClick = onStartMicroRecovery,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SelfImprovement,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isEnglish) "10m Gentle Restart" else "Tái khởi 10 phút",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onClaimRecovery,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+${state.bonusXp} XP")
                }
            }
        }
    }
}
