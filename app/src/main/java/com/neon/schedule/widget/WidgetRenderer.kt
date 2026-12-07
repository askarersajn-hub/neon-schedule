package com.neon.schedule.widget

import android.app.PendingIntent
import android.content.Context
import android.content.res.ColorStateList
import android.content.Intent
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.neon.schedule.MainActivity
import com.neon.schedule.R
import com.neon.schedule.data.DueHomework
import com.neon.schedule.data.Fmt
import com.neon.schedule.data.ScheduleLogic
import com.neon.schedule.data.ScheduleState
import com.neon.schedule.data.Status
import com.neon.schedule.data.StateTexts
import com.neon.schedule.data.WidgetColor
import com.neon.schedule.data.WidgetColors
import com.neon.schedule.data.texts

object WidgetRenderer {

    private val rowIds = intArrayOf(R.id.row1, R.id.row2, R.id.row3, R.id.row4, R.id.row5)
    private val rowDotIds = intArrayOf(R.id.row1_dot, R.id.row2_dot, R.id.row3_dot, R.id.row4_dot, R.id.row5_dot)
    private val rowTimeIds = intArrayOf(R.id.row1_time, R.id.row2_time, R.id.row3_time, R.id.row4_time, R.id.row5_time)
    private val rowTitleIds = intArrayOf(R.id.row1_title, R.id.row2_title, R.id.row3_title, R.id.row4_title, R.id.row5_title)
    private val rowRoomIds = intArrayOf(R.id.row1_room, R.id.row2_room, R.id.row3_room, R.id.row4_room, R.id.row5_room)

