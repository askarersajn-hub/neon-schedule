package com.neon.schedule.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.neon.schedule.MainActivity
import com.neon.schedule.R
import com.neon.schedule.data.Fmt
import com.neon.schedule.data.Lesson
import com.neon.schedule.data.ScheduleLogic
import com.neon.schedule.data.ScheduleStore
import java.time.ZonedDateTime

/**
 * Уведомления: за 5 минут до пары, в начале и в конце пары, вечером (20:00) — задания на завтра.
 * Каждое событие показывается один раз (ключ сохраняется в настройках).
 */
object Notifier {
    private const val CHANNEL = "univo_lessons"
    private const val PAST_WINDOW_MS = 15 * 60_000L
    private const val FUTURE_WINDOW_MS = 30_000L

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Пары и задания", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Начало и конец пар, задания на завтра"
            ctx.getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    private class Event(val at: Long, val key: String, val title: String, val text: String)

    /** Показывает наступившие события и возвращает время следующего события (или null). */
    fun process(ctx: Context, now: ZonedDateTime): Long? {
        ensureChannel(ctx)
        val store = ScheduleStore(ctx)
        val lessons = store.loadLessons()
        val homework = store.loadHomework()
        val lead = store.leadDays
        val zone = now.zone
        val events = mutableListOf<Event>()

        for (offset in 0..1) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val dayStart = date.atStartOfDay(zone)

            for (l in lessons.filter { it.day == date.dayOfWeek.value }) {
                val k = "${l.id}|${date.toEpochDay()}"
                events += Event(
                    at(dayStart, l.startMin - 5), "soon|$k",
                    "Скоро пара: ${l.title}",
                    Fmt.join(Fmt.time(l.startMin), Fmt.room(l), l.teacher)
                )
                events += Event(
                    at(dayStart, l.startMin), "start|$k",
                    "Пара началась: ${l.title}",
                    Fmt.join(Fmt.range(l), Fmt.room(l), l.teacher)
                )
                events += Event(
                    at(dayStart, l.endMin), "end|$k",
                    "Пара закончилась: ${l.title}",
                    Fmt.range(l)
                )
            }

            val evening: ZonedDateTime = date.atTime(20, 0).atZone(zone)
            val items = ScheduleLogic.dueHomework(lessons, homework, evening, lead).filter { !it.done }
            if (items.isNotEmpty()) {
                val title = if (items.any { it.daysUntil == 1 }) "Задания на завтра" else "Задания на ближайшие дни"
                val text = items.joinToString("\n") { "${it.lesson.title} (${it.lesson.teacher}): ${it.text}" }
                events += Event(evening.toInstant().toEpochMilli(), "hw|${date.toEpochDay()}", title, text)
            }
        }

        val nowMs = now.toInstant().toEpochMilli()
        val posted = store.posted()
        var nextAt: Long? = null
        for (e in events) {
            if (e.at > nowMs + FUTURE_WINDOW_MS) {
                val cur = nextAt
                nextAt = if (cur == null || e.at < cur) e.at else cur
                continue
            }
            if (e.at < nowMs - PAST_WINDOW_MS) continue
            if (e.key in posted) continue
            post(ctx, e.key.hashCode(), e.title, e.text)
            posted += e.key
        }
        if (posted.size > 300) posted.clear()
        store.savePosted(posted)
        return nextAt
    }

    private fun at(dayStart: ZonedDateTime, minute: Int): Long =
        dayStart.plusMinutes(minute.toLong()).toInstant().toEpochMilli()

    @SuppressLint("MissingPermission")
    private fun post(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val open = PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setColor(0xFF00E5FF.toInt())
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }
}
