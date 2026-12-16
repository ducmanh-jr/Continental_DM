package com.dayspace.app.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.dayspace.app.domain.model.DailySpanEntry
import com.dayspace.app.domain.model.DailyUsageSummary
import com.dayspace.app.domain.model.PhoneUsageAggregator
import com.dayspace.app.domain.model.RawUsageEvent
import com.dayspace.app.domain.model.RawUsageEventType
import com.dayspace.app.domain.model.WeeklyUsageSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

object PhoneUsageRepository {
    private const val WEEKLY_CACHE_TTL_MS = 300_000L
    private val appLabelCache = ConcurrentHashMap<String, String>()
    private val appIconCache = LruCache<String, ImageBitmap>(80)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val usageDispatcher = Dispatchers.IO.limitedParallelism(3)
    @Volatile private var cachedExcludedPackages: Set<String>? = null
    @Volatile private var cachedWeekly: WeeklyUsageSummary? = null
    @Volatile private var cachedWeeklyAtMs: Long = 0L
    @Volatile private var cachedWeeklyKey: String = ""
    @Volatile private var cachedWeeklyDays: Int = 0

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    suspend fun loadDailyUsage(
        context: Context,
        dayOffset: Int = 0,
        isEnglish: Boolean = false
    ): DailyUsageSummary = withContext(Dispatchers.IO) {
        val zoneId = ZoneId.systemDefault()
        val nowZoned = ZonedDateTime.now(zoneId)
        val logicalToday = if (nowZoned.hour < 6) nowZoned.toLocalDate().minusDays(1) else nowZoned.toLocalDate()
        val targetDate = logicalToday.minusDays(dayOffset.toLong().coerceAtLeast(0L))
        val dayStartMillis = targetDate.atTime(6, 0).atZone(zoneId).toInstant().toEpochMilli()
        val dayEndMillis = if (dayOffset == 0) {
            System.currentTimeMillis()
        } else {
            targetDate.plusDays(1).atTime(6, 0).atZone(zoneId).toInstant().toEpochMilli() - 1L
        }

        val dateLabel = when (dayOffset) {
            0 -> if (isEnglish) "Today" else "Hôm nay"
            1 -> if (isEnglish) "Yesterday" else "Hôm qua"
            else -> targetDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()))
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext PhoneUsageAggregator.aggregateDailyUsage(
                events = emptyList(),
                dayStartMillis = dayStartMillis,
                dayEndMillis = dayEndMillis,
                dayOffset = dayOffset,
                dateLabel = dateLabel,
                zoneId = zoneId
            )

