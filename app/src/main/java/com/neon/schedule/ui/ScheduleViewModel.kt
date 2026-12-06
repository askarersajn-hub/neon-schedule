package com.neon.schedule.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import com.neon.schedule.data.Lesson
import com.neon.schedule.data.ScheduleStore
import com.neon.schedule.widget.WidgetUpdater

class ScheduleViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ScheduleStore(app)

    var lessons by mutableStateOf(store.load())
        private set

    var accentIndex by mutableIntStateOf(store.accent)
        private set

    /** Увеличивается при возврате в приложение — чтобы экран настроек перечитал разрешения. */
    var resumeTick by mutableIntStateOf(0)
        private set

    val accent: Color get() = if (accentIndex == 1) Neon.Violet else Neon.Cyan
    val accent2: Color get() = if (accentIndex == 1) Neon.Cyan else Neon.Violet

    fun upsert(lesson: Lesson) {
        lessons = (lessons.filterNot { it.id == lesson.id } + lesson)
            .sortedWith(compareBy({ it.day }, { it.startMin }))
        persist()
    }

    fun delete(id: String) {
        lessons = lessons.filterNot { it.id == id }
        persist()
    }

    fun resetToDefault() {
        store.reset()
        lessons = store.load()
        WidgetUpdater.updateAll(getApplication())
    }

    fun setAccent(index: Int) {
        accentIndex = index
        store.accent = index
        WidgetUpdater.updateAll(getApplication())
    }

    fun bumpResume() {
        resumeTick++
    }

    private fun persist() {
        store.save(lessons)
        WidgetUpdater.updateAll(getApplication())
    }
}
