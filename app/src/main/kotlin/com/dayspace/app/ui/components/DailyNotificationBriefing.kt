package com.dayspace.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.update.AppUpdateInfo
import com.dayspace.app.data.update.UpdateDownloadState
import com.dayspace.app.domain.model.DailyMomentumSnapshot
import com.dayspace.app.domain.model.DailyQuestItem
import com.dayspace.app.domain.model.FreshStartAction
import com.dayspace.app.domain.model.FreshStartPrompt
import com.dayspace.app.domain.model.MoodCheckInEntry
import com.dayspace.app.domain.model.MorningReadinessSnapshot
import com.dayspace.app.domain.model.MotivationalQuote
import com.dayspace.app.domain.model.MotivationalQuotes
import com.dayspace.app.domain.model.MysteryChestReward
import com.dayspace.app.domain.model.PhoenixRecoveryState
import com.dayspace.app.domain.model.QuoteCategory
import com.dayspace.app.domain.model.ResurfacedKnowledge
import com.dayspace.app.domain.model.UlyssesPact
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
import java.time.LocalTime

private enum class InspirationFilter(val labelVi: String, val labelEn: String) {
    ALL("Tất cả", "All"),
    HOME_2("Trang hai", "Page 2"),
    MOTIVATION("Động lực", "Motivation"),
    DISCIPLINE("Kỷ luật", "Discipline"),
    MINDSET("Tư duy", "Mindset"),
    PEACE("Bình an", "Peace")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyNotificationBriefingSheet(
    home2Posts: List<FeedPostEntity>,
    todayTasksDoneCount: Int,
    todayHabitsDoneCount: Int,
    settings: AppSettingsEntity,
    isEnglish: Boolean,
    availableUpdate: AppUpdateInfo? = null,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onDismiss: () -> Unit,
    onOpenNotesNotebook: () -> Unit,
    onOpenHome2: () -> Unit,
    onSaveQuoteToNotes: (MotivationalQuote) -> Unit,
    onUpdateInspirationSettings: (
        enabled: Boolean,
        intervalMinutes: Int,
        contentMode: String,
        soundMode: String,
        quietHours: Boolean
    ) -> Unit,
    onSendTestNotification: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo) -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    dailyMomentum: DailyMomentumSnapshot? = null,
    onOpenEveningClosure: () -> Unit = {},
    onOpenWeeklyWrapped: () -> Unit = {},
    resurfacedKnowledge: ResurfacedKnowledge? = null,
    onAcknowledgeResurfaced: (String) -> Unit = {},
    onDismissResurfaced: (String) -> Unit = {},
    freshStartPrompt: FreshStartPrompt? = null,
    onTriggerFreshStart: (FreshStartAction) -> Unit = {},
    onDismissFreshStart: (String) -> Unit = {},
    morningReadiness: MorningReadinessSnapshot? = null,
    dailyQuests: List<DailyQuestItem> = emptyList(),
    chestClaimedToday: Boolean = false,
    lastChestReward: MysteryChestReward? = null,
    onStartSuggestedFocus: (Int) -> Unit = {},
    onClaimMysteryChest: () -> Unit = {},
    todayKey: String = "",
    selectedMorningEnergy: Int? = null,
    onSelectMorningEnergy: (Int) -> Unit = {},
    phoenixRecovery: PhoenixRecoveryState? = null,
    onClaimPhoenixRecovery: () -> Unit = {},
    todayMood: MoodCheckInEntry? = null,
    onOpenMoodCompass: () -> Unit = {},
    activeUlyssesPact: UlyssesPact? = null,
    activePactProgress: Int = 0,
    onOpenUlyssesPact: () -> Unit = {},
    totalXp: Int = 0
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentIndigo = MaterialTheme.colorScheme.primary
    val softLavender = MaterialTheme.colorScheme.primaryContainer

