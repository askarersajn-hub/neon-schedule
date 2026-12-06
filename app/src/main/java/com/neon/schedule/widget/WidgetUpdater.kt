package com.neon.schedule.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.neon.schedule.data.ScheduleLogic
import com.neon.schedule.data.ScheduleStore
import java.time.ZonedDateTime

object WidgetUpdater {
    const val ACTION_REFRESH = "com.neon.schedule.REFRESH"

    /**
     * Перерисовывает все виджеты и ставит один будильник на ближайшую смену состояния
     * (конец пары / начало следующей / полночь). Между этими моментами обратный отсчёт
     * считает сама система (Chronometer), поэтому батарея почти не расходуется.
     */
    fun updateAll(context: Context) {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val store = ScheduleStore(app)
        val state = ScheduleLogic.compute(store.load(), ZonedDateTime.now())
        val accent = store.accent

        val small = mgr.getAppWidgetIds(ComponentName(app, SmallWidgetProvider::class.java))
        val large = mgr.getAppWidgetIds(ComponentName(app, LargeWidgetProvider::class.java))

        if (small.isNotEmpty()) {
            mgr.updateAppWidget(small, WidgetRenderer.small(app, state, accent))
        }
        if (large.isNotEmpty()) {
            mgr.updateAppWidget(large, WidgetRenderer.large(app, state, accent))
        }

        schedule(app, if (small.isEmpty() && large.isEmpty()) null else state.refreshAtMillis + 300L)
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, WidgetRefreshReceiver::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun schedule(context: Context, triggerAtMillis: Long?) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context)
        if (triggerAtMillis == null) {
            am.cancel(pi)
            return
        }
        try {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}

/** Срабатывает по будильнику, после перезагрузки, смены времени/часового пояса и обновления приложения. */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetUpdater.updateAll(context)
    }
}

open class BaseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.updateAll(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        WidgetUpdater.updateAll(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.updateAll(context)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdater.updateAll(context)
    }
}

class SmallWidgetProvider : BaseWidgetProvider()

class LargeWidgetProvider : BaseWidgetProvider()