        // Query 12h before 06:00 (from 18:00 the previous evening) to capture overnight sleep/wake gap + 6am-crossing sessions
        val queryStart = dayStartMillis - 12 * 60 * 60 * 1000L
        val usageEvents = usageStatsManager.queryEvents(queryStart, dayEndMillis)
        val rawEvents = mutableListOf<RawUsageEvent>()
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val pkg = event.packageName ?: ""
            val mappedType = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> RawUsageEventType.FOREGROUND
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> RawUsageEventType.BACKGROUND
                UsageEvents.Event.SCREEN_INTERACTIVE -> RawUsageEventType.SCREEN_ON
                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.DEVICE_SHUTDOWN -> RawUsageEventType.SCREEN_OFF
                else -> {
                    @Suppress("DEPRECATION")
                    when (event.eventType) {
                        UsageEvents.Event.MOVE_TO_FOREGROUND -> RawUsageEventType.FOREGROUND
                        UsageEvents.Event.MOVE_TO_BACKGROUND -> RawUsageEventType.BACKGROUND
                        else -> null
                    }
                }
            }
            if (mappedType != null) {
                rawEvents.add(
                    RawUsageEvent(
                        packageName = pkg,
                        timestampMillis = event.timeStamp,
                        eventType = mappedType
                    )
                )
            }
        }

        val pm = context.packageManager
        val excluded = cachedExcludedPackages ?: buildSet {
            add("com.android.systemui")
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val homeResolve = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            homeResolve?.activityInfo?.packageName?.let { add(it) }
        }.also { cachedExcludedPackages = it }

        val appNames = mutableMapOf<String, String>()
        for (raw in rawEvents) {
            if (raw.packageName.isNotBlank() && raw.packageName !in appNames && raw.packageName !in excluded) {
                appNames[raw.packageName] = resolveAppLabel(pm, raw.packageName)
            }
        }

        PhoneUsageAggregator.aggregateDailyUsage(
            events = rawEvents,
            dayStartMillis = dayStartMillis,
            dayEndMillis = dayEndMillis,
            dayOffset = dayOffset,
            dateLabel = dateLabel,
            zoneId = zoneId,
            excludedPackages = excluded,
            appNames = appNames
        )
    }

    suspend fun loadWeeklyUsage(
        context: Context,
        isEnglish: Boolean = false,
        forceRefresh: Boolean = false,
        maxDays: Int = 30
    ): WeeklyUsageSummary = withContext(usageDispatcher) {
        val safeDays = maxDays.coerceIn(7, 30)
        val zoneId = ZoneId.systemDefault()
        val nowZoned = ZonedDateTime.now(zoneId)
        val logicalToday = if (nowZoned.hour < 6) nowZoned.toLocalDate().minusDays(1) else nowZoned.toLocalDate()
        val cacheKey = "${logicalToday}_$isEnglish"
        val nowMs = System.currentTimeMillis()
        val existing = cachedWeekly
        if (!forceRefresh &&
            existing != null &&
            cachedWeeklyKey == cacheKey &&
            cachedWeeklyDays >= safeDays &&
            (nowMs - cachedWeeklyAtMs) < WEEKLY_CACHE_TTL_MS
        ) {
            return@withContext existing
        }
        val locale = if (isEnglish) Locale.ENGLISH else Locale.forLanguageTag("vi-VN")
        val dateFmt = DateTimeFormatter.ofPattern("dd/MM")
        val rawEntries = ((safeDays - 1) downTo 0).map { offset ->
            async {
                val daily = loadDailyUsage(context, offset, isEnglish)
                val date = logicalToday.minusDays(offset.toLong())
                val shortLabel = when {
                    offset == 0 -> if (isEnglish) "Today" else "Nay"
                    offset < 7 -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
                    else -> date.format(dateFmt)
                }
                // Hours elapsed since 06:00 AM (0f..24f) so post-midnight hours render cleanly at the end of the day
                val wakeHour = daily.wakeUpTimeMillis?.let { ms ->
                    val z = Instant.ofEpochMilli(ms).atZone(zoneId)
                    ((z.hour - 6 + 24) % 24) + z.minute / 60f
                }
                val sleepHour = daily.sleepTimeMillis?.let { ms ->
                    val z = Instant.ofEpochMilli(ms).atZone(zoneId)
                    ((z.hour - 6 + 24) % 24) + z.minute / 60f
                }
                DailySpanEntry(
                    dayOffset = offset,
                    shortLabel = shortLabel,
                    totalMillis = daily.totalMillis,
                    wakeHourFloat = wakeHour,
                    sleepHourFloat = sleepHour,
                    activeIntervals = daily.activeIntervals,
                    evaluation = daily.evaluation
                )
            }
        }.awaitAll()

        // Trim leading empty days beyond the most recent 7 days so history starts where data exists
        val firstActiveIdx = rawEntries.indexOfFirst { it.totalMillis > 0L || it.activeIntervals.isNotEmpty() }
        val minKeepStart = (rawEntries.size - 7).coerceAtLeast(0)
        val startIdx = if (firstActiveIdx >= 0) minOf(firstActiveIdx, minKeepStart) else minKeepStart
        WeeklyUsageSummary(days = rawEntries.subList(startIdx, rawEntries.size)).also { summary ->
            cachedWeekly = summary
            cachedWeeklyKey = cacheKey
            cachedWeeklyDays = safeDays
            cachedWeeklyAtMs = System.currentTimeMillis()
        }
    }

    fun getCachedAppIcon(packageName: String): ImageBitmap? = appIconCache.get(packageName)

    suspend fun loadAppIconBitmapAsync(context: Context, packageName: String): ImageBitmap? =
        appIconCache.get(packageName) ?: withContext(Dispatchers.IO) {
            loadAppIconBitmap(context, packageName)
        }

    fun loadAppIconBitmap(context: Context, packageName: String): ImageBitmap? {
        appIconCache.get(packageName)?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
                drawable.bitmap
            } else {
                val width = drawable.intrinsicWidth.coerceIn(48, 96)
                val height = drawable.intrinsicHeight.coerceIn(48, 96)
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            }
            bitmap.asImageBitmap().also { img ->
                appIconCache.put(packageName, img)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveAppLabel(pm: PackageManager, packageName: String): String {
        return appLabelCache.getOrPut(packageName) {
            try {
                val appInfo = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(appInfo).toString().ifBlank { packageName }
            } catch (_: Exception) {
                packageName.substringAfterLast('.')
            }
        }
    }
}
