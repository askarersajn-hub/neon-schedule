package com.neon.schedule.data

import android.content.Context
import org.json.JSONArray

/** Локальное хранилище расписания и настроек (SharedPreferences + JSON). */
class ScheduleStore(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("neon_schedule", Context.MODE_PRIVATE)

    fun load(): List<Lesson> {
        val raw = prefs.getString(KEY_LESSONS, null) ?: return DefaultSchedule.lessons
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { Lesson.fromJson(arr.getJSONObject(it)) }
        } catch (e: Exception) {
            DefaultSchedule.lessons
        }
    }

    fun save(lessons: List<Lesson>) {
        val arr = JSONArray()
        lessons.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_LESSONS, arr.toString()).apply()
    }

    fun reset() {
        prefs.edit().remove(KEY_LESSONS).apply()
    }

    /** 0 — неоново-голубой, 1 — фиолетовый. */
    var accent: Int
        get() = prefs.getInt(KEY_ACCENT, 0)
        set(value) {
            prefs.edit().putInt(KEY_ACCENT, value).apply()
        }

    private companion object {
        const val KEY_LESSONS = "lessons"
        const val KEY_ACCENT = "accent"
    }
}
