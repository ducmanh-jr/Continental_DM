package com.dayspace.app.data.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.dayspace.app.data.database.AppSettingsEntity
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object DailyNotificationManager {
    private const val PREFS_NOTIF_STATE = "dayspace_notif_state"
    private const val KEY_NEXT_INSP_TRIGGER_MS = "next_inspiration_trigger_ms"
    private const val KEY_SCHEDULED_INTERVAL_MINS = "scheduled_interval_mins"
    private const val UNIQUE_PERIODIC_INSPIRATION_WORK = "dayspace_hourly_inspiration"
    private const val REQ_EVENING = 20301
    private const val REQ_MORNING = 7301
    private const val REQ_QUOTE_1 = 30830
    private const val REQ_QUOTE_2 = 31400
    private const val REQ_QUOTE_3 = 32030
    private const val REQ_INSPIRATION_INTERVAL = 34001
    private const val REQ_SLEEP_CHECK = 34002

    fun scheduleAll(
        context: Context,
        settings: AppSettingsEntity,
        forceReschedule: Boolean = false
    ) {
        runCatching {
            DailyReminderWorker.ensureChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            if (settings.dailyReminderEnabled) {
                val triggerAt = computeTriggerAtMillis(settings.dailyReminderHour, settings.dailyReminderMinute)
                scheduleExactOrIdle(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQ_EVENING,
                    type = DailyReminderWorker.TYPE_EVENING,
                    triggerAtMillis = triggerAt
                )
            } else {
                cancelAlarm(context, alarmManager, REQ_EVENING, DailyReminderWorker.TYPE_EVENING)
            }

            if (settings.morningReminderEnabled) {
                val triggerAt = computeTriggerAtMillis(settings.morningReminderHour, settings.morningReminderMinute)
                scheduleExactOrIdle(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQ_MORNING,
                    type = DailyReminderWorker.TYPE_MORNING,
                    triggerAtMillis = triggerAt
                )
            } else {
                cancelAlarm(context, alarmManager, REQ_MORNING, DailyReminderWorker.TYPE_MORNING)
            }

            if (settings.inspirationEnabled && settings.inspirationIntervalMinutes > 0) {
                listOf(
                    REQ_QUOTE_1 to DailyReminderWorker.TYPE_QUOTE_1,
                    REQ_QUOTE_2 to DailyReminderWorker.TYPE_QUOTE_2,
                    REQ_QUOTE_3 to DailyReminderWorker.TYPE_QUOTE_3
                ).forEach { (reqCode, type) ->
                    cancelAlarm(context, alarmManager, reqCode, type)
                }
                val prefs = context.getSharedPreferences(PREFS_NOTIF_STATE, Context.MODE_PRIVATE)
                val nowMs = System.currentTimeMillis()
                val existingTrigger = prefs.getLong(KEY_NEXT_INSP_TRIGGER_MS, 0L)
                val existingInterval = prefs.getInt(KEY_SCHEDULED_INTERVAL_MINS, -1)
                val intervalChanged = existingInterval != settings.inspirationIntervalMinutes
                val keepExisting = !forceReschedule && !intervalChanged && existingTrigger > nowMs + 60_000L

                val nextTrigger = if (keepExisting) {
                    existingTrigger
                } else {
                    computeNextIntervalMillis(
                        intervalMinutes = settings.inspirationIntervalMinutes,
                        quietHoursEnabled = settings.inspirationQuietHoursEnabled
                    ).also { computed ->
                        prefs.edit()
                            .putLong(KEY_NEXT_INSP_TRIGGER_MS, computed)
                            .putInt(KEY_SCHEDULED_INTERVAL_MINS, settings.inspirationIntervalMinutes)
                            .apply()
                    }
                }
                scheduleExactOrIdle(
                    context = context,
                    alarmManager = alarmManager,
                    requestCode = REQ_INSPIRATION_INTERVAL,
                    type = DailyReminderWorker.TYPE_INSPIRATION_INTERVAL,
                    triggerAtMillis = nextTrigger
                )
                schedulePeriodicInspirationWork(
                    context = context,
                    intervalMinutes = settings.inspirationIntervalMinutes,
                    replaceExisting = forceReschedule || intervalChanged
                )
            } else if (settings.inspirationEnabled) {
                cancelAlarm(context, alarmManager, REQ_INSPIRATION_INTERVAL, DailyReminderWorker.TYPE_INSPIRATION_INTERVAL)
                cancelPeriodicInspirationWork(context)
                // 3 daily motivational quote / reflection notifications (08:30, 14:00, 20:30)
                listOf(
                    Triple(REQ_QUOTE_1, DailyReminderWorker.TYPE_QUOTE_1, 8 to 30),
                    Triple(REQ_QUOTE_2, DailyReminderWorker.TYPE_QUOTE_2, 14 to 0),
                    Triple(REQ_QUOTE_3, DailyReminderWorker.TYPE_QUOTE_3, 20 to 30)
                ).forEach { (reqCode, type, hm) ->
                    scheduleExactOrIdle(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = reqCode,
                        type = type,
                        triggerAtMillis = computeTriggerAtMillis(hm.first, hm.second)
                    )
                }
            } else {
                cancelAlarm(context, alarmManager, REQ_INSPIRATION_INTERVAL, DailyReminderWorker.TYPE_INSPIRATION_INTERVAL)
                cancelPeriodicInspirationWork(context)
                listOf(
                    REQ_QUOTE_1 to DailyReminderWorker.TYPE_QUOTE_1,
                    REQ_QUOTE_2 to DailyReminderWorker.TYPE_QUOTE_2,
                    REQ_QUOTE_3 to DailyReminderWorker.TYPE_QUOTE_3
                ).forEach { (reqCode, type) ->
                    cancelAlarm(context, alarmManager, reqCode, type)
                }
            }

            // Always schedule a dedicated post-10PM sleep & phone-usage check at 22:15
            scheduleExactOrIdle(
                context = context,
                alarmManager = alarmManager,
                requestCode = REQ_SLEEP_CHECK,
                type = DailyReminderWorker.TYPE_SLEEP_CHECK,
                triggerAtMillis = computeTriggerAtMillis(22, 15)
            )
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        return DailyReminderWorker.showSystemNotification(
            context = context,
            title = "Continental DM · Thông báo thử",
            body = "Thông báo hệ thống đang hoạt động bình thường! Chạm để mở Nhật ký hôm nay.",
            dateKey = LocalDate.now().toString(),
            notifId = DailyReminderWorker.NOTIF_ID_TEST
        )
    }

    fun sendTestQuoteNotification(
        context: Context,
        soundMode: String = "SOUND_VIBRATE",
        contentMode: String = "BOTH"
    ): Boolean {
        val nowHour = java.time.LocalTime.now().hour
        val seed = (System.currentTimeMillis() / 1000L).toInt()
        return if (contentMode == "REFLECTION" || (contentMode == "BOTH" && seed % 2 == 1)) {
            val prompt = com.dayspace.app.domain.model.MotivationalQuotes.promptForHour(nowHour, seed)
            DailyReminderWorker.showReflectionNotification(
                context = context,
                question = prompt.questionVi,
                hint = prompt.hintVi,
                soundMode = soundMode,
                notifId = DailyReminderWorker.NOTIF_ID_QUOTE_1
            )
        } else {
            val quote = com.dayspace.app.domain.model.MotivationalQuotes.quoteForSlot(
                dayOfYear = LocalDate.now().dayOfYear,
                slotIndex = seed.mod(com.dayspace.app.domain.model.MotivationalQuotes.quotes.size)
            )
            DailyReminderWorker.showQuoteNotification(
                context = context,
                quote = quote,
                slotBadge = "✨ Cảm hứng · Trang hai",
                soundMode = soundMode,
                notifId = DailyReminderWorker.NOTIF_ID_QUOTE_1
            )
        }
    }

    private fun schedulePeriodicInspirationWork(
        context: Context,
        intervalMinutes: Int,
        replaceExisting: Boolean
    ) {
        val repeatMins = intervalMinutes.coerceAtLeast(15).toLong()
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(
            repeatMins,
            TimeUnit.MINUTES,
            15L,
            TimeUnit.MINUTES
        )
            .setInputData(workDataOf(DailyReminderWorker.KEY_REMINDER_TYPE to DailyReminderWorker.TYPE_INSPIRATION_INTERVAL))
            .build()
        val policy = if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_INSPIRATION_WORK,
            policy,
            request
        )
    }

    private fun cancelPeriodicInspirationWork(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_INSPIRATION_WORK)
    }

    private fun computeNextIntervalMillis(intervalMinutes: Int, quietHoursEnabled: Boolean): Long {
        val zone = ZoneId.systemDefault()
        val candidate = LocalDateTime.now(zone).plusMinutes(intervalMinutes.coerceAtLeast(15).toLong())
        if (!quietHoursEnabled) {
            return candidate.atZone(zone).toInstant().toEpochMilli()
        }
        val t = candidate.toLocalTime()
        val quietStart = LocalTime.of(22, 30)
        val quietEnd = LocalTime.of(7, 0)
        val adjusted = when {
            t >= quietStart -> candidate.toLocalDate().plusDays(1).atTime(quietEnd)
            t < quietEnd -> candidate.toLocalDate().atTime(quietEnd)
            else -> candidate
        }
        return adjusted.atZone(zone).toInstant().toEpochMilli()
    }

    fun showFocusCompleteNotification(context: Context, taskTitle: String, minutes: Int): Boolean {
        val label = taskTitle.ifBlank { "Deep Work" }
        return DailyReminderWorker.showSystemNotification(
            context = context,
            title = "Hoàn thành phiên Deep Work ($minutes phút)",
            body = "Đã ghi nhận thời gian tập trung cho: $label",
            dateKey = LocalDate.now().toString(),
            notifId = 20401
        )
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    private fun scheduleExactOrIdle(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        type: String,
        triggerAtMillis: Long
    ) {
        val pendingIntent = buildAlarmPendingIntent(context, requestCode, type)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            runCatching {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }.onFailure {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun cancelAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        type: String
    ) {
        val pendingIntent = buildAlarmPendingIntent(context, requestCode, type)
        alarmManager.cancel(pendingIntent)
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        requestCode: Int,
        type: String
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(DailyReminderWorker.KEY_REMINDER_TYPE, type)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun computeTriggerAtMillis(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))).withSecond(0).withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    internal fun computeDelayMillis(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        var target = now.with(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
    }
}
