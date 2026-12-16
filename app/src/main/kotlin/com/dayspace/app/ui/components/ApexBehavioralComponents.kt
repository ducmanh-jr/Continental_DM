package com.dayspace.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dayspace.app.domain.model.ApexBehavioralEngine
import com.dayspace.app.domain.model.CharacterProfileSnapshot
import com.dayspace.app.domain.model.DailyQuestItem
import com.dayspace.app.domain.model.MorningReadinessSnapshot
import com.dayspace.app.domain.model.MysteryChestReward
import com.dayspace.app.domain.model.MysteryRewardType
import com.dayspace.app.domain.model.ReadinessZone
import com.dayspace.app.domain.model.RpgAttribute
import com.dayspace.app.domain.model.SanctuaryBloom
import com.dayspace.app.domain.model.SanctuarySpecies
import com.dayspace.app.domain.model.TimeCapsuleEntry
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MorningReadinessCard(
    snapshot: MorningReadinessSnapshot,
    isEnglish: Boolean,
    onStartSuggestedFocus: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedEnergy: Int? = null,
    onSelectMorningEnergy: (Int) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val zoneColor = when (snapshot.zone) {
        ReadinessZone.PEAK -> DaySpaceTheme.colors.success
        ReadinessZone.STEADY -> primaryColor
        ReadinessZone.RESTORE -> DaySpaceTheme.colors.warning
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Editorial hero score + vertical hairline + readiness verdict
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${snapshot.score}",
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = zoneColor
                )
                Text(
                    text = "/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary,
                    modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(DaySpaceTheme.colors.divider)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isEnglish) "Readiness · ${snapshot.titleEn}" else "Phong độ · ${snapshot.titleVi}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = zoneColor
                )
                Text(
                    text = if (isEnglish) snapshot.adviceEn else snapshot.adviceVi,
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textPrimary
                )
            }
        }

        // Minimal 3-tab underline strip for 3-second energy check-in
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                val energyChoices = listOf(
                    Triple(1, Icons.Filled.Bolt, if (isEnglish) "High" else "Tràn đầy"),
                    Triple(0, Icons.Filled.BatteryChargingFull, if (isEnglish) "Steady" else "Bình ổn"),
                    Triple(-1, Icons.Filled.Bedtime, if (isEnglish) "Low" else "Hơi mệt")
                )
                energyChoices.forEach { (value, icon, label) ->
                    val chosen = selectedEnergy == value
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                performLayeredHaptic(haptic, HapticTier.LIGHT_TICK)
                                onSelectMorningEnergy(value)
                            }
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (chosen) zoneColor else DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                                color = if (chosen) zoneColor else DaySpaceTheme.colors.textSecondary,
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(2.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(if (chosen) zoneColor else Color.Transparent)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
        }

        val factors = if (isEnglish) snapshot.factorsEn else snapshot.factorsVi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = factors.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
            TextButton(onClick = { onStartSuggestedFocus(snapshot.suggestedFocusMinutes) }) {
                Text(
                    text = if (isEnglish) {
                        "Flow ${snapshot.suggestedFocusMinutes}m"
                    } else {
                        "Nhịp ${snapshot.suggestedFocusMinutes}p"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun DailyQuestChestCard(
    quests: List<DailyQuestItem>,
    chestClaimedToday: Boolean,
    lastReward: MysteryChestReward?,
    isEnglish: Boolean,
    onClaimChest: () -> Unit,
    modifier: Modifier = Modifier,
    todayKey: String = ""
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val completedCount = quests.count { it.completed }
    val allDone = quests.isNotEmpty() && completedCount == quests.size
    val canClaim = allDone && !chestClaimedToday
    val canReviewTodayReward = chestClaimedToday && lastReward != null && (todayKey.isBlank() || lastReward.dateKey == todayKey)
    var showRewardDialog by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "chestPulse")
    val chestScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (canClaim) 1.09f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "chestScaleAnim"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnglish) "Daily Quest Trio ($completedCount/${quests.size})" else "Bộ 3 Nhiệm Vụ Ngày ($completedCount/${quests.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Text(
                    text = if (chestClaimedToday) {
                        if (isEnglish) "Mystery Chest claimed today" else "Đã mở Rương Bí Ẩn hôm nay"
                    } else if (allDone) {
                        if (isEnglish) "Tap the glowing chest to unlock!" else "Chạm vào rương để nhận quà bất ngờ!"
                    } else {
                        if (isEnglish) "Complete all 3 to unlock Mystery Chest" else "Xong cả 3 nhiệm vụ để mở Rương Bí Ẩn"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canClaim) primaryColor else DaySpaceTheme.colors.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = chestScale
                        scaleY = chestScale
                    }
                    .clip(CircleShape)
                    .background(
                        when {
                            chestClaimedToday -> DaySpaceTheme.colors.success.copy(alpha = 0.14f)
                            canClaim -> primaryColor
                            else -> DaySpaceTheme.colors.surfaceSubtle
                        }
                    )
                    .clickable(enabled = canClaim || canReviewTodayReward) {
                        if (canClaim) {
                            performLayeredHaptic(haptic, HapticTier.CELEBRATION_BURST)
                            onClaimChest()
                        }
                        showRewardDialog = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = null,
                    tint = when {
                        chestClaimedToday -> DaySpaceTheme.colors.success
                        canClaim -> MaterialTheme.colorScheme.onPrimary
                        else -> DaySpaceTheme.colors.textSecondary
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quests.forEach { quest ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (quest.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (quest.completed) DaySpaceTheme.colors.success else DaySpaceTheme.colors.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (isEnglish) quest.titleEn else quest.titleVi,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (quest.completed) DaySpaceTheme.colors.textSecondary else DaySpaceTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "+${quest.xpReward} XP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (quest.completed) DaySpaceTheme.colors.success else primaryColor
                    )
                }
            }
        }
    }

    if (showRewardDialog && lastReward != null) {
        MysteryChestRevealDialog(
            reward = lastReward,
            isEnglish = isEnglish,
            onDismiss = { showRewardDialog = false }
        )
    }
}

