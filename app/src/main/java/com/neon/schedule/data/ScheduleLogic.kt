package com.neon.schedule.data

import java.time.DayOfWeek
import java.time.LocalDate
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

/** Задание, которое нужно показать: к ближайшему занятию пары. */
data class DueHomework(
    val lesson: Lesson,
    val text: String,
    val date: LocalDate,
    val daysUntil: Int,
    val done: Boolean
)

object Occurrence {
    /** Через сколько дней ближайшее занятие пары (0 — сегодня, ещё не закончилось). */
    fun daysUntil(lesson: Lesson, now: ZonedDateTime): Int {
        var d = (lesson.day - now.dayOfWeek.value + 7) % 7
        if (d == 0 && now.toLocalTime().toSecondOfDay() >= lesson.endMin * 60) d = 7
        return d
    }
}

object ScheduleLogic {

    private fun forDay(all: List<Lesson>, d: DayOfWeek): List<Lesson> =
        all.filter { it.day == d.value }.sortedBy { it.startMin }

    fun compute(all: List<Lesson>, now: ZonedDateTime): ScheduleState {
        val zone = now.zone
        val date = now.toLocalDate()
        val sec = now.toLocalTime().toSecondOfDay()
        val dow = now.dayOfWeek
        val today = forDay(all, dow)
        val midnight = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

        fun millis(minute: Int): Long =
            date.atStartOfDay(zone).plusMinutes(minute.toLong()).toInstant().toEpochMilli()

        var future: Lesson? = null
        var futureDay: DayOfWeek? = null
        for (i in 1..7) {
            val d = date.plusDays(i.toLong()).dayOfWeek
            val first = forDay(all, d).firstOrNull()
            if (first != null) {
                future = first
                futureDay = d
                break
            }
        }
        val nextFuture: Lesson? = future
        val nextFutureDay: DayOfWeek? = futureDay

        val listDay: DayOfWeek = if (today.isNotEmpty()) dow else (nextFutureDay ?: dow)
        val listLessons: List<Lesson> = when {
            today.isNotEmpty() -> today
            nextFutureDay != null -> forDay(all, nextFutureDay)
            else -> emptyList()
        }

        val current = today.firstOrNull { sec >= it.startMin * 60 && sec < it.endMin * 60 }
        if (current != null) {
            val nxt = today.firstOrNull { it.startMin >= current.endMin }
            val target = millis(current.endMin)
            return ScheduleState(
                status = Status.LESSON,
                today = dow,
                secOfDay = sec,
                current = current,
                next = nxt ?: nextFuture,
                nextDay = if (nxt != null) dow else nextFutureDay,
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
            val status = if (today.isNotEmpty() && sec >= today.first().startMin * 60) Status.BREAK else Status.BEFORE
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
            next = nextFuture,
            nextDay = nextFutureDay,
            afterNext = null,
            countdownTargetMillis = null,
            refreshAtMillis = midnight,
            listDay = listDay,
            listLessons = listLessons,
            todayHasLessons = today.isNotEmpty()
        )
    }

    /** Задания, которые нужно показать сейчас: ближайшее занятие пары — не дальше lead дней. */
    fun dueHomework(
        lessons: List<Lesson>,
        homework: List<Homework>,
        now: ZonedDateTime,
        lead: Int
    ): List<DueHomework> {
        val byId = lessons.associateBy { it.id }
        val result = mutableListOf<DueHomework>()
        for (hw in homework) {
            if (hw.text.isBlank()) continue
            val lesson = byId[hw.lessonId] ?: continue
            val days = Occurrence.daysUntil(lesson, now)
            if (days > lead) continue
            val date = now.toLocalDate().plusDays(days.toLong())
            result += DueHomework(lesson, hw.text, date, days, hw.doneFor == date.toString())
        }
        return result.sortedWith(compareBy({ it.daysUntil }, { it.lesson.startMin }))
    }

    fun dayLabel(days: Int): String = when (days) {
        0 -> "Сегодня"
        1 -> "Завтра"
        else -> "Через $days дн."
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
        return Fmt.join(prefix, Fmt.time(l.startMin), Fmt.room(l), l.teacher)
    }

    return when (status) {
        Status.LESSON -> {
            val c = current!!
            val n = next
            StateTexts(
                status = "ИДЁТ ПАРА",
                title = c.title,
                detail = Fmt.join(Fmt.range(c), Fmt.room(c), c.teacher),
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
                detail = Fmt.join(Fmt.range(n), Fmt.room(n), n.teacher),
                label = "До начала пары",
                nextTitle = if (a != null) "Затем: ${a.title}" else "Это последняя пара на сегодня",
                nextDetail = if (a != null) Fmt.join(Fmt.time(a.startMin), Fmt.room(a), a.teacher) else ""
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
