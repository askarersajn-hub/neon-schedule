package com.neon.schedule.data

import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

/** Одна пара. day: 1 = понедельник ... 7 = воскресенье; время в минутах от полуночи. */
data class Lesson(
    val id: String,
    val day: Int,
    val startMin: Int,
    val endMin: Int,
    val title: String,
    val type: String,
    val room: String,
    val note: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("day", day)
        put("start", startMin)
        put("end", endMin)
        put("title", title)
        put("type", type)
        put("room", room)
        put("note", note)
    }

    companion object {
        fun fromJson(o: JSONObject) = Lesson(
            id = o.getString("id"),
            day = o.getInt("day"),
            startMin = o.getInt("start"),
            endMin = o.getInt("end"),
            title = o.getString("title"),
            type = o.optString("type"),
            room = o.optString("room"),
            note = o.optString("note")
        )
    }
}

object Palette {
    val BG = 0xFF090D18.toInt()
    val CARD = 0xFF141D30.toInt()
    val CYAN = 0xFF00E5FF.toInt()
    val VIOLET = 0xFF9B5CFF.toInt()
    val WHITE = 0xFFFFFFFF.toInt()
    val GRAY = 0xFF8A94A8.toInt()
    val DIM = 0xFF5A6478.toInt()

    fun accent(index: Int) = if (index == 1) VIOLET else CYAN
    fun second(index: Int) = if (index == 1) CYAN else VIOLET
}

object Fmt {
    val DAYS_FULL = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
    val DAYS_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun time(min: Int): String = String.format(Locale.ROOT, "%02d:%02d", min / 60, min % 60)

    fun range(l: Lesson): String = "${time(l.startMin)}–${time(l.endMin)}"

    fun room(l: Lesson): String = if (l.room.isBlank()) "" else "каб. ${l.room}"

    fun date(d: LocalDate): String =
        String.format(Locale.ROOT, "%02d.%02d.%d", d.dayOfMonth, d.monthValue, d.year)

    fun join(vararg parts: String): String =
        parts.filter { it.isNotBlank() }.joinToString(" · ")

    /** Оставшееся время: ЧЧ:ММ:СС или ММ:СС. */
    fun countdown(ms: Long): String {
        val total = (ms.coerceAtLeast(0L) + 999L) / 1000L
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.ROOT, "%02d:%02d", m, s)
    }

    /** Разбор "ЧЧ:ММ" (также "Ч.ММ") в минуты; null, если формат неверный. */
    fun parseTime(raw: String): Int? {
        val parts = raw.trim().replace('.', ':').split(":")
        if (parts.size != 2) return null
        val h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
}