    private const val GRAY = 0xFF8A94A8.toInt()
    private const val DIM = 0xFF5A6478.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    /** Компактный виджет 4×2. [colorIdx] — индекс цвета виджета (WidgetColors). */
    fun small(ctx: Context, s: ScheduleState, colorIdx: Int, hw: List<DueHomework>): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_small)
        val t = s.texts()
        val wc = WidgetColors.get(colorIdx)
        common(ctx, rv, s, t, wc)

        val idle = s.status == Status.DONE || s.status == Status.DAY_OFF
        val short = Fmt.DAYS_SHORT[s.today.value - 1].uppercase()
        rv.setTextViewText(R.id.tv_status, "$short · ${t.status}")
        rv.setTextViewText(R.id.tv_title, t.title)
        rv.setTextViewText(R.id.tv_detail, t.detail)

        rv.setTextColor(R.id.tv_next, wc.soft)
        rv.setColorStateList(R.id.next_wash, "setBackgroundTintList", tint(wc.withAlpha(0x1C)))
        rv.setColorStateList(R.id.next_bar, "setBackgroundTintList", tint(wc.color))

        if (idle) {
            // Пары закончились: крупнее шрифты, без обрезания, две строки под ближайшую пару.
            rv.setTextViewTextSize(R.id.tv_title, TypedValue.COMPLEX_UNIT_SP, 22f)
            rv.setInt(R.id.tv_title, "setMaxLines", 2)
            rv.setTextViewTextSize(R.id.tv_detail, TypedValue.COMPLEX_UNIT_SP, 14f)
            rv.setInt(R.id.tv_detail, "setMaxLines", 2)

            rv.setTextViewText(R.id.tv_next, t.nextTitle)
            rv.setTextViewTextSize(R.id.tv_next, TypedValue.COMPLEX_UNIT_SP, 15f)
            rv.setInt(R.id.tv_next, "setMaxLines", 2)

            rv.setTextViewText(R.id.tv_next_detail, t.nextDetail)
            rv.setTextViewTextSize(R.id.tv_next_detail, TypedValue.COMPLEX_UNIT_SP, 13f)
            rv.setViewVisibility(R.id.tv_next_detail, if (t.nextDetail.isBlank()) View.GONE else View.VISIBLE)

            rv.setTextViewTextSize(R.id.tv_hw, TypedValue.COMPLEX_UNIT_SP, 13f)
            rv.setInt(R.id.tv_hw, "setMaxLines", 2)
        } else {
            // Активные состояния: прежняя компактная раскладка (одна строка «Далее: … · детали»).
            rv.setTextViewTextSize(R.id.tv_title, TypedValue.COMPLEX_UNIT_SP, 17f)
            rv.setInt(R.id.tv_title, "setMaxLines", 1)
            rv.setTextViewTextSize(R.id.tv_detail, TypedValue.COMPLEX_UNIT_SP, 12f)
            rv.setInt(R.id.tv_detail, "setMaxLines", 1)

            rv.setTextViewText(R.id.tv_next, Fmt.join(t.nextTitle, t.nextDetail))
            rv.setTextViewTextSize(R.id.tv_next, TypedValue.COMPLEX_UNIT_SP, 12f)
            rv.setInt(R.id.tv_next, "setMaxLines", 1)
            rv.setViewVisibility(R.id.tv_next_detail, View.GONE)

            rv.setTextViewTextSize(R.id.tv_hw, TypedValue.COMPLEX_UNIT_SP, 11f)
            rv.setInt(R.id.tv_hw, "setMaxLines", 1)
        }
        rv.setTextViewText(R.id.tv_hw, hwSummary(hw))
        return rv
    }

    /** Большой виджет 4×4. [colorIdx] — индекс цвета виджета (WidgetColors). */
    fun large(ctx: Context, s: ScheduleState, colorIdx: Int, hw: List<DueHomework>): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_large)
        val t = s.texts()
        val wc = WidgetColors.get(colorIdx)
        common(ctx, rv, s, t, wc)

        rv.setTextViewText(R.id.tv_status, t.status)
        rv.setTextViewText(R.id.tv_title, t.title)
        rv.setTextViewText(R.id.tv_detail, t.detail)
        rv.setTextViewText(R.id.tv_day, Fmt.DAYS_FULL[s.today.value - 1])
        rv.setTextViewText(R.id.tv_label, t.label)
        rv.setTextViewText(R.id.tv_next, t.nextTitle)
        rv.setTextViewText(R.id.tv_next_detail, t.nextDetail)
        rv.setViewVisibility(R.id.tv_next_detail, if (t.nextDetail.isBlank()) View.GONE else View.VISIBLE)

        // Акценты большого виджета
        rv.setTextColor(R.id.tv_next, wc.soft)
        rv.setColorStateList(R.id.hero_wash, "setBackgroundTintList", tint(wc.withAlpha(0x22)))
        rv.setColorStateList(R.id.hero_stroke, "setBackgroundTintList", tint(wc.withAlpha(0x88)))
        rv.setColorStateList(R.id.next_bar, "setBackgroundTintList", tint(wc.color))
        rv.setColorStateList(R.id.list_divider, "setBackgroundTintList", tint(wc.withAlpha(0x55)))

        val countdown = s.countdownTargetMillis != null
        rv.setViewVisibility(
            R.id.row_countdown,
            if (countdown || t.label.isNotBlank()) View.VISIBLE else View.GONE
        )

        if (hw.isEmpty()) {
            rv.setTextViewText(R.id.tv_hw1, "Заданий на ближайшие дни нет")
            rv.setTextColor(R.id.tv_hw1, GRAY)
            rv.setViewVisibility(R.id.tv_hw2, View.GONE)
        } else {
            rv.setTextViewText(R.id.tv_hw1, hwLine(hw[0]))
            rv.setTextColor(R.id.tv_hw1, WHITE)
            if (hw.size > 1) {
                rv.setViewVisibility(R.id.tv_hw2, View.VISIBLE)
                rv.setTextViewText(R.id.tv_hw2, hwLine(hw[1]))
            } else {
                rv.setViewVisibility(R.id.tv_hw2, View.GONE)
            }
        }

        val header = when {
            s.listLessons.isEmpty() -> "РАСПИСАНИЕ ПУСТО"
            s.todayHasLessons -> "РАСПИСАНИЕ НА СЕГОДНЯ"
            else -> "БЛИЖАЙШИЙ ДЕНЬ: ${Fmt.DAYS_FULL[s.listDay.value - 1].uppercase()}"
        }
        rv.setTextViewText(R.id.tv_list_header, header)
        rv.setTextColor(R.id.tv_list_header, wc.soft)

        val isToday = s.todayHasLessons && s.listDay == s.today
        for (i in rowIds.indices) {
            val l = s.listLessons.getOrNull(i)
            if (l == null) {
                rv.setViewVisibility(rowIds[i], View.GONE)
                continue
            }
            rv.setViewVisibility(rowIds[i], View.VISIBLE)
            val current = isToday && s.status == Status.LESSON && s.current?.id == l.id
            val past = isToday && s.secOfDay >= l.endMin * 60

            rv.setTextViewText(rowTimeIds[i], Fmt.time(l.startMin))
            rv.setTextViewText(rowTitleIds[i], l.title)
            rv.setTextViewText(rowRoomIds[i], l.room)
            rv.setViewVisibility(rowRoomIds[i], if (l.room.isBlank()) View.GONE else View.VISIBLE)

            val main = when {
                current -> wc.color
                past -> DIM
                else -> WHITE
            }
            rv.setTextColor(rowTimeIds[i], if (current) wc.color else if (past) DIM else wc.soft)
            rv.setTextColor(rowTitleIds[i], main)
            rv.setTextColor(rowRoomIds[i], if (current) wc.soft else if (past) DIM else GRAY)

            val dot = when {
                current -> wc.color
                past -> 0x335A6478
                else -> wc.withAlpha(0x66)
            }
            rv.setColorStateList(rowDotIds[i], "setBackgroundTintList", tint(dot))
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

    private fun tint(color: Int): ColorStateList = ColorStateList.valueOf(color)

    /** Общая часть обоих виджетов: цвет рамки, свечения, статуса, таймера и нажатие. */
    private fun common(ctx: Context, rv: RemoteViews, s: ScheduleState, t: StateTexts, wc: WidgetColor) {
        // Рамка и мягкое свечение сверху — цветом виджета
        rv.setColorStateList(R.id.w_border, "setBackgroundTintList", tint(wc.withAlpha(0x99)))
        rv.setColorStateList(R.id.w_glow, "setBackgroundTintList", tint(wc.withAlpha(0xFF)))

        val idle = s.status == Status.DONE || s.status == Status.DAY_OFF
        rv.setTextColor(R.id.tv_status, if (idle) wc.soft else wc.color)
        rv.setColorStateList(R.id.st_dot, "setBackgroundTintList", tint(if (idle) DIM else wc.color))
        rv.setTextColor(R.id.chrono, wc.color)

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
