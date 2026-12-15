package com.dayspace.app.data.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dayspace.app.MainActivity
import com.dayspace.app.R
import com.dayspace.app.data.database.AppSettingsEntity
import com.dayspace.app.data.repository.DaySpaceRepository
import com.dayspace.app.data.storage.GoProfileStorage
import com.dayspace.app.data.usage.PhoneUsageRepository
import com.dayspace.app.domain.model.AppLanguage
import com.dayspace.app.domain.model.MotivationalQuote
import com.dayspace.app.domain.model.MotivationalQuotes
import java.time.LocalDate
import java.time.LocalTime

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val type = inputData.getString(KEY_REMINDER_TYPE) ?: TYPE_EVENING
        deliverReminder(applicationContext, type)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "dayspace_daily_reminder"
        const val QUOTE_CHANNEL_ID = "dayspace_quote_inspiration"
        const val CHANNEL_INSP_SOUND = "dayspace_inspiration_sound"
        const val CHANNEL_INSP_VIBRATE = "dayspace_inspiration_vibrate"
        const val CHANNEL_INSP_SILENT = "dayspace_inspiration_silent"
        const val KEY_REMINDER_TYPE = "reminder_type"
        const val TYPE_EVENING = "evening"
        const val TYPE_MORNING = "morning"
        const val TYPE_QUOTE_1 = "quote_1"
        const val TYPE_QUOTE_2 = "quote_2"
        const val TYPE_QUOTE_3 = "quote_3"
        const val TYPE_INSPIRATION_INTERVAL = "inspiration_interval"
        const val TYPE_SLEEP_CHECK = "sleep_check"
        private const val PREFS_NOTIF_STATE = "dayspace_notif_state"
        private const val KEY_LAST_INSP_DELIVERED_MS = "last_inspiration_delivered_ms"
        private const val KEY_LAST_USAGE_ALERT_MS = "last_high_usage_alert_ms"
        private const val KEY_LAST_SLEEP_ALERT_MS = "last_sleep_alert_ms"
        const val EXTRA_OPEN_JOURNAL_DATE = "extra_open_journal_date"
        const val EXTRA_OPEN_HOME_PAGE = "extra_open_home_page"
        const val NOTIF_ID_EVENING = 2030
        const val NOTIF_ID_MORNING = 730
        const val NOTIF_ID_QUOTE_1 = 30830
        const val NOTIF_ID_QUOTE_2 = 31400
        const val NOTIF_ID_QUOTE_3 = 32030
        const val NOTIF_ID_WELLNESS_SLEEP = 36001
        const val NOTIF_ID_WELLNESS_USAGE = 36002
        const val NOTIF_ID_TEST = 9999

        suspend fun deliverReminder(context: Context, type: String) {
            val repo = DaySpaceRepository(context)
            runCatching { repo.completeExpiredDailyItems() }
            val settings = repo.getSettingsOnce()
            val isEn = settings.language == AppLanguage.EN.code

            if (type == TYPE_SLEEP_CHECK) {
                checkAndNotifyWellnessAndSleep(context, settings)
                DailyNotificationManager.scheduleAll(context, settings)
                return
            }

            if (type == TYPE_INSPIRATION_INTERVAL || type == TYPE_QUOTE_1 || type == TYPE_QUOTE_2 || type == TYPE_QUOTE_3) {
                checkAndNotifyWellnessAndSleep(context, settings)
                if (!settings.inspirationEnabled) return
                val nowMs = System.currentTimeMillis()
                val prefs = context.getSharedPreferences(PREFS_NOTIF_STATE, Context.MODE_PRIVATE)
                if (type == TYPE_INSPIRATION_INTERVAL) {
                    val lastDelivered = prefs.getLong(KEY_LAST_INSP_DELIVERED_MS, 0L)
                    val intervalMins = settings.inspirationIntervalMinutes.coerceAtLeast(15)
                    val minGapMs = (intervalMins * 60_000L * 0.70).toLong().coerceAtLeast(10 * 60_000L)
                    if (nowMs - lastDelivered < minGapMs) {
                        return
                    }
                }
                val nowTime = LocalTime.now()
                if (settings.inspirationQuietHoursEnabled && (nowTime >= LocalTime.of(22, 30) || nowTime < LocalTime.of(7, 0))) {
                    DailyNotificationManager.scheduleAll(context, settings, forceReschedule = true)
                    return
                }
                val seed = (nowMs / 60_000L).toInt()
                val rotatingId = 35000 + (seed.mod(24))
                val showReflection = when (settings.inspirationContentMode) {
                    "REFLECTION" -> true
                    "QUOTES" -> false
                    else -> seed % 2 == 1
                }
                if (showReflection) {
                    val prompt = MotivationalQuotes.promptForHour(nowTime.hour, seed)
                    showReflectionNotification(
                        context = context,
                        question = if (isEn) prompt.questionEn else prompt.questionVi,
                        hint = if (isEn) prompt.hintEn else prompt.hintVi,
                        soundMode = settings.inspirationSoundMode,
                        notifId = rotatingId,
                        isEnglish = isEn
                    )
                } else {
                    val home2Posts = runCatching {
                        com.dayspace.app.data.database.DaySpaceDatabase.getInstance(context)
                            .feedPostDao()
                            .getAllOnce()
                            .filter { it.spaceId == 2 && it.content.isNotBlank() }
                    }.getOrDefault(emptyList())
                    val quote = if (home2Posts.isNotEmpty() && seed % 3 == 0) {
                        val picked = home2Posts[seed.mod(home2Posts.size)]
                        val parts = picked.content.split("—")
                        MotivationalQuote(
                            text = parts.first().trim().trim('“', '”', '"'),
                            author = parts.getOrNull(1)?.trim().orEmpty().ifBlank { if (isEn) "Page Two" else "Trang hai" }
                        )
                    } else {
                        MotivationalQuotes.quoteForSlot(LocalDate.now().dayOfYear, seed)
                    }
                    val slotBadge = if (isEn) {
                        when (nowTime.hour) {
                            in 5..11 -> "✨ Morning · Inspiration"
                            in 12..17 -> "✨ Afternoon · Momentum"
                            else -> "✨ Evening · Reflection"
                        }
                    } else {
                        when (nowTime.hour) {
                            in 5..11 -> "✨ Sáng · Cảm hứng"
                            in 12..17 -> "✨ Chiều · Động lực"
                            else -> "✨ Tối · Chiêm nghiệm"
                        }
                    }
                    showQuoteNotification(
                        context = context,
                        quote = quote,
                        slotBadge = slotBadge,
                        soundMode = settings.inspirationSoundMode,
                        notifId = rotatingId,
                        isEnglish = isEn
                    )
                }
                prefs.edit().putLong(KEY_LAST_INSP_DELIVERED_MS, nowMs).apply()
                DailyNotificationManager.scheduleAll(context, settings, forceReschedule = true)
                return
            }

            if (type == TYPE_EVENING && !settings.dailyReminderEnabled) return
            if (type == TYPE_MORNING && !settings.morningReminderEnabled) return

            val todayIso = LocalDate.now().dayOfWeek.value.toString()
            val allowedDays = settings.dailyReminderDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (allowedDays.isNotEmpty() && todayIso !in allowedDays) {
                DailyNotificationManager.scheduleAll(context, settings)
                return
            }

            val todayKey = LocalDate.now().toString()
            val title = if (type == TYPE_MORNING) {
                "Continental DM · %02d:%02d".format(settings.morningReminderHour, settings.morningReminderMinute)
            } else {
                "Continental DM · %02d:%02d".format(settings.dailyReminderHour, settings.dailyReminderMinute)
            }
            val body = if (type == TYPE_MORNING) {
                if (isEn) {
                    "Good morning! Tap to review today's tasks and plan."
                } else {
                    "Chào buổi sáng! Chạm để xem việc cần làm và kế hoạch hôm nay."
                }
            } else {
                settings.dailyReminderText.ifBlank {
                    if (isEn) {
                        "What did you accomplish today? Tap to write your daily journal."
                    } else {
                        "Hôm nay bạn đã làm được gì? Chạm để ghi lại nhật ký hôm nay."
                    }
                }
            }

            showSystemNotification(
                context = context,
                title = title,
                body = body,
                dateKey = todayKey,
                notifId = if (type == TYPE_MORNING) NOTIF_ID_MORNING else NOTIF_ID_EVENING
            )
            DailyNotificationManager.scheduleAll(context, settings)
        }

        private suspend fun checkAndNotifyWellnessAndSleep(context: Context, settings: AppSettingsEntity) {
            val prefs = context.getSharedPreferences(PREFS_NOTIF_STATE, Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            val nowTime = LocalTime.now()
            val isEn = settings.language == AppLanguage.EN.code
            val userTitle = runCatching { GoProfileStorage.load(context).userTitle }.getOrDefault("").ifBlank { "cậu chủ" }
            val hasUsagePerm = PhoneUsageRepository.hasUsageStatsPermission(context)
            val usageSummary = if (hasUsagePerm) {
                runCatching { PhoneUsageRepository.loadDailyUsage(context, dayOffset = 0) }.getOrNull()
            } else null

            // 1. Post-10PM Sleep Alert if screen is active or phone was used >= 2 minutes in the current hour
            if (nowTime >= LocalTime.of(22, 0) || nowTime < LocalTime.of(4, 0)) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val isScreenOn = powerManager?.isInteractive == true
                val usedThisHour = (usageSummary?.hourlyMillis?.getOrNull(nowTime.hour) ?: 0L) >= 120_000L
                val lastSleepAlert = prefs.getLong(KEY_LAST_SLEEP_ALERT_MS, 0L)
                if ((isScreenOn || usedThisHour) && nowMs - lastSleepAlert >= 90 * 60_000L) {
                    val sent = showWellnessNotification(
                        context = context,
                        title = if (isEn) {
                            "🌙 Past ${nowTime.hour}:00 and still awake?"
                        } else {
                            "🌙 Sau ${nowTime.hour}h rồi mà $userTitle vẫn chưa ngủ sao?"
                        },
                        body = if (isEn) {
                            "It is getting late. Put the phone aside so your eyes can rest and get quality sleep."
                        } else {
                            "Khuya rồi đó $userTitle, cất điện thoại sang một bên để đôi mắt nghỉ ngơi và chợp mắt sớm kẻo mai mệt nhé."
                        },
                        subText = if (isEn) "Bedtime reminder · Go" else "Nhắc ngủ sớm · Go",
                        soundMode = settings.inspirationSoundMode,
                        notifId = NOTIF_ID_WELLNESS_SLEEP
                    )
                    if (sent) prefs.edit().putLong(KEY_LAST_SLEEP_ALERT_MS, nowMs).apply()
                }
                return
            }

            // 2. High Phone Usage Alert (>= 4 hours today, cooldown 2 hours)
            val usageMinutes = ((usageSummary?.totalMillis ?: 0L) / 60_000L).toInt()
            val lastUsageAlert = prefs.getLong(KEY_LAST_USAGE_ALERT_MS, 0L)
            if (usageMinutes >= 240 && nowMs - lastUsageAlert >= 2 * 60 * 60_000L) {
                val sent = showWellnessNotification(
                    context = context,
                    title = if (isEn) {
                        "📱 High screen time today"
                    } else {
                        "📱 Hôm nay $userTitle dùng máy hơi nhiều rồi đấy"
                    },
                    body = if (isEn) {
                        "You have used your phone for ${usageMinutes / 60}h ${usageMinutes % 60}m today. Take a short break and rest your eyes."
                    } else {
                        "Nãy giờ $userTitle dùng điện thoại được ${usageMinutes / 60}g ${usageMinutes % 60}p rồi. Mình hạn chế bớt một chút, đặt máy xuống uống ngụm nước cho dịu mắt nhé."
                    },
                    subText = if (isEn) "Eye rest reminder · Go" else "Nhắc nghỉ mắt · Go",
                    soundMode = settings.inspirationSoundMode,
                    notifId = NOTIF_ID_WELLNESS_USAGE
                )
                if (sent) prefs.edit().putLong(KEY_LAST_USAGE_ALERT_MS, nowMs).apply()
            }
        }

        fun showWellnessNotification(
            context: Context,
            title: String,
            body: String,
            subText: String,
            soundMode: String = "SOUND_VIBRATE",
            notifId: Int
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            ensureChannel(context)

            val homeIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_HOME_PAGE, 1)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                homeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelForSoundMode(soundMode))
                .setSmallIcon(R.drawable.ic_notif_brand)
                .setColor(0xFF0F6CBD.toInt())
                .setSubText(subText)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(if (soundMode == "SILENT") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            return true
        }

        fun showSystemNotification(
            context: Context,
            title: String,
            body: String,
            dateKey: String,
            notifId: Int,
            openHomePage: Int = -1
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            ensureChannel(context)

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (dateKey.isNotBlank()) putExtra(EXTRA_OPEN_JOURNAL_DATE, dateKey)
                if (openHomePage in 1..3) putExtra(EXTRA_OPEN_HOME_PAGE, openHomePage)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notif_brand)
                .setColor(0xFF0F6CBD.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notifId, notification)
            return true
        }

        private fun channelForSoundMode(soundMode: String): String = when (soundMode) {
            "VIBRATE_ONLY" -> CHANNEL_INSP_VIBRATE
            "SILENT" -> CHANNEL_INSP_SILENT
            else -> CHANNEL_INSP_SOUND
        }

        fun showQuoteNotification(
            context: Context,
            quote: MotivationalQuote,
            slotBadge: String,
            soundMode: String = "SOUND_VIBRATE",
            notifId: Int,
            isEnglish: Boolean = false
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            ensureChannel(context)

            val home2Intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_HOME_PAGE, 2)
            }
            val home2Pending = PendingIntent.getActivity(
                context,
                notifId,
                home2Intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    val journalIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_HOME_PAGE, 1)
            }
            val home1Pending = PendingIntent.getActivity(
                context,
                notifId + 1,
                journalIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val largeIcon = runCatching {
                BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher_round)
            }.getOrNull()

            val title = "${quote.author} · ${if (isEnglish) quote.category.labelEn else quote.category.labelVi}"
            val quoteBody = "“${quote.text}”"

            val builder = NotificationCompat.Builder(context, channelForSoundMode(soundMode))
                .setSmallIcon(R.drawable.ic_notif_quote)
                .setColor(0xFF635BFF.toInt())
                .setSubText(slotBadge)
                .setContentTitle(title)
                .setContentText(quoteBody)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(title)
                        .setSummaryText(if (isEnglish) "Page Two · Inspiration" else "Trang hai · Cảm hứng & Động lực")
                        .bigText(quoteBody)
                )
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(if (soundMode == "SILENT") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(home2Pending)
                .addAction(R.drawable.ic_notif_quote, if (isEnglish) "Open Page 2" else "Mở Trang hai", home2Pending)
                .addAction(R.drawable.ic_notif_brand, if (isEnglish) "Home" else "Trang chủ", home1Pending)

            if (largeIcon != null) {
                builder.setLargeIcon(largeIcon)
            }

            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            return true
        }

        fun showReflectionNotification(
            context: Context,
            question: String,
            hint: String,
            soundMode: String = "SOUND_VIBRATE",
            notifId: Int,
            isEnglish: Boolean = false
        ): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }

            ensureChannel(context)

            val home1Intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_HOME_PAGE, 1)
            }
            val home1Pending = PendingIntent.getActivity(
                context,
                notifId,
                home1Intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val home2Intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_HOME_PAGE, 2)
            }
            val home2Pending = PendingIntent.getActivity(
                context,
                notifId + 1,
                home2Intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelForSoundMode(soundMode))
                .setSmallIcon(R.drawable.ic_notif_brand)
                .setColor(0xFF635BFF.toInt())
                .setSubText(if (isEnglish) "💭 What did you do today?" else "💭 Hôm nay bạn đã làm gì?")
                .setContentTitle(question)
                .setContentText(hint)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .setBigContentTitle(question)
                        .setSummaryText(if (isEnglish) "Today's prompt & inspiration" else "Gợi ý & Cảm hứng hôm nay")
                        .bigText("$question\n\n$hint")
                )
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(if (soundMode == "SILENT") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(home1Pending)
                .addAction(R.drawable.ic_notif_brand, if (isEnglish) "Home" else "Trang chủ", home1Pending)
                .addAction(R.drawable.ic_notif_quote, if (isEnglish) "Open Page 2" else "Mở Trang hai", home2Pending)

            NotificationManagerCompat.from(context).notify(notifId, builder.build())
            return true
        }

        fun ensureChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nhắc nhở mỗi ngày",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo nhắc nhở tổng kết cuối ngày và kế hoạch buổi sáng"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val quoteChannel = NotificationChannel(
                QUOTE_CHANNEL_ID,
                "Cảm hứng & Tư duy mỗi ngày",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo câu nói truyền động lực từ Trang chủ 2"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val inspSound = NotificationChannel(
                CHANNEL_INSP_SOUND,
                "Cảm hứng & Gợi ý (Có tiếng)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Câu nói hay từ Trang hai & gợi ý hôm nay (âm thanh + rung)"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val inspVibrate = NotificationChannel(
                CHANNEL_INSP_VIBRATE,
                "Cảm hứng & Gợi ý (Chỉ rung)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Câu nói hay từ Trang hai & gợi ý hôm nay (chỉ rung)"
                setSound(null, null)
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val inspSilent = NotificationChannel(
                CHANNEL_INSP_SILENT,
                "Cảm hứng & Gợi ý (Im lặng)",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Câu nói hay từ Trang hai & gợi ý hôm nay (im lặng)"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
            manager.createNotificationChannel(quoteChannel)
            manager.createNotificationChannel(inspSound)
            manager.createNotificationChannel(inspVibrate)
            manager.createNotificationChannel(inspSilent)
        }
    }
}
