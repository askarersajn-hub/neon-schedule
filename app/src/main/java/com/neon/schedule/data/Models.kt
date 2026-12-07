package com.neon.schedule.data

import org.json.JSONObject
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
    val teacher: String = "",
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
        put("teacher", teacher)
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
            teacher = o.optString("teacher"),
            note = o.optString("note")
        )
    }
}

/**
 * Домашнее задание по предмету (паре). Срок — ближайшее занятие этой пары.
 * doneFor — дата занятия (yyyy-MM-dd), для которой задание отмечено выполненным.
 */
data class Homework(val lessonId: String, val text: String, val doneFor: String = "") {
    fun toJson(): JSONObject = JSONObject().apply {
        put("lessonId", lessonId)
        put("text", text)
        put("doneFor", doneFor)
    }

    companion object {
        fun fromJson(o: JSONObject) = Homework(
            lessonId = o.getString("lessonId"),
            text = o.getString("text"),
            doneFor = o.optString("doneFor")
        )
    }
}

data class PaletteColors(val name: String, val primary: Int, val secondary: Int)

object Palettes {
    val all: List<PaletteColors> = listOf(
        PaletteColors("Neon", 0xFF00E5FF.toInt(), 0xFF9B5CFF.toInt()),
        PaletteColors("Sunset", 0xFFFF8A3D.toInt(), 0xFFFF3D7F.toInt()),
        PaletteColors("Mint", 0xFF2EFFA5.toInt(), 0xFF00B3FF.toInt()),
        PaletteColors("Gold", 0xFFFFD166.toInt(), 0xFFEF476F.toInt())
    )

    fun get(index: Int): PaletteColors = all.getOrElse(index) { all[0] }
}

/** Цвет оформления виджетов (акценты, рамка, таймер). */
data class WidgetColor(val name: String, val color: Int) {
    /** Светлый оттенок для второстепенных акцентных надписей. */
    val soft: Int get() = blend(color, 0xFFFFFFFF.toInt(), 0.35f)

    /** Тот же цвет с заданной прозрачностью (0..255). */
    fun withAlpha(alpha: Int): Int = (color and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

    private fun blend(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int): Int {
            val x = (a shr shift) and 0xFF
            val y = (b shr shift) and 0xFF
            return (x + (y - x) * t).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}

object WidgetColors {
    val all: List<WidgetColor> = listOf(
        WidgetColor("Фиолетовый", 0xFF9B5CFF.toInt()),
        WidgetColor("Циан", 0xFF00E5FF.toInt()),
        WidgetColor("Изумрудный", 0xFF10E58A.toInt()),
        WidgetColor("Янтарный", 0xFFFFB300.toInt()),
        WidgetColor("Коралловый", 0xFFFF6B5E.toInt()),
        WidgetColor("Розовый", 0xFFFF4DA6.toInt()),
        WidgetColor("Синий", 0xFF4D8DFF.toInt()),
        WidgetColor("Лаймовый", 0xFFB6F23A.toInt())
    )

    /** Циан — как было раньше у виджетов. */
    const val DEFAULT_INDEX = 1

    fun get(index: Int): WidgetColor = all.getOrElse(index) { all[DEFAULT_INDEX] }
}

object Fmt {
    val DAYS_FULL = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
    val DAYS_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    fun time(min: Int): String = String.format(Locale.ROOT, "%02d:%02d", min / 60, min % 60)

    fun range(l: Lesson): String = "${time(l.startMin)}–${time(l.endMin)}"

    fun room(l: Lesson): String = if (l.room.isBlank()) "" else "каб. ${l.room}"

    fun join(vararg parts: String): String =
        parts.filter { it.isNotBlank() }.joinToString(" · ")

    /** Оставшееся время: Ч:ММ:СС или ММ:СС. */
    fun countdown(ms: Long): String {
        val total = (ms.coerceAtLeast(0L) + 999L) / 1000L
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.ROOT, "%02d:%02d", m, s)
    }

    /** Разбор "ЧЧ:ММ" в минуты; null, если формат неверный. */
    fun parseTime(raw: String): Int? {
        val parts = raw.trim().replace('.', ':').split(":")
        if (parts.size != 2) return null
        val h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
}
