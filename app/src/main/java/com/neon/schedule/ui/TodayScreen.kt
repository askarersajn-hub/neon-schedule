package com.neon.schedule.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neon.schedule.R
import com.neon.schedule.data.DueHomework
import com.neon.schedule.data.Fmt
import com.neon.schedule.data.Lesson
import com.neon.schedule.data.ScheduleLogic
import com.neon.schedule.data.Status
import com.neon.schedule.data.texts
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

@Composable
fun TodayScreen(vm: ScheduleViewModel) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }

    val state = ScheduleLogic.compute(vm.lessons, now)
    val t = state.texts()
    val accent = vm.accent
    val second = vm.accent2
    val nowMs = now.toInstant().toEpochMilli()
    val due = ScheduleLogic.dueHomework(vm.lessons, vm.homework, now, vm.leadDays)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.univo_logo),
                    contentDescription = "UNIVO",
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "UNIVO",
                        color = accent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${Fmt.DAYS_FULL[state.today.value - 1]}, " +
                            "%02d.%02d.%d".format(now.dayOfMonth, now.monthValue, now.year),
                        color = Neon.Gray,
                        fontSize = 13.sp
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Neon.Card),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    val statusColor = when (state.status) {
                        Status.LESSON -> accent
                        Status.BREAK, Status.BEFORE -> second
                        else -> Neon.Gray
                    }
                    Text(t.status, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(t.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    if (t.detail.isNotBlank()) {
                        Text(t.detail, color = Neon.Gray, fontSize = 14.sp)
                    }

                    val target = state.countdownTargetMillis
                    if (target != null) {
                        Spacer(Modifier.height(16.dp))
                        Text(t.label, color = Neon.Gray, fontSize = 12.sp)
                        Text(
                            Fmt.countdown(target - nowMs),
                            color = accent,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        val cur = state.current
                        if (cur != null) {
                            val total = (cur.endMin - cur.startMin) * 60f
                            val progress = ((state.secOfDay - cur.startMin * 60) / total).coerceIn(0f, 1f)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                color = accent,
                                trackColor = Neon.Bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Neon.Card),
                border = BorderStroke(1.dp, second.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(t.nextTitle, color = second, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (t.nextDetail.isNotBlank()) {
                        Text(t.nextDetail, color = Neon.Gray, fontSize = 13.sp)
                    }
                }
            }
        }

        if (due.isNotEmpty()) {
            item {
                Text(
                    "Задания на ближайшие дни",
                    color = Neon.Gray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            items(due, key = { "${it.lesson.id}|${it.date}" }) { d ->
                HomeworkRow(
                    item = d,
                    accent = accent,
                    onToggle = { vm.toggleDone(d.lesson.id, d.date) }
                )
            }
        }

        item {
            val header = when {
                state.listLessons.isEmpty() -> "Расписание пусто"
                state.todayHasLessons -> "Расписание на сегодня"
                else -> "Ближайший день: ${Fmt.DAYS_FULL[state.listDay.value - 1]}"
            }
            Text(header, color = Neon.Gray, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        val isToday = state.todayHasLessons && state.listDay == state.today
        items(state.listLessons, key = { it.id }) { l ->
            LessonCard(
                lesson = l,
                accent = accent,
                current = isToday && state.status == Status.LESSON && state.current?.id == l.id,
                past = isToday && state.secOfDay >= l.endMin * 60
            )
        }
    }
}

@Composable
fun HomeworkRow(item: DueHomework, accent: Color, onToggle: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Neon.Card),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = accent,
                    checkmarkColor = Neon.Bg,
                    uncheckedColor = Neon.Gray
                )
            )
            Column(Modifier.weight(1f)) {
                Text(
                    "${ScheduleLogic.dayLabel(item.daysUntil)} · ${item.lesson.title}",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    item.text,
                    color = if (item.done) Neon.Gray else Color.White,
                    fontSize = 15.sp
                )
                if (item.lesson.teacher.isNotBlank()) {
                    Text(item.lesson.teacher, color = Neon.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun LessonCard(
    lesson: Lesson,
    accent: Color,
    current: Boolean = false,
    past: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val border = if (current) BorderStroke(1.dp, accent) else BorderStroke(1.dp, Color(0x22FFFFFF))
    val base = Modifier.fillMaxWidth()
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Neon.Card),
        border = border,
        modifier = if (onClick != null) base.clickable { onClick() } else base
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(60.dp)) {
                Text(
                    Fmt.time(lesson.startMin),
                    color = if (current) accent else if (past) Neon.Dim else Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(Fmt.time(lesson.endMin), color = Neon.Gray, fontSize = 12.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    lesson.title,
                    color = if (past) Neon.Gray else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val sub = Fmt.join(Fmt.room(lesson), lesson.type, lesson.note)
                if (sub.isNotBlank()) {
                    Text(sub, color = Neon.Gray, fontSize = 12.sp)
                }
                if (lesson.teacher.isNotBlank()) {
                    Text(lesson.teacher, color = Neon.Gray, fontSize = 12.sp)
                }
            }
        }
    }
}
