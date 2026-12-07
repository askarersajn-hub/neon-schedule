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
import com.neon.schedule.notify.Notifier
import java.time.ZonedDateTime

object WidgetUpdater {
    const val ACTION_REFRESH = "com.neon.schedule.REFRESH"

    /**
     * Перерисовывает виджеты, показывает наступившие уведомления и ставит один будильник
     * на ближайшее событие (смена пары, уведомление или полночь). Обратный отсчёт считает
     * системный Chronometer, поэтому между событиями батарея почти не тратится.
     */
    fun updateAll(context: Context) {
        val app = context.applicationContext
        val now = ZonedDateTime.now()
        val store = ScheduleStore(app)
        val lessons = store.loadLessons()
        val state = ScheduleLogic.compute(lessons, now)
        val hw = ScheduleLogic.dueHomework(lessons, store.loadHomework(), now, store.leadDays)
            .filter { !it.done }

        val mgr = AppWidgetManager.getInstance(app)
        val small = mgr.getAppWidgetIds(ComponentName(app, SmallWidgetProvider::class.java))
        val large = mgr.getAppWidgetIds(ComponentName(app, LargeWidgetProvider::class.java))

        if (small.isNotEmpty()) {
            mgr.updateAppWidget(small, WidgetRenderer.small(app, state, store.widgetColor, hw))
        }
        if (large.isNotEmpty()) {
            mgr.updateAppWidget(large, WidgetRenderer.large(app, state, store.widgetColor, hw))
        }

        val nextNotification = Notifier.process(app, now)
        val trigger = listOfNotNull(state.refreshAtMillis + 300L, nextNotification).minOrNull() ?: return
        schedule(app, trigger)
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, WidgetRefreshReceiver::class.java).setAction(ACTION_REFRESH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun schedule(context: Context, triggerAtMillis: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context)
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

/** Срабатывает по будильнику, после перезагрузки, смены времени и обновления приложения. */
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