@Composable
private fun MysteryChestRevealDialog(
    reward: MysteryChestReward,
    isEnglish: Boolean,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    val rewardIcon = when (reward.type) {
        MysteryRewardType.BONUS_SHIELD -> Icons.Filled.Shield
        MysteryRewardType.DOUBLE_XP -> Icons.Filled.AutoAwesome
        MysteryRewardType.SANCTUARY_SEED -> Icons.Filled.Spa
        MysteryRewardType.RARE_WISDOM -> Icons.Filled.MailOutline
    }
    val shakeRot = remember { Animatable(0f) }
    val burstRadius = remember { Animatable(0f) }
    val flipScale = remember { Animatable(0.75f) }

    LaunchedEffect(reward.dateKey) {
        shakeRot.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 380
                -10f at 70
                10f at 140
                -7f at 220
                6f at 300
                0f at 380
            }
        )
        playCelebrationHaptic(haptic)
        burstRadius.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        flipScale.animateTo(1f, DaySpaceMotionSpecs.BouncySpring)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    rotationZ = shakeRot.value
                    scaleX = flipScale.value
                    scaleY = flipScale.value
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = burstRadius.value
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rayCount = 12
                        for (i in 0 until rayCount) {
                            val angle = (i * (2.0 * PI / rayCount))
                            val startR = 16.dp.toPx()
                            val endR = startR + (24.dp.toPx() * p)
                            drawLine(
                                color = amberColor.copy(alpha = 0.55f * p),
                                start = Offset(cx + (startR * cos(angle)).toFloat(), cy + (startR * sin(angle)).toFloat()),
                                end = Offset(cx + (endR * cos(angle)).toFloat(), cy + (endR * sin(angle)).toFloat()),
                                strokeWidth = 2.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(amberColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(rewardIcon, contentDescription = null, tint = amberColor, modifier = Modifier.size(30.dp))
                    }
                }

                Text(
                    text = if (isEnglish) "Mystery Chest Unlocked!" else "Mở Khoá Rương Bí Ẩn!",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
                Text(
                    text = if (isEnglish) reward.titleEn else reward.titleVi,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = DaySpaceTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isEnglish) reward.detailEn else reward.detailVi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DaySpaceTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Collect Reward" else "Thu Thập Phần Thưởng")
                }
            }
        }
    }
}

