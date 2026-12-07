package com.neon.schedule.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.neon.schedule.MainActivity
import com.neon.schedule.R
import com.neon.schedule.data.DueHomework
import com.neon.schedule.data.Fmt
import com.neon.schedule.data.Palettes
import com.neon.schedule.data.ScheduleLogic
import com.neon.schedule.data.ScheduleState
import com.neon.schedule.data.Status
import com.neon.schedule.data.StateTexts
import com.neon.schedule.data.texts

object WidgetRenderer {

    private val rowIds = intArrayOf(R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5)

    fun small(ctx: Context, s: ScheduleState, paletteIdx: Int, hw: List<DueHomework>): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_small)
        val t = s.texts()
        common(ctx, rv, s, t, paletteIdx)
        val short = Fmt.DAYS_SHORT[s.today.value - 1].uppercase()
        rv.setTextViewText(R.id.tv_status, "$short · ${t.status}")
        rv.setTextViewText(R.id.tv_next, Fmt.join(t.nextTitle, t.nextDetail))
        rv.setTextViewText(R.id.tv_hw, hwSummary(hw))
        return rv
    }

    fun large(ctx: Context, s: ScheduleState, paletteIdx: Int, hw: List<DueHomework>): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_large)
        val t = s.texts()
        val palette = Palettes.get(paletteIdx)
        common(ctx, rv, s, t, paletteIdx)

        rv.setTextViewText(R.id.tv_status, t.status)
        rv.setTextViewText(R.id.tv_day, Fmt.DAYS_FULL[s.today.value - 1])
        rv.setTextViewText(R.id.tv_label, t.label)
        rv.setTextViewText(R.id.tv_next, t.nextTitle)
        rv.setTextViewText(R.id.tv_next_detail, t.nextDetail)
        rv.setViewVisibility(R.id.tv_next_detail, if (t.nextDetail.isBlank()) View.GONE else View.VISIBLE)

        if (hw.isEmpty()) {
            rv.setTextViewText(R.id.tv_hw1, "Заданий на ближайшие дни нет")
            rv.setViewVisibility(R.id.tv_hw2, View.GONE)
        } else {
            rv.setTextViewText(R.id.tv_hw1, hwLine(hw[0]))
            rv.setViewVisibility(R.id.tv_hw2, View.VISIBLE)
            rv.setTextViewText(R.id.tv_hw2, if (hw.size > 1) hwLine(hw[1]) else "")
        }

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
                isToday && s.status == Status.LESSON && s.current?.id == l.id -> palette.primary
                isToday && s.secOfDay >= l.endMin * 60 -> 0xFF5A6478.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
            rv.setTextColor(id, color)
        }
        return rv
    }

    private fun hwLine(d: DueHomework): String =
        "${ScheduleLogic.dayLabel(d.daysUntil)} · ${d.lesson.title}: ${d.text}"

    private fun hwSummary(hw: List<DueHomework>): String {
        if (hw.isEmpty()) return "Заданий на ближайшие дни нет"
        val first = hw[0]
        val more = if (hw.size > 1) " (+${hw.size - 1})" else ""
        return "ДЗ · ${ScheduleLogic.dayLabel(first.daysUntil)}: ${first.lesson.title}$more"
    }

    private fun common(ctx: Context, rv: RemoteViews, s: ScheduleState, t: StateTexts, paletteIdx: Int) {
        val palette = Palettes.get(paletteIdx)
        val accent = palette.primary
        val second = palette.secondary

        rv.setTextViewText(R.id.tv_title, t.title)
        rv.setTextViewText(R.id.tv_detail, t.detail)

        val statusColor = when (s.status) {
            Status.LESSON -> accent
            Status.BREAK, Status.BEFORE -> second
            else -> 0xFF8A94A8.toInt()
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
