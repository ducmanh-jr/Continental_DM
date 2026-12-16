package com.dayspace.app.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.data.usage.PhoneUsageRepository
import com.dayspace.app.domain.model.DailySpanEntry
import com.dayspace.app.domain.model.UtilityFolderType
import com.dayspace.app.domain.model.WeeklyUsageSummary
import com.dayspace.app.domain.model.formatUsageDuration
import com.dayspace.app.presentation.DaySpaceUiState
import com.dayspace.app.ui.components.StaggeredItemReveal
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private enum class SpaceRangeTab { DAY, WEEK, MONTH }

@Composable
fun SpaceOverviewContent(
    state: DaySpaceUiState,
    onOpenFolder: (UtilityFolderType) -> Unit,
    onNavigatePlans: () -> Unit = {},
    onOpenJournalToday: () -> Unit,
    onOpenJournal: (DailyJournalEntity) -> Unit = {},
    onToggleTaskDone: (TaskEntity) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    isVisible: Boolean = true
) {
    val isEn = state.isEnglish
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val zoneId = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val currentMonth = remember { YearMonth.now() }
    val nf = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Theme-aligned surface and accent tokens across all 4 DaySpace themes
    val canvasTint = MaterialTheme.colorScheme.background
    val heroCardBg = MaterialTheme.colorScheme.primaryContainer
    val heroSubCardBg = MaterialTheme.colorScheme.surface
    val heroChipBg = MaterialTheme.colorScheme.surface
    val accentIndigo = MaterialTheme.colorScheme.primary
    val softLavender = MaterialTheme.colorScheme.primaryContainer
    val cardSurface = DaySpaceTheme.colors.surfaceSubtle
    val heroTitleColor = MaterialTheme.colorScheme.onPrimaryContainer
    val heroMutedColor = DaySpaceTheme.colors.textSecondary

    var selectedRange by remember { mutableStateOf(SpaceRangeTab.DAY) }
    var selectedDayOffset by remember { mutableIntStateOf(0) } // 0 = today, -5..+1
    var hasUsagePerm by remember { mutableStateOf(PhoneUsageRepository.hasUsageStatsPermission(context)) }
    var weeklyUsage by remember { mutableStateOf<WeeklyUsageSummary?>(null) }
    var resumeTrigger by remember { mutableIntStateOf(0) }
    val currentIsVisible by rememberUpdatedState(isVisible)

    LaunchedEffect(isVisible, selectedRange, resumeTrigger, isEn) {
        if (!isVisible) return@LaunchedEffect
        val granted = PhoneUsageRepository.hasUsageStatsPermission(context)
        hasUsagePerm = granted
        if (!granted) return@LaunchedEffect
        kotlinx.coroutines.delay(220L)
        val neededDays = if (selectedRange == SpaceRangeTab.MONTH) 30 else 7
        weeklyUsage = PhoneUsageRepository.loadWeeklyUsage(
            context = context,
            isEnglish = isEn,
            maxDays = neededDays
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && currentIsVisible) {
                resumeTrigger += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val selectedDate = remember(today, selectedDayOffset) { today.plusDays(selectedDayOffset.toLong()) }
    val weekDates = remember(today) { (-5..1).map { today.plusDays(it.toLong()) } }

    val monthExpenses = remember(state.expenses, currentMonth, zoneId) {
        state.expenses.filter { exp ->
            if (exp.note.startsWith("[PLANNED]")) return@filter false
            val ym = YearMonth.from(Instant.ofEpochMilli(exp.dateMillis).atZone(zoneId).toLocalDate())
            ym == currentMonth
        }
    }
    val dayExpenses = remember(state.expenses, selectedDate, zoneId) {
        state.expenses.filter { exp ->
            if (exp.note.startsWith("[PLANNED]")) return@filter false
            Instant.ofEpochMilli(exp.dateMillis).atZone(zoneId).toLocalDate() == selectedDate
        }
    }
    val weekExpenses = remember(state.expenses, today, zoneId) {
        val start = today.minusDays(6)
        state.expenses.filter { exp ->
            if (exp.note.startsWith("[PLANNED]")) return@filter false
            val d = Instant.ofEpochMilli(exp.dateMillis).atZone(zoneId).toLocalDate()
            !d.isBefore(start) && !d.isAfter(today)
        }
    }

    val activeExpenses = when (selectedRange) {
        SpaceRangeTab.DAY -> dayExpenses
        SpaceRangeTab.WEEK -> weekExpenses
        SpaceRangeTab.MONTH -> monthExpenses
    }
    val activeSpent = remember(activeExpenses) { activeExpenses.filter { !it.isIncome }.sumOf { it.amount } }
    val monthSpent = remember(monthExpenses) { monthExpenses.filter { !it.isIncome }.sumOf { it.amount } }
    val monthIncome = remember(monthExpenses) { monthExpenses.filter { it.isIncome }.sumOf { it.amount } }
    val snippetCount = remember(state.notes) { state.notes.count { it.noteType == "SNIPPET" } }

    // Screen time totals by Day / Week / Month
    val activeUsageMillis = remember(weeklyUsage, selectedRange, selectedDayOffset, today) {
        val days = weeklyUsage?.days.orEmpty()
        when (selectedRange) {
            SpaceRangeTab.DAY -> {
                val targetOffset = (-selectedDayOffset).coerceAtLeast(0)
                if (selectedDayOffset > 0) 0L
                else days.firstOrNull { it.dayOffset == targetOffset }?.totalMillis ?: 0L
            }
            SpaceRangeTab.WEEK -> {
                days.filter { it.dayOffset in 0..6 }.sumOf { it.totalMillis }
            }
            SpaceRangeTab.MONTH -> {
                val daysInMonthSoFar = today.dayOfMonth
                days.filter { it.dayOffset in 0 until daysInMonthSoFar }.sumOf { it.totalMillis }
            }
        }
    }

    val headerDateText = remember(selectedDate, isEn) {
        val fmt = DateTimeFormatter.ofPattern(
            if (isEn) "EEE, dd MMM yyyy" else "EEEE, dd 'Th'MM yyyy",
            if (isEn) Locale.ENGLISH else Locale.forLanguageTag("vi-VN")
        )
        if (selectedDate == today) {
            val shortFmt = DateTimeFormatter.ofPattern(
                if (isEn) "dd MMM yyyy" else "dd 'Th'MM yyyy",
                if (isEn) Locale.ENGLISH else Locale.forLanguageTag("vi-VN")
            )
            (if (isEn) "Today, " else "Hôm nay, ") + selectedDate.format(shortFmt)
        } else {
            selectedDate.format(fmt).replaceFirstChar { it.uppercase() }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasTint),
        contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Search + Range Segmented Pill (Day | Week | Month)
        item(key = "space_top_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = accentIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isEn) "Search expenses, snippets, tools..." else "Tìm chi tiêu, đoạn mã, công cụ...",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SpaceRangeTab.DAY to (if (isEn) "Day" else "Ngày"),
                        SpaceRangeTab.WEEK to (if (isEn) "Week" else "Tuần"),
                        SpaceRangeTab.MONTH to (if (isEn) "Month" else "Tháng")
                    ).forEach { (tab, label) ->
                        val selected = selectedRange == tab
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (selected) softLavender else cardSurface,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { selectedRange = tab }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        DaySpaceTheme.colors.textSecondary
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 1: Soft Lavender Hero Card (Date Strip + 2 Bento Mini-Metric Cards: Chi tiêu & Dùng máy)
        item(key = "space_lavender_hero") {
            StaggeredItemReveal(index = 0) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = heroCardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = headerDateText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = heroTitleColor
                        )

                        // 7-day pill strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            weekDates.forEach { d ->
                                val isSelected = d == selectedDate
                                val offset = java.time.temporal.ChronoUnit.DAYS.between(today, d).toInt()
                                val dowLabel = remember(d, isEn) {
                                    if (isEn) {
                                        d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)
                                    } else {
                                        when (d.dayOfWeek.value) {
                                            1 -> "T2"
                                            2 -> "T3"
                                            3 -> "T4"
                                            4 -> "T5"
                                            5 -> "T6"
                                            6 -> "T7"
                                            else -> "CN"
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = if (isSelected) accentIndigo else heroChipBg,
                                    modifier = Modifier
                                        .width(42.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable {
                                            selectedDayOffset = offset
                                            selectedRange = SpaceRangeTab.DAY
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = dowLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color.White.copy(alpha = 0.88f) else heroMutedColor
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = d.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) accentIndigo else heroTitleColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 2 Mini-Metric Sub-Cards inside Hero (Chi tiêu & Dùng máy)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LavenderMetricSubCard(
                                icon = Icons.Filled.AccountBalanceWallet,
                                value = formatCompactMoney(activeSpent, nf),
                                unit = "đ",
                                label = when (selectedRange) {
                                    SpaceRangeTab.DAY -> if (isEn) "Day Spend" else "Chi trong ngày"
                                    SpaceRangeTab.WEEK -> if (isEn) "Week Spend" else "Chi tuần này"
                                    SpaceRangeTab.MONTH -> if (isEn) "Month Spend" else "Chi tháng này"
                                },
                                cardColor = heroSubCardBg,
                                chipColor = heroChipBg,
                                accentColor = accentIndigo,
                                titleColor = heroTitleColor,
                                mutedColor = heroMutedColor,
                                onClick = { onOpenFolder(UtilityFolderType.EXPENSES) },
                                modifier = Modifier.weight(1f)
                            )
                            LavenderMetricSubCard(
                                icon = Icons.Filled.PhoneAndroid,
                                value = if (hasUsagePerm) {
                                    formatUsageDuration(activeUsageMillis, isEn)
                                } else {
                                    if (isEn) "Off" else "Chưa bật"
                                },
                                unit = "",
                                label = when (selectedRange) {
                                    SpaceRangeTab.DAY -> if (isEn) "Day Screen Time" else "Dùng máy trong ngày"
                                    SpaceRangeTab.WEEK -> if (isEn) "Week Screen Time" else "Tổng dùng tuần này"
                                    SpaceRangeTab.MONTH -> if (isEn) "Month Screen Time" else "Tổng dùng tháng này"
                                },
                                cardColor = heroSubCardBg,
                                chipColor = heroChipBg,
                                accentColor = accentIndigo,
                                titleColor = heroTitleColor,
                                mutedColor = heroMutedColor,
                                onClick = {
                                    if (hasUsagePerm) {
                                        onOpenFolder(UtilityFolderType.SCREEN_TIME)
                                    } else {
                                        PhoneUsageRepository.openUsageAccessSettings(context)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Screen Time Sleep-Wake / Pick-up & Lock 6h-6h Multi-Day Scrollable Rhythm
        item(key = "space_screen_time_stats") {
            StaggeredItemReveal(index = 1) {
                SleepWakeScreenTimeCard(
                    days = weeklyUsage?.days.orEmpty(),
                    hasUsagePerm = hasUsagePerm,
                    activeUsageMillis = activeUsageMillis,
                    selectedRange = selectedRange,
                    isEn = isEn,
                    isDark = isDark,
                    cardSurface = cardSurface,
                    accentIndigo = accentIndigo,
                    softLavender = softLavender,
                    onClick = {
                        if (hasUsagePerm) {
                            onOpenFolder(UtilityFolderType.SCREEN_TIME)
                        } else {
                            PhoneUsageRepository.openUsageAccessSettings(context)
                        }
                    }
                )
            }
        }

        // Card 3: 2-Column Bento Summary Cards (Code Snippets & Dev Tools)
        item(key = "space_tools_header") {
            Text(
                text = if (isEn) "Developer Workspace" else "Công cụ & Tiện ích",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DaySpaceTheme.colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
            )
        }
        item(key = "space_tools_bento") {
            StaggeredItemReveal(index = 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left Bento Card: Code Snippets
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(142.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onOpenFolder(UtilityFolderType.CODE_SNIPPETS) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(softLavender.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Code,
                                        contentDescription = null,
                                        tint = accentIndigo,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isEn) "$snippetCount saved" else "$snippetCount đoạn mã",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = DaySpaceTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Code Snippets",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DaySpaceTheme.colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val p = Path().apply {
                                    moveTo(0f, h * 0.72f)
                                    cubicTo(w * 0.22f, h * 0.35f, w * 0.38f, h * 0.85f, w * 0.56f, h * 0.25f)
                                    cubicTo(w * 0.74f, h * 0.05f, w * 0.85f, h * 0.72f, w, h * 0.42f)
                                }
                                drawPath(
                                    path = p,
                                    color = accentIndigo.copy(alpha = 0.55f),
                                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawCircle(
                                    color = accentIndigo,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(w * 0.56f, h * 0.25f)
                                )
                            }
                        }
                    }

                    // Right Bento Card: Dev Tools
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = cardSurface,
                        modifier = Modifier
                            .weight(1f)
                            .height(142.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onOpenFolder(UtilityFolderType.DEV_TOOLS) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFEDD5)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeveloperBoard,
                                        contentDescription = null,
                                        tint = Color(0xFFEA580C),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Dev Tools",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DaySpaceTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "JSON · Base64 · Regex",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DaySpaceTheme.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                val widths = listOf(0.55f, 0.30f, 0.85f, 0.45f, 0.95f, 0.65f, 0.40f, 0.78f, 0.52f)
                                val gap = size.width / widths.size
                                widths.forEachIndexed { idx, frac ->
                                    val x = idx * gap + gap * 0.25f
                                    val bw = gap * 0.45f
                                    val bh = size.height * frac
                                    drawRoundRect(
                                        color = softLavender.copy(alpha = if (idx % 2 == 0) 0.7f else 0.35f),
                                        topLeft = Offset(x, size.height - bh),
                                        size = Size(bw, bh),
                                        cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 4 (Moved to Bottom): Personal Expenses Card with Subtle Lavender Wave & Circular Progress Ring
        item(key = "space_expenses_wave_card") {
            StaggeredItemReveal(index = 3) {
                val spendRatio = remember(monthSpent, monthIncome) {
                    if (monthIncome > 0.0) {
                        (monthSpent / monthIncome).toFloat().coerceIn(0f, 1f)
                    } else if (monthSpent > 0.0) {
                        0.45f
                    } else {
                        0f
                    }
                }
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onOpenFolder(UtilityFolderType.EXPENSES) }
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val wave1 = Path().apply {
                                moveTo(0f, h * 0.52f)
                                cubicTo(w * 0.25f, h * 0.36f, w * 0.60f, h * 0.68f, w, h * 0.46f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = wave1,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        softLavender.copy(alpha = if (isDark) 0.16f else 0.22f),
                                        softLavender.copy(alpha = if (isDark) 0.28f else 0.42f)
                                    )
                                )
                            )
                            val wave2 = Path().apply {
                                moveTo(0f, h * 0.68f)
                                cubicTo(w * 0.35f, h * 0.56f, w * 0.72f, h * 0.78f, w, h * 0.58f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = wave2,
                                color = softLavender.copy(alpha = if (isDark) 0.18f else 0.28f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isEn) "Personal Expenses" else "Chi tiêu cá nhân",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = DaySpaceTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (isEn) {
                                        "${monthExpenses.size} entries · Income +${formatCompactMoney(monthIncome, nf)}đ"
                                    } else {
                                        "${monthExpenses.size} giao dịch · Thu +${formatCompactMoney(monthIncome, nf)}đ"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DaySpaceTheme.colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { onOpenFolder(UtilityFolderType.EXPENSES) }
                                    ) {
                                        Text(
                                            text = if (isEn) "Open Ledger" else "Mở sổ chi tiêu",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = DaySpaceTheme.colors.textPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = accentIndigo,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Box(
                                modifier = Modifier.size(96.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val ringTrackColor = softLavender.copy(alpha = 0.55f)
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeW = 9.dp.toPx()
                                    val pad = strokeW / 2f + 2.dp.toPx()
                                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                                    val topLeft = Offset(pad, pad)
                                    drawArc(
                                        color = ringTrackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                    val sweep = (spendRatio * 360f).coerceAtLeast(if (monthSpent > 0.0) 24f else 0f)
                                    if (sweep > 0f) {
                                        drawArc(
                                            color = accentIndigo,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                        )
                                        val endRad = Math.toRadians((-90f + sweep).toDouble())
                                        val r = arcSize.width / 2f
                                        val cx = center.x + (r * cos(endRad)).toFloat()
                                        val cy = center.y + (r * sin(endRad)).toFloat()
                                        drawCircle(
                                            color = accentIndigo,
                                            radius = 6.dp.toPx(),
                                            center = Offset(cx, cy)
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${formatCompactMoney(monthSpent, nf)}đ",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = DaySpaceTheme.colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isEn) "Spent" else "Đã chi",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = DaySpaceTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Notebook Gesture Hint
        item(key = "notebook_gesture_hint") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = heroSubCardBg.copy(alpha = 0.75f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (isEn) {
                        "Tip: Press + and swipe left for Journal · swipe up for Notes"
                    } else {
                        "Mẹo: Nhấn + kéo sang trái mở Quyển vở Nhật ký · kéo lên mở Ghi chú"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = heroMutedColor,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SleepWakeScreenTimeCard(
    days: List<DailySpanEntry>,
    hasUsagePerm: Boolean,
    activeUsageMillis: Long,
    selectedRange: SpaceRangeTab,
    isEn: Boolean,
    isDark: Boolean,
    cardSurface: Color,
    accentIndigo: Color,
    softLavender: Color,
    onClick: () -> Unit
) {
    val chartScroll = rememberScrollState()
    LaunchedEffect(days.size) {
        if (days.isNotEmpty()) {
            chartScroll.scrollTo(chartScroll.maxValue)
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val nightBandColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val gridColor = DaySpaceTheme.colors.divider.copy(alpha = 0.55f)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = cardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isEn) "Phone Rhythm" else "Nhịp dùng máy",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = if (isEn) {
                            "Swipe left for history · bold = screen on"
                        } else {
                            "Kéo sang trái xem lịch sử · tô đậm = bật máy"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = DaySpaceTheme.colors.textSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (hasUsagePerm) {
                            val prefix = when (selectedRange) {
                                SpaceRangeTab.DAY -> ""
                                SpaceRangeTab.WEEK -> if (isEn) "7d: " else "Tuần: "
                                SpaceRangeTab.MONTH -> if (isEn) "Mo: " else "Tháng: "
                            }
                            prefix + formatUsageDuration(activeUsageMillis, isEn)
                        } else {
                            if (isEn) "Enable" else "Cấp quyền"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = accentIndigo,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = accentIndigo,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (!hasUsagePerm) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = trackColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) {
                            "Tap to grant Usage Access so your pick-up & lock rhythm appears here."
                        } else {
                            "Chạm để cấp quyền Thống kê sử dụng và xem biểu đồ bật/tắt máy."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DaySpaceTheme.colors.textSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                val chartHeight = 168.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight + 22.dp)
                ) {
                    // Fixed Y-axis time labels aligned to exact fractional intervals (6h, 12h, 18h, 22h, 6h)
                    val tickMarkers = listOf(
                        0f to "6h",
                        0.25f to "12h",
                        0.50f to "18h",
                        (16f / 24f) to "22h",
                        1f to "6h"
                    )
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height(chartHeight)
                    ) {
                        tickMarkers.forEach { (frac, lbl) ->
                            val isNightMark = lbl == "22h"
                            val yOffset = (chartHeight - 12.dp) * frac
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = if (isNightMark) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isNightMark) accentIndigo else DaySpaceTheme.colors.textSecondary,
                                modifier = Modifier.offset(y = yOffset)
                            )
                        }
                    }

                    // Horizontally scrollable multi-day timeline
                    val displayDays = if (days.isNotEmpty()) days else emptyList()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(chartScroll)
                    ) {
                        val colWidth = 28.dp
                        val totalWidth = colWidth * displayDays.size.coerceAtLeast(10)

                        Box(
                            modifier = Modifier
                                .width(totalWidth)
                                .fillMaxHeight()
                        ) {
                            // Darker 10h (22:00) -> 6h night background band + horizontal dashed grid lines
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(chartHeight)
                            ) {
                                val nightTop = size.height * (16f / 24f) // 22:00 (10h) = 16h after 06:00
                                drawRect(
                                    color = nightBandColor.copy(alpha = 0.88f),
                                    topLeft = Offset(0f, nightTop),
                                    size = Size(size.width, size.height - nightTop)
                                )
                                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                listOf(0f, 0.25f, 0.5f, 16f / 24f, 1f).forEach { frac ->
                                    val y = size.height * frac
                                    drawLine(
                                        color = if (frac == 16f / 24f) accentIndigo.copy(alpha = 0.35f) else gridColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = if (frac == 16f / 24f) 1.dp.toPx() else 0.8.dp.toPx(),
                                        pathEffect = dash
                                    )
                                }
                            }

                            Row(modifier = Modifier.fillMaxSize()) {
                                displayDays.forEach { day ->
                                    Column(
                                        modifier = Modifier
                                            .width(colWidth)
                                            .fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        val mergedIntervals = remember(day.activeIntervals) {
                                            mergeShortOffGaps(
                                                day.activeIntervals.map { (s, e) -> s to e },
                                                minGapHours = 1f
                                            )
                                        }
                                        Canvas(
                                            modifier = Modifier
                                                .width(12.dp)
                                                .height(chartHeight)
                                        ) {
                                            val barW = size.width
                                            // Full-day 6h-6h capsule track
                                            drawRoundRect(
                                                color = trackColor,
                                                topLeft = Offset.Zero,
                                                size = size,
                                                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                            )

                                            // Highlighted intervals (merged when off-gap < 1h)
                                            if (mergedIntervals.isNotEmpty()) {
                                                mergedIntervals.forEach { (startH, endH) ->
                                                    val s = (startH.coerceIn(0f, 24f) / 24f) * size.height
                                                    val e = (endH.coerceIn(0f, 24f) / 24f) * size.height
                                                    val segH = (e - s).coerceAtLeast(3.dp.toPx())
                                                    drawRoundRect(
                                                        color = accentIndigo,
                                                        topLeft = Offset(1.dp.toPx(), s),
                                                        size = Size(barW - 2.dp.toPx(), segH),
                                                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                    )
                                                }
                                            } else if (day.wakeHourFloat != null && day.sleepHourFloat != null) {
                                                val s = (day.wakeHourFloat.coerceIn(0f, 24f) / 24f) * size.height
                                                val e = (day.sleepHourFloat.coerceIn(0f, 24f) / 24f) * size.height
                                                val segH = (e - s).coerceAtLeast(6.dp.toPx())
                                                drawRoundRect(
                                                    color = softLavender,
                                                    topLeft = Offset(1.dp.toPx(), s),
                                                    size = Size(barW - 2.dp.toPx(), segH),
                                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = day.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = if (day.dayOffset == 0) FontWeight.Bold else FontWeight.Normal,
                                            color = if (day.dayOffset == 0) accentIndigo else DaySpaceTheme.colors.textSecondary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false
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
}

@Composable
private fun LavenderMetricSubCard(
    icon: ImageVector,
    value: String,
    unit: String,
    label: String,
    cardColor: Color,
    chipColor: Color,
    accentColor: Color,
    titleColor: Color,
    mutedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardColor,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(chipColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (unit.isNotEmpty()) {
                        Text(
                            text = unit,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = mutedColor,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun mergeShortOffGaps(
    intervals: List<Pair<Float, Float>>,
    minGapHours: Float = 1f
): List<Pair<Float, Float>> {
    if (intervals.isEmpty()) return emptyList()
    val sorted = intervals.sortedBy { it.first }
    val merged = mutableListOf(sorted.first())
    for (i in 1 until sorted.size) {
        val next = sorted[i]
        val prev = merged.last()
        if (next.first - prev.second < minGapHours) {
            merged[merged.lastIndex] = prev.first to maxOf(prev.second, next.second)
        } else {
            merged.add(next)
        }
    }
    return merged
}

private fun formatCompactMoney(amount: Double, nf: NumberFormat): String {
    return when {
        amount >= 1_000_000.0 -> String.format(Locale.US, "%.1fM", amount / 1_000_000.0).replace(".0M", "M")
        amount >= 10_000.0 -> "${(amount / 1_000.0).toLong()}k"
        else -> nf.format(amount.toLong())
    }
}