@Composable
fun RpgCharacterSheetCard(
    profile: CharacterProfileSnapshot,
    isEnglish: Boolean,
    onOpenAchievements: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val amberColor = DaySpaceTheme.colors.folderAmber
    var selectedAttrKey by remember { mutableStateOf<String?>(null) }
    val levelFraction by animateFloatAsState(
        targetValue = (profile.currentLevelXp.toFloat() / profile.nextLevelXp.coerceAtLeast(1)).coerceIn(0.05f, 1f),
        animationSpec = tween(540, easing = FastOutSlowInEasing),
        label = "rpgLevelProgress"
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isEnglish) "Lv.${profile.level}" else "Cấp ${profile.level}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryColor
                    )
                    Text(
                        text = if (isEnglish) "· ${profile.rankTitleEn}" else "· ${profile.rankTitleVi}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    text = "${profile.totalXp} XP · ${profile.currentLevelXp}/${profile.nextLevelXp} XP",
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenAchievements)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = amberColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${profile.unlockedCount}/${profile.achievements.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        LinearProgressIndicator(
            progress = { levelFraction },
            color = primaryColor,
            trackColor = DaySpaceTheme.colors.divider,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            RpgRadarChart(
                attributes = profile.attributes,
                modifier = Modifier.size(154.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                profile.attributes.forEach { attr ->
                    val expanded = selectedAttrKey == attr.key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                selectedAttrKey = if (expanded) null else attr.key
                            }
                            .padding(horizontal = 4.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) attr.labelEn else attr.labelVi,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (expanded) FontWeight.Bold else FontWeight.Normal,
                            color = if (expanded) primaryColor else DaySpaceTheme.colors.textSecondary
                        )
                        Text(
                            text = "${attr.score}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (expanded) primaryColor else DaySpaceTheme.colors.textPrimary
                        )
                    }
                }
            }
        }

        val selectedAttr = profile.attributes.firstOrNull { it.key == selectedAttrKey }
        if (selectedAttr != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(primaryColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isEnglish) {
                        "${selectedAttr.labelEn} (${selectedAttr.xp} XP): ${selectedAttr.nextActionEn}"
                    } else {
                        "${selectedAttr.labelVi} (${selectedAttr.xp} XP): ${selectedAttr.nextActionVi}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textPrimary,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun RpgRadarChart(
    attributes: List<RpgAttribute>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val gridColor = DaySpaceTheme.colors.divider
    val bloom = remember { Animatable(0.25f) }
    LaunchedEffect(attributes) {
        bloom.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
    }

    Canvas(modifier = modifier) {
        if (attributes.size < 3) return@Canvas
        val count = attributes.size
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.42f
        val stepAngle = (2.0 * PI) / count

        listOf(0.35f, 0.68f, 1f).forEach { ring ->
            val path = Path()
            for (i in 0 until count) {
                val angle = -PI / 2.0 + i * stepAngle
                val x = cx + (radius * ring * cos(angle)).toFloat()
                val y = cy + (radius * ring * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = gridColor, style = Stroke(width = 1.dp.toPx()))
        }

        for (i in 0 until count) {
            val angle = -PI / 2.0 + i * stepAngle
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            drawLine(color = gridColor, start = Offset(cx, cy), end = Offset(x, y), strokeWidth = 0.8.dp.toPx())
        }

        val statPath = Path()
        val points = mutableListOf<Offset>()
        val anim = bloom.value
        attributes.forEachIndexed { idx, attr ->
            val norm = ((attr.score / 100f) * anim).coerceIn(0.10f, 1f)
            val angle = -PI / 2.0 + idx * stepAngle
            val pt = Offset(
                cx + (radius * norm * cos(angle)).toFloat(),
                cy + (radius * norm * sin(angle)).toFloat()
            )
            points += pt
            if (idx == 0) statPath.moveTo(pt.x, pt.y) else statPath.lineTo(pt.x, pt.y)
        }
        statPath.close()

        drawPath(
            path = statPath,
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.36f), tertiaryColor.copy(alpha = 0.16f)),
                center = Offset(cx, cy),
                radius = radius
            )
        )
        drawPath(path = statPath, color = primaryColor, style = Stroke(width = 2.dp.toPx()))
        points.forEach { pt ->
            drawCircle(color = primaryColor, radius = 3.2.dp.toPx(), center = pt)
        }
    }
}