    var showSettings by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(InspirationFilter.ALL) }
    var quoteIndex by remember { mutableIntStateOf((System.currentTimeMillis() / 1000L).toInt().mod(MotivationalQuotes.quotes.size)) }
    var promptSeed by remember { mutableIntStateOf((System.currentTimeMillis() / 60_000L).toInt()) }
    var savedBannerText by remember { mutableStateOf<String?>(null) }

    // Combine Trang hai posts into MotivationalQuote objects
    val home2Quotes = remember(home2Posts) {
        home2Posts.filter { it.content.isNotBlank() }.map { post ->
            val parts = post.content.split("—")
            MotivationalQuote(
                text = parts.first().trim().trim('“', '”', '"'),
                author = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "Trang hai" },
                category = QuoteCategory.MOTIVATION
            )
        }
    }

    val filteredPool = remember(activeFilter, home2Quotes) {
        when (activeFilter) {
            InspirationFilter.ALL -> (home2Quotes + MotivationalQuotes.quotes).distinctBy { it.text }
            InspirationFilter.HOME_2 -> home2Quotes.ifEmpty { MotivationalQuotes.quotes }
            InspirationFilter.MOTIVATION -> MotivationalQuotes.quotes.filter { it.category == QuoteCategory.MOTIVATION }
            InspirationFilter.DISCIPLINE -> MotivationalQuotes.quotes.filter { it.category == QuoteCategory.DISCIPLINE }
            InspirationFilter.MINDSET -> MotivationalQuotes.quotes.filter { it.category == QuoteCategory.MINDSET }
            InspirationFilter.PEACE -> MotivationalQuotes.quotes.filter { it.category == QuoteCategory.PEACE }
        }.ifEmpty { MotivationalQuotes.quotes }
    }

    val currentQuote = filteredPool[quoteIndex.mod(filteredPool.size)]
    val currentPrompt = remember(promptSeed) {
        MotivationalQuotes.promptForHour(LocalTime.now().hour, promptSeed)
    }

    // 3D Flip animation state for Quote Card
    val flipRotationY = remember { Animatable(0f) }
    var touchTiltX by remember { mutableFloatStateOf(0f) }
    var touchTiltY by remember { mutableFloatStateOf(0f) }
    val animTiltX by animateFloatAsState(touchTiltX, spring(stiffness = Spring.StiffnessMediumLow), label = "tiltX")
    val animTiltY by animateFloatAsState(touchTiltY, spring(stiffness = Spring.StiffnessMediumLow), label = "tiltY")

    val triggerNextQuote: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            flipRotationY.animateTo(90f, tween(170, easing = FastOutSlowInEasing))
            quoteIndex += 1
            flipRotationY.snapTo(-90f)
            flipRotationY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Optional App Update Banner
            if (availableUpdate != null || updateDownloadState is UpdateDownloadState.Downloading || updateDownloadState is UpdateDownloadState.ReadyToInstall) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accentIndigo.copy(alpha = 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = accentIndigo,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when (updateDownloadState) {
                                    is UpdateDownloadState.Downloading ->
                                        if (isEnglish) "Downloading update (${updateDownloadState.progressPercent}%)"
                                        else "Đang tải bản cập nhật (${updateDownloadState.progressPercent}%)"
                                    is UpdateDownloadState.ReadyToInstall ->
                                        if (isEnglish) "Update ready to install" else "Đã tải xong bản cập nhật mới"
                                    else ->
                                        if (isEnglish) "New version v${availableUpdate?.versionName}"
                                        else "Có bản cập nhật mới v${availableUpdate?.versionName}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = DaySpaceTheme.colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (updateDownloadState is UpdateDownloadState.ReadyToInstall) {
                                Button(onClick = onInstallUpdate, shape = RoundedCornerShape(12.dp)) {
                                    Text(if (isEnglish) "Install" else "Cài ngay", fontSize = 12.sp)
                                }
                            } else if (availableUpdate != null && updateDownloadState !is UpdateDownloadState.Downloading) {
                                Button(onClick = { onDownloadUpdate(availableUpdate) }, shape = RoundedCornerShape(12.dp)) {
                                    Text(if (isEnglish) "Update" else "Cập nhật", fontSize = 12.sp)
                                }
                            }
                        }
                        if (updateDownloadState is UpdateDownloadState.Downloading) {
                            LinearProgressIndicator(
                                progress = { (updateDownloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // Sheet Header + Settings Gear
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(softLavender),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = accentIndigo,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isEnglish) "Daily Inspiration & Prompts" else "Cảm hứng & Gợi ý hôm nay",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = if (isEnglish) "Quotes from Page 2 · What did you do today?" else "Câu nói hay từ Trang hai · Hôm nay bạn đã làm gì?",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
                IconButton(
                    onClick = { showSettings = !showSettings },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (showSettings) accentIndigo.copy(alpha = 0.14f) else Color.Transparent)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = if (isEnglish) "Notification settings" else "Cài đặt thông báo",
                        tint = if (showSettings) accentIndigo else DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Inline Notification Frequency & Sound Settings Panel
            if (dailyMomentum != null) {
                DailyMomentumProgressCard(
                    snapshot = dailyMomentum,
                    isEnglish = isEnglish,
                    onOpenEveningClosure = {
                        onDismiss()
                        onOpenEveningClosure()
                    },
                    onOpenWeeklyWrapped = {
                        onDismiss()
                        onOpenWeeklyWrapped()
                    }
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            if (phoenixRecovery != null) {
                PhoenixRecoveryBanner(
                    state = phoenixRecovery,
                    isEnglish = isEnglish,
                    onStartMicroRecovery = {
                        onClaimPhoenixRecovery()
                        onDismiss()
                        onStartSuggestedFocus(10)
                    },
                    onClaimRecovery = onClaimPhoenixRecovery
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            if (freshStartPrompt != null) {
                FreshStartBanner(
                    prompt = freshStartPrompt,
                    isEnglish = isEnglish,
                    onAction = {
                        onDismiss()
                        onTriggerFreshStart(freshStartPrompt.action)
                    },
                    onDismiss = { onDismissFreshStart(freshStartPrompt.id) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            if (morningReadiness != null) {
                MorningReadinessCard(
                    snapshot = morningReadiness,
                    isEnglish = isEnglish,
                    onStartSuggestedFocus = { mins ->
                        onDismiss()
                        onStartSuggestedFocus(mins)
                    },
                    selectedEnergy = selectedMorningEnergy,
                    onSelectMorningEnergy = onSelectMorningEnergy
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            if (dailyQuests.isNotEmpty()) {
                DailyQuestChestCard(
                    quests = dailyQuests,
                    chestClaimedToday = chestClaimedToday,
                    lastReward = lastChestReward,
                    isEnglish = isEnglish,
                    onClaimChest = onClaimMysteryChest,
                    todayKey = todayKey
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                MoodCompassCard(
                    todayMood = todayMood,
                    isEnglish = isEnglish,
                    onOpenCompass = {
                        onDismiss()
                        onOpenMoodCompass()
                    },
                    horizontalPadding = 0.dp
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                UlyssesPactCard(
                    activePact = activeUlyssesPact,
                    progressCount = activePactProgress,
                    totalXp = totalXp,
                    isEnglish = isEnglish,
                    onOpenPactDialog = {
                        onDismiss()
                        onOpenUlyssesPact()
                    },
                    horizontalPadding = 0.dp
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            if (resurfacedKnowledge != null) {
                ResurfacedKnowledgeCard(
                    item = resurfacedKnowledge,
                    isEnglish = isEnglish,
                    onAcknowledge = { onAcknowledgeResurfaced(resurfacedKnowledge.id) },
                    onDismissItem = { onDismissResurfaced(resurfacedKnowledge.id) }
                )
                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
            }

            AnimatedVisibility(
                visible = showSettings,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                InspirationSettingsCard(
                    settings = settings,
                    isEnglish = isEnglish,
                    accentIndigo = accentIndigo,
                    softLavender = softLavender,
                    onUpdate = onUpdateInspirationSettings,
                    onSendTest = onSendTestNotification
                )
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspirationFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = {
                            activeFilter = filter
                            scope.launch {
                                flipRotationY.animateTo(90f, tween(130))
                                quoteIndex += 1
                                flipRotationY.snapTo(-90f)
                                flipRotationY.animateTo(0f, spring(dampingRatio = 0.75f))
                            }
                        },
                        label = { Text(if (isEnglish) filter.labelEn else filter.labelVi, fontSize = 12.sp) }
                    )
                }
            }

            // 3D Flip + 3D Touch-Tilt + Stacked Deck Quote Spotlight Card
            val (catStart, catEnd, catAccent) = when (currentQuote.category) {
                QuoteCategory.MOTIVATION -> if (isDark) {
                    Triple(Color(0xFF2B2452), Color(0xFF1D183A), Color(0xFF8B85FF))
                } else {
                    Triple(Color(0xFFF3F0FF), Color(0xFFE6E0FF), Color(0xFF635BFF))
                }
                QuoteCategory.DISCIPLINE -> if (isDark) {
                    Triple(Color(0xFF1A2D4A), Color(0xFF132036), Color(0xFF38BDF8))
                } else {
                    Triple(Color(0xFFEEF6FF), Color(0xFFDCEEFF), Color(0xFF0F6CBD))
                }
                QuoteCategory.MINDSET -> if (isDark) {
                    Triple(Color(0xFF3A2918), Color(0xFF261B10), Color(0xFFFBBF24))
                } else {
                    Triple(Color(0xFFFFF8EB), Color(0xFFFEF0D6), Color(0xFFD97706))
                }
                QuoteCategory.PEACE -> if (isDark) {
                    Triple(Color(0xFF15342B), Color(0xFF0F241E), Color(0xFF34D399))
                } else {
                    Triple(Color(0xFFECFDF5), Color(0xFFD6FAEA), Color(0xFF059669))
                }
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                // 3D stacked deck back layer for real physical card depth
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 8.dp)
                        .graphicsLayer {
                            translationY = 10f
                            rotationZ = -1.5f + (animTiltY * 0.18f)
                            scaleX = 0.97f
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(catAccent.copy(alpha = if (isDark) 0.22f else 0.16f))
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = flipRotationY.value + animTiltY
                            rotationX = animTiltX
                            cameraDistance = 8f * density
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    touchTiltX = 0f
                                    touchTiltY = 0f
                                },
                                onDragCancel = {
                                    touchTiltX = 0f
                                    touchTiltY = 0f
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                touchTiltY = (touchTiltY + dragAmount.x * 0.11f).coerceIn(-16f, 16f)
                                touchTiltX = (touchTiltX - dragAmount.y * 0.11f).coerceIn(-14f, 14f)
                            }
                        }
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(colors = listOf(catStart, catEnd)))
                        .border(1.2.dp, catAccent.copy(alpha = 0.38f), RoundedCornerShape(22.dp))
                ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = catAccent.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FormatQuote,
                                    contentDescription = null,
                                    tint = catAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isEnglish) currentQuote.category.labelEn else currentQuote.category.labelVi,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = catAccent
                                )
                            }
                        }
                        Text(
                            text = if (isEnglish) "Swipe to tilt 3D" else "Chạm kéo để nghiêng 3D",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.7f)
                        )
                    }

                    Text(
                        text = "“${currentQuote.text}”",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 23.sp,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = "— ${currentQuote.author}",
                        style = MaterialTheme.typography.labelMedium,
                        fontStyle = FontStyle.Italic,
                        color = catAccent
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = triggerNextQuote,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isEnglish) "Next" else "Câu khác", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                onSaveQuoteToNotes(currentQuote)
                                savedBannerText = if (isEnglish) "Saved to Notes!" else "Đã lưu vào Ghi chú!"
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isEnglish) "Save to Notes" else "Lưu vào Ghi chú", fontSize = 12.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        savedBannerText?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = DaySpaceTheme.colors.success,
                                fontWeight = FontWeight.SemiBold
                            )
                        } ?: Spacer(modifier = Modifier.width(1.dp))
                        TextButton(onClick = {
                            onDismiss()
                            onOpenHome2()
                        }) {
                            Text(if (isEnglish) "Open Page 2 →" else "Mở Trang hai →", fontSize = 12.sp)
                        }
                    }
                }
            }
            }

            // "What did you do today?" Reflection & Ideas Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.8.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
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
                        Text(
                            text = if (isEnglish) "What did you do today?" else "Hôm nay bạn đã làm gì?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        TextButton(onClick = { promptSeed += 1 }) {
                            Text(if (isEnglish) "Another prompt" else "Đổi ý tưởng", fontSize = 12.sp)
                        }
                    }

                    // Contextual Activity Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActivityStatChip(
                            label = if (isEnglish) "$todayTasksDoneCount tasks done" else "Xong $todayTasksDoneCount việc",
                            accent = accentIndigo,
                            modifier = Modifier.weight(1f)
                        )
                        ActivityStatChip(
                            label = if (isEnglish) "$todayHabitsDoneCount habits" else "$todayHabitsDoneCount thói quen",
                            accent = DaySpaceTheme.colors.success,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AnimatedContent(
                        targetState = currentPrompt,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "reflectionPromptAnim"
                    ) { prompt ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isEnglish) prompt.questionEn else prompt.questionVi,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = DaySpaceTheme.colors.textPrimary
                            )
                            Text(
                                text = if (isEnglish) prompt.hintEn else prompt.hintVi,
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenNotesNotebook()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnglish) "Open Notes Notebook" else "Viết nhanh vào Quyển vở Ghi chú")
                    }
                }
            }

            // More Inspiration Stream (3 extra quotes/ideas)
            Text(
                text = if (isEnglish) "More inspiration for you" else "Thêm câu nói & động lực cho bạn",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = DaySpaceTheme.colors.textPrimary
            )
            val streamItems = remember(quoteIndex, filteredPool) {
                (1..3).map { offset -> filteredPool[(quoteIndex + offset).mod(filteredPool.size)] }
            }
            streamItems.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = softLavender.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onSaveQuoteToNotes(item)
                            savedBannerText = if (isEnglish) "Saved “${item.author}” to Notes!" else "Đã lưu câu của ${item.author} vào Ghi chú!"
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "“${item.text}”",
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "— ${item.author}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentIndigo,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = null,
                            tint = accentIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityStatChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun InspirationSettingsCard(
    settings: AppSettingsEntity,
    isEnglish: Boolean,
    accentIndigo: Color,
    softLavender: Color,
    onUpdate: (Boolean, Int, String, String, Boolean) -> Unit,
    onSendTest: () -> Unit
) {
    val intervals = listOf(
        15 to (if (isEnglish) "15m" else "15 phút"),
        30 to (if (isEnglish) "30m" else "30 phút"),
        45 to (if (isEnglish) "45m" else "45 phút"),
        60 to (if (isEnglish) "1h" else "1 tiếng"),
        120 to (if (isEnglish) "2h" else "2 tiếng"),
        180 to (if (isEnglish) "3h" else "3 tiếng"),
        240 to (if (isEnglish) "4h" else "4 tiếng"),
        360 to (if (isEnglish) "6h" else "6 tiếng"),
        0 to (if (isEnglish) "3x/day" else "3 mốc/ngày")
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = softLavender.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Phone push notifications" else "Thông báo ra màn hình điện thoại",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Switch(
                    checked = settings.inspirationEnabled,
                    onCheckedChange = {
                        onUpdate(
                            it,
                            settings.inspirationIntervalMinutes,
                            settings.inspirationContentMode,
                            settings.inspirationSoundMode,
                            settings.inspirationQuietHoursEnabled
                        )
                    }
                )
            }

            if (settings.inspirationEnabled) {
                Text(
                    text = if (isEnglish) "Repeat interval" else "Tần suất thông báo",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    intervals.forEach { (mins, label) ->
                        FilterChip(
                            selected = settings.inspirationIntervalMinutes == mins,
                            onClick = {
                                onUpdate(
                                    settings.inspirationEnabled,
                                    mins,
                                    settings.inspirationContentMode,
                                    settings.inspirationSoundMode,
                                    settings.inspirationQuietHoursEnabled
                                )
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = if (isEnglish) "Content" else "Nội dung thông báo",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "BOTH" to (if (isEnglish) "Both" else "Xen kẽ cả hai"),
                        "QUOTES" to (if (isEnglish) "Quotes" else "Câu nói hay"),
                        "REFLECTION" to (if (isEnglish) "Prompts" else "Hôm nay làm gì?")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = settings.inspirationContentMode == key,
                            onClick = {
                                onUpdate(
                                    settings.inspirationEnabled,
                                    settings.inspirationIntervalMinutes,
                                    key,
                                    settings.inspirationSoundMode,
                                    settings.inspirationQuietHoursEnabled
                                )
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Text(
                    text = if (isEnglish) "Sound & vibration" else "Âm thanh & Rung",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "SOUND_VIBRATE" to (if (isEnglish) "Sound + Vibrate" else "Có tiếng + Rung"),
                        "VIBRATE_ONLY" to (if (isEnglish) "Vibrate only" else "Chỉ rung"),
                        "SILENT" to (if (isEnglish) "Silent" else "Im lặng")
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = settings.inspirationSoundMode == key,
                            onClick = {
                                onUpdate(
                                    settings.inspirationEnabled,
                                    settings.inspirationIntervalMinutes,
                                    settings.inspirationContentMode,
                                    key,
                                    settings.inspirationQuietHoursEnabled
                                )
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Quiet hours (22:30 – 07:00)" else "Giờ yên lặng ban đêm (22:30 – 07:00)",
                        style = MaterialTheme.typography.labelMedium,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Switch(
                        checked = settings.inspirationQuietHoursEnabled,
                        onCheckedChange = {
                            onUpdate(
                                settings.inspirationEnabled,
                                settings.inspirationIntervalMinutes,
                                settings.inspirationContentMode,
                                settings.inspirationSoundMode,
                                it
                            )
                        }
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                OutlinedButton(
                    onClick = onSendTest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isEnglish) "Send test notification now" else "Gửi thử lên màn hình ngay", fontSize = 12.sp)
                }
            }
        }
    }
}
