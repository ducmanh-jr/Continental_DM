package com.dayspace.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.dayspace.app.MainActivity
import com.dayspace.app.R
import com.dayspace.app.data.storage.ApexBehavioralStorage
import com.dayspace.app.data.storage.WidgetSnapshotData

object WidgetDeepLinkActions {
    const val EXTRA_WIDGET_ACTION = "extra_widget_action"
    const val ACTION_OPEN_FLOW = "OPEN_FLOW_10"
    const val ACTION_OPEN_EVENING_CLOSURE = "OPEN_EVENING_CLOSURE"
    const val ACTION_OPEN_PLANS = "OPEN_PLANS"
}

private fun createActionPendingIntent(
    context: Context,
    requestCode: Int,
    action: String?
): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        if (action != null) {
            putExtra(WidgetDeepLinkActions.EXTRA_WIDGET_ACTION, action)
        }
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

fun refreshAllContinentalWidgets(context: Context) {
    runCatching {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val snapshot = ApexBehavioralStorage.loadWidgetSnapshot(context)

        val pulseIds = manager.getAppWidgetIds(ComponentName(context, ContinentalPulseWidgetProvider::class.java))
        if (pulseIds.isNotEmpty()) {
            ContinentalPulseWidgetProvider.updateWidgets(context, manager, pulseIds, snapshot)
        }

        val taskIds = manager.getAppWidgetIds(ComponentName(context, ContinentalTasksWidgetProvider::class.java))
        if (taskIds.isNotEmpty()) {
            ContinentalTasksWidgetProvider.updateWidgets(context, manager, taskIds, snapshot)
        }
    }
}

class ContinentalPulseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = ApexBehavioralStorage.loadWidgetSnapshot(context)
        updateWidgets(context, appWidgetManager, appWidgetIds, snapshot)
    }

    companion object {
        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            snapshot: WidgetSnapshotData
        ) {
            val isEn = snapshot.isEnglish
            val moodText = if (isEn) snapshot.moodLabelEn else snapshot.moodLabelVi
            val capsuleNote = snapshot.nextCapsuleDays?.let { days ->
                if (isEn) " · ⏳${days}d" else " · ⏳${days}n"
            }.orEmpty()

            appWidgetIds.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_continental_pulse).apply {
                    setTextViewText(R.id.widget_pulse_percent, "${snapshot.progressPercent}%")
                    setTextViewText(R.id.widget_pulse_streak, "🔥 ${snapshot.topStreak}")
                    setTextViewText(R.id.widget_pulse_mood, "$moodText$capsuleNote")
                    setTextViewText(R.id.widget_pulse_btn_flow, if (isEn) "Flow 10m" else "Flow 10p")
                    setTextViewText(R.id.widget_pulse_btn_close, if (isEn) "Close Day" else "Khép ngày")

                    setOnClickPendingIntent(
                        R.id.widget_pulse_root,
                        createActionPendingIntent(context, 4101, null)
                    )
                    setOnClickPendingIntent(
                        R.id.widget_pulse_btn_flow,
                        createActionPendingIntent(context, 4102, WidgetDeepLinkActions.ACTION_OPEN_FLOW)
                    )
                    setOnClickPendingIntent(
                        R.id.widget_pulse_btn_close,
                        createActionPendingIntent(context, 4103, WidgetDeepLinkActions.ACTION_OPEN_EVENING_CLOSURE)
                    )
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}

class ContinentalTasksWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = ApexBehavioralStorage.loadWidgetSnapshot(context)
        updateWidgets(context, appWidgetManager, appWidgetIds, snapshot)
    }

    companion object {
        fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            snapshot: WidgetSnapshotData
        ) {
            val isEn = snapshot.isEnglish
            val tasks = snapshot.topTasks
            appWidgetIds.forEach { appWidgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_continental_tasks).apply {
                    setTextViewText(
                        R.id.widget_tasks_header,
                        if (isEn) "Priority Tasks Today" else "Nhiệm vụ ưu tiên hôm nay"
                    )
                    setTextViewText(
                        R.id.widget_tasks_btn_flow,
                        if (isEn) "▶ Flow 10m" else "▶ Flow 10p"
                    )

                    val slotIds = listOf(R.id.widget_task_1, R.id.widget_task_2, R.id.widget_task_3)
                    if (tasks.isEmpty()) {
                        setViewVisibility(R.id.widget_task_1, View.VISIBLE)
                        setTextViewText(
                            R.id.widget_task_1,
                            if (isEn) "✓ All priority loops look clear today" else "✓ Hôm nay nhẹ nhàng — sẵn sàng Khép ngày"
                        )
                        setViewVisibility(R.id.widget_task_2, View.GONE)
                        setViewVisibility(R.id.widget_task_3, View.GONE)
                    } else {
                        slotIds.forEachIndexed { idx, viewId ->
                            val item = tasks.getOrNull(idx)
                            if (item != null) {
                                setViewVisibility(viewId, View.VISIBLE)
                                setTextViewText(viewId, "• $item")
                            } else {
                                setViewVisibility(viewId, View.GONE)
                            }
                        }
                    }

                    setTextViewText(
                        R.id.widget_tasks_footer,
                        if (isEn) {
                            "Daily momentum: ${snapshot.progressPercent}% · Streak 🔥 ${snapshot.topStreak}"
                        } else {
                            "Tiến độ hôm nay: ${snapshot.progressPercent}% · Chuỗi 🔥 ${snapshot.topStreak}"
                        }
                    )

                    setOnClickPendingIntent(
                        R.id.widget_tasks_root,
                        createActionPendingIntent(context, 4201, WidgetDeepLinkActions.ACTION_OPEN_PLANS)
                    )
                    setOnClickPendingIntent(
                        R.id.widget_tasks_btn_flow,
                        createActionPendingIntent(context, 4202, WidgetDeepLinkActions.ACTION_OPEN_FLOW)
                    )
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