@Composable
fun SecretAchievementsDialog(
    profile: CharacterProfileSnapshot,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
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
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isEnglish) "Trophy Hall (${profile.unlockedCount}/${profile.achievements.size})" else "Phòng Huy Hiệu (${profile.unlockedCount}/${profile.achievements.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEnglish) "Goal-Gradient progress toward each milestone" else "Tiến độ mở khóa trực tiếp từ dữ liệu thật",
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
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    profile.achievements.forEachIndexed { idx, badge ->
                        val ratio = (badge.currentValue.toFloat() / badge.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val nearMiss = !badge.unlocked && ratio >= 0.6f
                        val tint = when {
                            badge.unlocked && badge.isRare -> DaySpaceTheme.colors.folderAmber
                            badge.unlocked -> primaryColor
                            nearMiss -> DaySpaceTheme.colors.warning
                            else -> DaySpaceTheme.colors.textSecondary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (badge.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEnglish) badge.titleEn else badge.titleVi,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (badge.unlocked) DaySpaceTheme.colors.textPrimary else DaySpaceTheme.colors.textSecondary
                                    )
                                    Text(
                                        text = "${badge.currentValue}/${badge.targetValue}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tint
                                    )
                                }
                                Text(
                                    text = if (isEnglish) badge.descEn else badge.descVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                                LinearProgressIndicator(
                                    progress = { if (badge.unlocked) 1f else ratio },
                                    color = tint,
                                    trackColor = DaySpaceTheme.colors.divider,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                        if (idx < profile.achievements.lastIndex) {
                            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimeCapsuleSummaryCard(
    capsules: List<TimeCapsuleEntry>,
    isEnglish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp
) {
    val now = System.currentTimeMillis()
    val readyCount = capsules.count { ApexBehavioralEngine.isTimeCapsuleUnlocked(it, now) && it.openedAtMillis == null }
    val sealedCount = capsules.count { !ApexBehavioralEngine.isTimeCapsuleUnlocked(it, now) }
    val primaryColor = MaterialTheme.colorScheme.primary

    val statusText = when {
        readyCount > 0 -> if (isEnglish) "$readyCount ready to open!" else "$readyCount thư đã đến ngày mở!"
        sealedCount > 0 -> {
            val minDays = capsules.filter { !ApexBehavioralEngine.isTimeCapsuleUnlocked(it, now) }
                .minOfOrNull { ApexBehavioralEngine.daysUntilUnlock(it, now) } ?: 1L
            if (isEnglish) "$sealedCount sealed · ${minDays}d left" else "$sealedCount đang niêm · còn ${minDays}n"
        }
        else -> if (isEnglish) "Send a sealed note to future self" else "Gửi thư niêm phong cho chính mình"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.985f)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (readyCount > 0) Icons.Filled.LockOpen else Icons.Filled.MailOutline,
            contentDescription = null,
            tint = if (readyCount > 0) primaryColor else DaySpaceTheme.colors.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isEnglish) "Time Capsule" else "Hộp Thời Gian",
                style = MaterialTheme.typography.bodyLarge,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (readyCount > 0) primaryColor else DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (readyCount > 0) {
            Text(
                text = if (isEnglish) "Open" else "Mở thư",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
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
fun TimeCapsuleHubDialog(
    capsules: List<TimeCapsuleEntry>,
    isEnglish: Boolean,
    onCreateCapsule: (title: String, message: String, lockDays: Int) -> Unit,
    onOpenCapsule: (String) -> Unit,
    onReplyCapsule: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val waxRedColor = MaterialTheme.colorScheme.error
    val now = System.currentTimeMillis()
    var showComposer by remember { mutableStateOf(capsules.isEmpty()) }
    var draftTitle by remember { mutableStateOf("") }
    var draftMessage by remember { mutableStateOf("") }
    var lockDays by remember { mutableIntStateOf(30) }
    var replyDraftId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }

    val guidedPrompts = if (isEnglish) {
        listOf(
            "What challenge am I proud of facing today?",
            "Which habit do I hope we never stopped?",
            "What worry right now will look tiny then?",
            "One thank-you to future me:"
        )
    } else {
        listOf(
            "Điều tôi tự hào vì đã vượt qua hôm nay:",
            "Thói quen mong mình tương lai vẫn giữ:",
            "Nỗi lo lúc này sẽ nhỏ bé ra sao khi mở thư?",
            "Một lời dặn dịu dàng cho chính mình:"
        )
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
                .imePadding()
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
                            text = if (isEnglish) "Future Self Time Capsule" else "Hộp Thời Gian Tương Lai",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEnglish) "Sealed dispatches across time" else "Thư niêm phong vượt thời gian cho chính bạn",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                    TextButton(onClick = { showComposer = !showComposer }) {
                        Text(
                            if (showComposer) {
                                if (isEnglish) "View List" else "Xem hộp"
                            } else {
                                if (isEnglish) "+ Seal New" else "+ Niêm thư"
                            }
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
                    AnimatedVisibility(visible = showComposer) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                guidedPrompts.forEach { prompt ->
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(primaryColor.copy(alpha = 0.08f))
                                            .clickable {
                                                draftMessage = if (draftMessage.isBlank()) "$prompt " else "$draftMessage\n$prompt "
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draftTitle,
                                onValueChange = { draftTitle = it },
                                label = { Text(if (isEnglish) "Letter subject" else "Tiêu đề lá thư") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = draftMessage,
                                onValueChange = { draftMessage = it },
                                label = { Text(if (isEnglish) "What do you want your future self to remember?" else "Điều cậu chủ muốn dặn bản thân tương lai") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = if (isEnglish) "Seal duration" else "Khóa niêm phong trong",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(7, 30, 90, 365).forEach { d ->
                                    val selected = lockDays == d
                                    Text(
                                        text = if (isEnglish) "${d}d" else "$d ngày",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) primaryColor else DaySpaceTheme.colors.textSecondary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) primaryColor.copy(alpha = 0.11f) else Color.Transparent)
                                            .clickable { lockDays = d }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Button(
                                enabled = draftMessage.trim().length >= 5,
                                onClick = {
                                    onCreateCapsule(
                                        draftTitle.trim().ifBlank {
                                            if (isEnglish) "To Future Me (${lockDays}d)" else "Gửi chính mình sau $lockDays ngày"
                                        },
                                        draftMessage.trim(),
                                        lockDays
                                    )
                                    draftTitle = ""
                                    draftMessage = ""
                                    showComposer = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isEnglish) "Seal Wax & Lock Capsule" else "Đóng Dấu Sáp & Niêm Phong")
                            }
                        }
                    }

                    if (!showComposer) {
                        if (capsules.isEmpty()) {
                            Text(
                                text = if (isEnglish) "No sealed capsules yet. Tap '+ Seal New' above!" else "Chưa có lá thư nào được niêm phong. Hãy nhấn '+ Niêm thư' ở trên!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        } else {
                            val sortedCapsules = capsules.sortedBy { it.unlockAtMillis }
                            sortedCapsules.forEachIndexed { idx, cap ->
                                val unlocked = ApexBehavioralEngine.isTimeCapsuleUnlocked(cap, now)
                                val daysLeft = ApexBehavioralEngine.daysUntilUnlock(cap, now)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(28.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!unlocked) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    drawCircle(color = waxRedColor.copy(alpha = 0.20f), radius = size.minDimension * 0.48f)
                                                    drawCircle(
                                                        color = waxRedColor,
                                                        radius = size.minDimension * 0.38f,
                                                        style = Stroke(width = 1.6.dp.toPx())
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = if (unlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (unlocked) primaryColor else waxRedColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = cap.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DaySpaceTheme.colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = when {
                                                cap.openedAtMillis != null -> if (isEnglish) "Opened" else "Đã mở"
                                                unlocked -> if (isEnglish) "Ready!" else "Sẵn sàng!"
                                                else -> if (isEnglish) "${daysLeft}d left" else "Còn $daysLeft ngày"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (unlocked) primaryColor else DaySpaceTheme.colors.textSecondary
                                        )
                                    }
                                    if (!unlocked) {
                                        Text(
                                            text = if (isEnglish) "Wax-sealed until the timer reaches zero to protect future curiosity." else "Lá thư đang được niêm phong dấu sáp tới ngày hẹn để giữ trọn bất ngờ.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DaySpaceTheme.colors.textSecondary
                                        )
                                    } else if (cap.openedAtMillis == null) {
                                        TextButton(onClick = { onOpenCapsule(cap.id) }) {
                                            Text(
                                                text = if (isEnglish) "Break Wax Seal & Read →" else "Bóc Dấu Sáp & Đọc Thư →",
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = cap.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DaySpaceTheme.colors.textPrimary
                                        )
                                        if (cap.reflectionReply.isNotBlank()) {
                                            Text(
                                                text = if (isEnglish) "Reply: ${cap.reflectionReply}" else "Hồi âm: ${cap.reflectionReply}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = primaryColor
                                            )
                                        } else if (replyDraftId == cap.id) {
                                            OutlinedTextField(
                                                value = replyText,
                                                onValueChange = { replyText = it },
                                                label = { Text(if (isEnglish) "Reply to your past self" else "Nhắn lại cho chính mình ngày ấy") },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(onClick = { replyDraftId = null }) {
                                                    Text(if (isEnglish) "Cancel" else "Hủy")
                                                }
                                                Button(
                                                    enabled = replyText.isNotBlank(),
                                                    onClick = {
                                                        onReplyCapsule(cap.id, replyText.trim())
                                                        replyDraftId = null
                                                        replyText = ""
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text(if (isEnglish) "Save Reply" else "Lưu hồi âm")
                                                }
                                            }
                                        } else {
                                            TextButton(onClick = {
                                                replyDraftId = cap.id
                                                replyText = ""
                                            }) {
                                                Text(if (isEnglish) "Reply to past self" else "Hồi âm lại quá khứ")
                                            }
                                        }
                                    }
                                }
                                if (idx < sortedCapsules.lastIndex) {
                                    HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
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
fun FocusSanctuaryPreviewCard(
    blooms: List<SanctuaryBloom>,
    isEnglish: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp
) {
    val successColor = DaySpaceTheme.colors.success
    val completedCount = blooms.count { it.completed }
    val totalMins = blooms.filter { it.completed }.sumOf { it.minutes }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyPress(pressedScale = 0.985f)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Park,
            contentDescription = null,
            tint = if (completedCount > 0) successColor else DaySpaceTheme.colors.textSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isEnglish) "Focus Sanctuary" else "Vườn Tập Trung",
                style = MaterialTheme.typography.bodyLarge,
                color = DaySpaceTheme.colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = if (completedCount > 0) {
                    if (isEnglish) "$completedCount blooms · ${totalMins}m deep focus" else "$completedCount mầm sáng · ${totalMins}p tập trung"
                } else {
                    if (isEnglish) "Grow a botanical bloom every Flow session" else "Mỗi phiên Flow mọc một mầm sáng riêng"
                },
                style = MaterialTheme.typography.bodySmall,
                color = DaySpaceTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (completedCount > 0) {
            Text(
                text = "$completedCount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = successColor,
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
fun FocusSanctuaryDialog(
    blooms: List<SanctuaryBloom>,
    isEnglish: Boolean,
    onStartFocus: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val successColor = DaySpaceTheme.colors.success
    val amberColor = DaySpaceTheme.colors.folderAmber
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val currentMonthPrefix = remember { LocalDate.now().toString().take(7) }
    var filterThisMonth by remember { mutableStateOf(true) }
    val filteredBlooms = remember(blooms, filterThisMonth, currentMonthPrefix) {
        if (filterThisMonth) blooms.filter { it.dateKey.startsWith(currentMonthPrefix) } else blooms
    }
    val completedCount = filteredBlooms.count { it.completed }
    val recentBlooms = filteredBlooms.takeLast(18)
    val hour = remember { LocalTime.now().hour }
    val isNightSky = hour >= 18 || hour < 6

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
                            text = if (isEnglish) "Focus Sanctuary ($completedCount blooms)" else "Vườn Tập Trung ($completedCount mầm sáng)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEnglish) "5 unique botanical & light species" else "5 loài cây & hoa đăng phát sáng theo thời lượng",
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
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        listOf(
                            true to (if (isEnglish) "This Month" else "Tháng này"),
                            false to (if (isEnglish) "All Time" else "Tất cả")
                        ).forEach { (monthOnly, label) ->
                            val selected = filterThisMonth == monthOnly
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { filterThisMonth = monthOnly }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) primaryColor else DaySpaceTheme.colors.textSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(2.dp)
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(if (selected) primaryColor else Color.Transparent)
                                )
                            }
                        }
                    }

                    val dormantSproutColor = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.45f)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Sky gradient by time of day
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = if (isNightSky) {
                                        listOf(primaryColor.copy(alpha = 0.22f), tertiaryColor.copy(alpha = 0.08f))
                                    } else {
                                        listOf(amberColor.copy(alpha = 0.16f), primaryColor.copy(alpha = 0.06f))
                                    }
                                )
                            )
                            // Sun / Moon orb
                            drawCircle(
                                color = (if (isNightSky) Color.White else amberColor).copy(alpha = 0.35f),
                                radius = 16.dp.toPx(),
                                center = Offset(w * 0.84f, h * 0.22f)
                            )
                            if (isNightSky) {
                                listOf(0.18f to 0.16f, 0.38f to 0.12f, 0.56f to 0.20f, 0.68f to 0.14f).forEach { (sx, sy) ->
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.45f),
                                        radius = 1.6.dp.toPx(),
                                        center = Offset(w * sx, h * sy)
                                    )
                                }
                            }
                            // Layered hillside curves
                            val backHill = Path().apply {
                                moveTo(0f, h * 0.66f)
                                quadraticTo(w * 0.32f, h * 0.54f, w * 0.68f, h * 0.64f)
                                quadraticTo(w * 0.86f, h * 0.69f, w, h * 0.60f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(backHill, color = successColor.copy(alpha = 0.12f))
                            val frontHill = Path().apply {
                                moveTo(0f, h * 0.74f)
                                quadraticTo(w * 0.45f, h * 0.68f, w, h * 0.76f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(frontHill, color = successColor.copy(alpha = 0.20f))

                            val count = recentBlooms.size.coerceAtLeast(1)
                            val backCount = (count + 1) / 2
                            val frontCount = (count - backCount).coerceAtLeast(1)
                            recentBlooms.forEachIndexed { idx, bloom ->
                                val isBackRow = idx % 2 == 1 && count > 4
                                val slotIdx = if (count > 4) idx / 2 else idx
                                val rowSlots = if (isBackRow) frontCount.coerceAtLeast(1) else backCount.coerceAtLeast(1)
                                val rowOffset = if (isBackRow) 0.04f else 0f
                                val x = w * (0.10f + rowOffset + (0.76f * ((slotIdx + 0.5f) / rowSlots)))
                                val baseY = if (isBackRow) h * 0.65f else h * 0.79f
                                val s = if (isBackRow) 0.78f else 1f
                                val nodeColor = when (bloom.species) {
                                    SanctuarySpecies.GOLDEN_OAK -> amberColor
                                    SanctuarySpecies.AURORA_CRYSTAL -> tertiaryColor
                                    SanctuarySpecies.PINE_GROVE -> successColor
                                    SanctuarySpecies.LOTUS_LAMP, SanctuarySpecies.SAKURA_LANTERN -> primaryColor
                                }

                                if (!bloom.completed) {
                                    drawCircle(
                                        color = dormantSproutColor,
                                        radius = 4.dp.toPx() * s,
                                        center = Offset(x, baseY - 4.dp.toPx())
                                    )
                                } else {
                                    val stemH = 26.dp.toPx() * s
                                    drawLine(
                                        color = nodeColor.copy(alpha = 0.75f),
                                        start = Offset(x, baseY),
                                        end = Offset(x, baseY - stemH),
                                        strokeWidth = 2.4.dp.toPx() * s,
                                        cap = StrokeCap.Round
                                    )
                                    val topY = baseY - stemH
                                    when (bloom.species) {
                                        SanctuarySpecies.PINE_GROVE -> {
                                            val pinePath = Path().apply {
                                                moveTo(x, topY - 14.dp.toPx() * s)
                                                lineTo(x - 11.dp.toPx() * s, topY + 2.dp.toPx() * s)
                                                lineTo(x + 11.dp.toPx() * s, topY + 2.dp.toPx() * s)
                                                close()
                                            }
                                            drawPath(pinePath, color = nodeColor)
                                        }
                                        SanctuarySpecies.AURORA_CRYSTAL -> {
                                            val crystalPath = Path().apply {
                                                moveTo(x, topY - 14.dp.toPx() * s)
                                                lineTo(x + 8.dp.toPx() * s, topY - 4.dp.toPx() * s)
                                                lineTo(x, topY + 5.dp.toPx() * s)
                                                lineTo(x - 8.dp.toPx() * s, topY - 4.dp.toPx() * s)
                                                close()
                                            }
                                            drawCircle(color = nodeColor.copy(alpha = 0.22f), radius = 16.dp.toPx() * s, center = Offset(x, topY - 4.dp.toPx() * s))
                                            drawPath(crystalPath, color = nodeColor)
                                        }
                                        SanctuarySpecies.GOLDEN_OAK -> {
                                            drawCircle(color = nodeColor.copy(alpha = 0.22f), radius = 18.dp.toPx() * s, center = Offset(x, topY - 5.dp.toPx() * s))
                                            drawCircle(color = nodeColor, radius = 10.5.dp.toPx() * s, center = Offset(x, topY - 5.dp.toPx() * s))
                                        }
                                        SanctuarySpecies.LOTUS_LAMP, SanctuarySpecies.SAKURA_LANTERN -> {
                                            drawCircle(color = nodeColor.copy(alpha = 0.22f), radius = 15.dp.toPx() * s, center = Offset(x, topY - 4.dp.toPx() * s))
                                            drawArc(
                                                color = nodeColor,
                                                startAngle = 0f,
                                                sweepAngle = 180f,
                                                useCenter = true,
                                                topLeft = Offset(x - 9.dp.toPx() * s, topY - 10.dp.toPx() * s),
                                                size = Size(18.dp.toPx() * s, 12.dp.toPx() * s)
                                            )
                                            drawCircle(color = amberColor, radius = 3.5.dp.toPx() * s, center = Offset(x, topY - 6.dp.toPx() * s))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (recentBlooms.isEmpty()) {
                        Text(
                            text = if (isEnglish) "Start a 10m, 25m, or 50m Flow session to plant your first bloom!" else "Hãy bắt đầu 1 phiên Flow 10p, 25p hoặc 50p để trồng mầm sáng đầu tiên ạ!",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    } else {
                        recentBlooms.asReversed().take(6).forEach { bloom ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Park,
                                    contentDescription = null,
                                    tint = if (bloom.completed) successColor else DaySpaceTheme.colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${if (isEnglish) bloom.species.labelEn else bloom.species.labelVi} · ${bloom.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (bloom.minutes > 0) "${bloom.minutes}m" else if (isEnglish) "Gift" else "Quà tặng",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onStartFocus()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEnglish) "Plant New Flow Bloom" else "Trồng Thêm Mầm Flow Mới")
                    }
                }
            }
        }
    }
}
