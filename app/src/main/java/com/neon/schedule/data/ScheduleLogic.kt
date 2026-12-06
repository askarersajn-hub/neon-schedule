package com.neon.schedule.data

import java.time.DayOfWeek
import java.time.ZonedDateTime

enum class Status { LESSON, BREAK, BEFORE, DONE, DAY_OFF }

data class ScheduleState(
    val status: Status,
    val today: DayOfWeek,
    val secOfDay: Int,
    val current: Lesson?,
    val next: Lesson?,
    val nextDay: DayOfWeek?,
    val afterNext: Lesson?,
    /** Момент (epoch millis), до которого идёт обратный отсчёт; null — отсчёта нет. */
    val countdownTargetMillis: Long?,
    /** Когда состояние изменится и виджет нужно перерисовать. */
    val refreshAtMillis: Long,
    val listDay: DayOfWeek,
    val listLessons: List<Lesson>,
    val todayHasLessons: Boolean
)

object ScheduleLogic {

    fun compute(all: List<Lesson>, now: ZonedDateTime): ScheduleState {
        val zone = now.zone
        val date = now.toLocalDate()
        val sec = now.toLocalTime().toSecondOfDay()
        val dow = now.dayOfWeek

        fun forDay(d: DayOfWeek) = all.filter { it.day == d.value }.sortedBy { it.startMin }
        fun millis(minute: Int) =
            date.atStartOfDay(zone).plusMinutes(minute.toLong()).toInstant().toEpochMilli()

        val midnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val today = forDay(dow)

        // Ближайшая пара в один из следующих дней
        var future: Lesson? = null
        var futureDay: DayOfWeek? = null
        for (i in 1..7) {
            val d = date.plusDays(i.toLong()).dayOfWeek
            val first = forDay(d).firstOrNull()
            if (first != null) {
                future = first
                futureDay = d
                break
            }
        }

        val listDay = if (today.isNotEmpty()) dow else (futureDay ?: dow)
        val listLessons = if (today.isNotEmpty()) today else futureDay?.let { forDay(it) }.orEmpty()

        val current = today.firstOrNull { sec >= it.startMin * 60 && sec < it.endMin * 60 }
        if (current != null) {
            val nxt = today.firstOrNull { it.startMin >= current.endMin }
            val target = millis(current.endMin)
            return ScheduleState(
                status = Status.LESSON,
                today = dow,
                secOfDay = sec,
                current = current,
                next = nxt ?: future,
                nextDay = if (nxt != null) dow else futureDay,
                afterNext = null,
                countdownTargetMillis = target,
                refreshAtMillis = target,
                listDay = listDay,
                listLessons = listLessons,
                todayHasLessons = true
            )
        }

        val upcoming = today.firstOrNull { it.startMin * 60 > sec }
        if (upcoming != null) {
            val target = millis(upcoming.startMin)
            val status = if (sec >= today.first().startMin * 60) Status.BREAK else Status.BEFORE
            return ScheduleState(
                status = status,
                today = dow,
                secOfDay = sec,
                current = null,
                next = upcoming,
                nextDay = dow,
                afterNext = today.firstOrNull { it.startMin >= upcoming.endMin },
                countdownTargetMillis = target,
                refreshAtMillis = target,
                listDay = listDay,
                listLessons = listLessons,
                todayHasLessons = true
            )
        }

        return ScheduleState(
            status = if (today.isNotEmpty()) Status.DONE else Status.DAY_OFF,
            today = dow,
            secOfDay = sec,
            current = null,
            next = future,
            nextDay = futureDay,
            afterNext = null,
            countdownTargetMillis = null,
            refreshAtMillis = midnight,
            listDay = listDay,
            listLessons = listLessons,
            todayHasLessons = today.isNotEmpty()
        )
    }
}

/** Готовые тексты для виджетов и экрана «Сегодня». */
data class StateTexts(
    val status: String,
    val title: String,
    val detail: String,
    val label: String,
    val nextTitle: String,
    val nextDetail: String
)

fun ScheduleState.texts(): StateTexts {
    fun whenOf(l: Lesson): String {
        val d = nextDay
        val prefix = if (d != null && d != today) Fmt.DAYS_SHORT[d.value - 1] else ""
        return Fmt.join(prefix, Fmt.time(l.startMin), Fmt.room(l), l.type)
    }

    return when (status) {
        Status.LESSON -> {
            val c = current!!
            val n = next
            StateTexts(
                status = "ИДЁТ ПАРА",
                title = c.title,
                detail = Fmt.join(Fmt.range(c), Fmt.room(c), c.type, c.note),
                label = "До конца пары",
                nextTitle = if (n != null) "Далее: ${n.title}" else "Далее: занятий нет",
                nextDetail = if (n != null) whenOf(n) else ""
            )
        }

        Status.BREAK, Status.BEFORE -> {
            val n = next!!
            val a = afterNext
            StateTexts(
                status = if (status == Status.BREAK) "ПЕРЕМЕНА" else "ДО НАЧАЛА ЗАНЯТИЙ",
                title = n.title,
                detail = Fmt.join(Fmt.range(n), Fmt.room(n), n.type, n.note),
                label = "До начала пары",
                nextTitle = if (a != null) "Затем: ${a.title}" else "Это последняя пара на сегодня",
                nextDetail = if (a != null) Fmt.join(Fmt.time(a.startMin), Fmt.room(a), a.type) else ""
            )
        }

        Status.DONE, Status.DAY_OFF -> {
            val done = status == Status.DONE
            val weekend = today.value >= 6
            val n = next
            StateTexts(
                status = when {
                    done -> "ЗАНЯТИЙ БОЛЬШЕ НЕТ"
                    weekend -> "ВЫХОДНОЙ"
                    else -> "СЕГОДНЯ ПАР НЕТ"
                },
                title = when {
                    done -> "Занятий больше нет"
                    weekend -> "Выходной"
                    else -> "Пар нет"
                },
                detail = if (done) "На сегодня всё" else "Отдыхайте",
                label = "",
                nextTitle = if (n != null) "Ближайшая: ${n.title}" else "Расписание пусто",
                nextDetail = if (n != null) whenOf(n) else ""
            )
        }
    }
}
