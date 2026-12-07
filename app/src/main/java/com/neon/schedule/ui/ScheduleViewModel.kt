package com.neon.schedule.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import com.neon.schedule.data.Homework
import com.neon.schedule.data.Lesson
import com.neon.schedule.data.PaletteColors
import com.neon.schedule.data.Palettes
import com.neon.schedule.data.ScheduleStore
import com.neon.schedule.data.WidgetColors
import com.neon.schedule.widget.WidgetUpdater
import java.time.LocalDate

class ScheduleViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ScheduleStore(app)

    var lessons by mutableStateOf(store.loadLessons())
        private set

    var homework by mutableStateOf(store.loadHomework())
        private set

    var paletteIndex by mutableIntStateOf(store.palette)
        private set

    var widgetColorIndex by mutableIntStateOf(store.widgetColor)
        private set

    var leadDays by mutableIntStateOf(store.leadDays)
        private set

    /** Увеличивается при возврате в приложение — чтобы экран настроек перечитал разрешения. */
    var resumeTick by mutableIntStateOf(0)
        private set

    private val palette: PaletteColors
        get() = Palettes.get(paletteIndex)

    val accent: Color get() = Color(palette.primary)
    val accent2: Color get() = Color(palette.secondary)

    fun homeworkText(lessonId: String): String =
        homework.firstOrNull { it.lessonId == lessonId }?.text ?: ""

    /** Сохраняет пару и её задание. Пустой текст задания — задания нет. */
    fun saveLesson(lesson: Lesson, hwText: String) {
        lessons = (lessons.filterNot { it.id == lesson.id } + lesson)
            .sortedWith(compareBy({ it.day }, { it.startMin }))
        val text = hwText.trim()
        val previous = homework.firstOrNull { it.lessonId == lesson.id }
        val others = homework.filterNot { it.lessonId == lesson.id }
        homework = if (text.isEmpty()) others
        else others + Homework(lesson.id, text, previous?.doneFor ?: "")
        persist()
    }

    fun deleteLesson(id: String) {
        lessons = lessons.filterNot { it.id == id }
        homework = homework.filterNot { it.lessonId == id }
        persist()
    }

    /** Отмечает задание выполненным для конкретного занятия (дата) или снимает отметку. */
    fun toggleDone(lessonId: String, date: LocalDate) {
        val key = date.toString()
        homework = homework.map {
            if (it.lessonId == lessonId) it.copy(doneFor = if (it.doneFor == key) "" else key) else it
        }
        persist()
    }

    fun changePalette(index: Int) {
        paletteIndex = index
        store.palette = index
        WidgetUpdater.updateAll(getApplication())
    }

    fun changeWidgetColor(index: Int) {
        widgetColorIndex = index.coerceIn(0, WidgetColors.all.lastIndex)
        store.widgetColor = widgetColorIndex
        WidgetUpdater.updateAll(getApplication())
    }

    fun changeLeadDays(days: Int) {
        leadDays = days.coerceIn(1, 2)
        store.leadDays = leadDays
        WidgetUpdater.updateAll(getApplication())
    }

    fun resetToDefault() {
        store.resetLessons()
        lessons = store.loadLessons()
        WidgetUpdater.updateAll(getApplication())
    }

    fun bumpResume() {
        resumeTick++
    }

    private fun persist() {
        store.saveLessons(lessons)
        store.saveHomework(homework)
        WidgetUpdater.updateAll(getApplication())
    }
}
