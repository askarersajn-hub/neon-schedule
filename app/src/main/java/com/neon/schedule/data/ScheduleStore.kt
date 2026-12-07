package com.neon.schedule.data

import android.content.Context
import org.json.JSONArray

/** Локальное хранилище: расписание, задания, настройки, уже показанные уведомления. */
class ScheduleStore(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("neon_schedule", Context.MODE_PRIVATE)

    fun loadLessons(): List<Lesson> {
        val raw = prefs.getString(KEY_LESSONS, null) ?: return DefaultSchedule.lessons
        return try {
            val arr = JSONArray(raw)
            val defaults = DefaultSchedule.lessons.associateBy { it.id }
            (0 until arr.length()).map { i ->
                val l = Lesson.fromJson(arr.getJSONObject(i))
                // Старые сохранения (до появления учителей) дополняем именем из расписания по умолчанию
                if (l.teacher.isBlank()) l.copy(teacher = defaults[l.id]?.teacher ?: "") else l
            }
        } catch (e: Exception) {
            DefaultSchedule.lessons
        }
    }

    fun saveLessons(lessons: List<Lesson>) {
        val arr = JSONArray()
        lessons.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_LESSONS, arr.toString()).apply()
    }

    fun resetLessons() {
        prefs.edit().remove(KEY_LESSONS).apply()
    }

    fun loadHomework(): List<Homework> {
        val raw = prefs.getString(KEY_HOMEWORK, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Homework.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveHomework(list: List<Homework>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_HOMEWORK, arr.toString()).apply()
    }

    /** Индекс цветовой палитры (см. Palettes). */
    var palette: Int
        get() = prefs.getInt(KEY_PALETTE, 0)
        set(value) {
            prefs.edit().putInt(KEY_PALETTE, value).apply()
        }

    /** Индекс цвета виджетов (см. WidgetColors). */
    var widgetColor: Int
        get() = prefs.getInt(KEY_WIDGET_COLOR, WidgetColors.DEFAULT_INDEX)
            .coerceIn(0, WidgetColors.all.lastIndex)
        set(value) {
            prefs.edit().putInt(KEY_WIDGET_COLOR, value.coerceIn(0, WidgetColors.all.lastIndex)).apply()
        }

    /** За сколько дней до пары показывать задания: 1 или 2. */
    var leadDays: Int
        get() = prefs.getInt(KEY_LEAD, 1).coerceIn(1, 2)
        set(value) {
            prefs.edit().putInt(KEY_LEAD, value.coerceIn(1, 2)).apply()
        }

    fun posted(): MutableSet<String> =
        (prefs.getStringSet(KEY_POSTED, null) ?: emptySet()).toMutableSet()

    fun savePosted(keys: Set<String>) {
        prefs.edit().putStringSet(KEY_POSTED, keys.toSet()).apply()
    }

    private companion object {
        const val KEY_LESSONS = "lessons"
        const val KEY_HOMEWORK = "homework"
        const val KEY_PALETTE = "palette"
        const val KEY_WIDGET_COLOR = "widget_color"
        const val KEY_LEAD = "lead"
        const val KEY_POSTED = "posted"
    }
}
