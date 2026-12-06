package com.neon.schedule.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.neon.schedule.MainActivity
import com.neon.schedule.R
import com.neon.schedule.data.Fmt
import com.neon.schedule.data.Palette
import com.neon.schedule.data.ScheduleState
import com.neon.schedule.data.Status
import com.neon.schedule.data.StateTexts
import com.neon.schedule.data.texts

object WidgetRenderer {

    private val rowIds = intArrayOf(
        R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5, R.id.row6, R.id.row7
    )

    fun small(ctx: Context, s: ScheduleState, accentIdx: Int): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_small)
        val t = s.texts()
        common(ctx, rv, s, t, accentIdx)
        val short = Fmt.DAYS_SHORT[s.today.value - 1].uppercase()
        rv.setTextViewText(R.id.tv_status, "$short · ${t.status}")
        rv.setTextViewText(R.id.tv_next, Fmt.join(t.nextTitle, t.nextDetail))
        return rv
    }

    fun large(ctx: Context, s: ScheduleState, accentIdx: Int): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_large)
        val t = s.texts()
        val accent = Palette.accent(accentIdx)
        common(ctx, rv, s, t, accentIdx)

        rv.setTextViewText(R.id.tv_status, t.status)
        rv.setTextViewText(R.id.tv_day, Fmt.DAYS_FULL[s.today.value - 1])
        rv.setTextViewText(R.id.tv_label, t.label)
        rv.setTextViewText(R.id.tv_next, t.nextTitle)
        rv.setTextViewText(R.id.tv_next_detail, t.nextDetail)
        rv.setViewVisibility(R.id.tv_next_detail, if (t.nextDetail.isBlank()) View.GONE else View.VISIBLE)

        val header = when {
            s.listLessons.isEmpty() -> "РАСПИСАНИЕ ПУСТО"
            s.todayHasLessons -> "РАСПИСАНИЕ НА СЕГОДНЯ"
            else -> "БЛИЖАЙШИЙ ДЕНЬ: ${Fmt.DAYS_FULL[s.listDay.value - 1].uppercase()}"
        }
        rv.setTextViewText(R.id.tv_list_header, header)

        val isToday = s.todayHasLessons && s.listDay == s.today
        for (i in rowIds.indices) {
            val id = rowIds[i]
            val l = s.listLessons.getOrNull(i)
            if (l == null) {
                rv.setViewVisibility(id, View.GONE)
                continue
            }
            rv.setViewVisibility(id, View.VISIBLE)
            val room = if (l.room.isBlank()) "" else " · ${l.room}"
            rv.setTextViewText(id, "${Fmt.time(l.startMin)}  ${l.title}$room")
            val color = when {
                isToday && s.status == Status.LESSON && s.current?.id == l.id -> accent
                isToday && s.secOfDay >= l.endMin * 60 -> Palette.DIM
                else -> Palette.WHITE
            }
            rv.setTextColor(id, color)
        }
        return rv
    }

    private fun common(ctx: Context, rv: RemoteViews, s: ScheduleState, t: StateTexts, accentIdx: Int) {
        val accent = Palette.accent(accentIdx)
        val second = Palette.second(accentIdx)

        rv.setTextViewText(R.id.tv_title, t.title)
        rv.setTextViewText(R.id.tv_detail, t.detail)

        val statusColor = when (s.status) {
            Status.LESSON -> accent
            Status.BREAK, Status.BEFORE -> second
            else -> Palette.GRAY
        }
        rv.setTextColor(R.id.tv_status, statusColor)
        rv.setTextColor(R.id.chrono, accent)

        // Chronometer тикает на стороне системы — виджет не нужно обновлять каждую секунду.
        val target = s.countdownTargetMillis
        if (target != null) {
            val base = SystemClock.elapsedRealtime() + (target - System.currentTimeMillis())
            rv.setChronometerCountDown(R.id.chrono, true)
            rv.setChronometer(R.id.chrono, base, null, true)
            rv.setViewVisibility(R.id.chrono, View.VISIBLE)
        } else {
            rv.setChronometer(R.id.chrono, SystemClock.elapsedRealtime(), null, false)
            rv.setViewVisibility(R.id.chrono, View.GONE)
        }

        val open = PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        rv.setOnClickPendingIntent(R.id.widget_root, open)
    }
}
