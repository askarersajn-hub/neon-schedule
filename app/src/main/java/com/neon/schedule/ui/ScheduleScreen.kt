package com.neon.schedule.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.neon.schedule.data.Fmt
import com.neon.schedule.data.Lesson
import java.time.LocalDate
import java.util.UUID

@Composable
fun ScheduleScreen(vm: ScheduleViewModel) {
    var day by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfWeek.value) }
    var editing by remember { mutableStateOf<Lesson?>(null) }
    var creating by remember { mutableStateOf(false) }
    val list = vm.lessons.filter { it.day == day }.sortedBy { it.startMin }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Text(
                "Расписание",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp)
            )
            DayPills(day, vm.accent) { day = it }
            if (list.isEmpty()) {
                Text(
                    "В этот день занятий нет. Нажмите «+», чтобы добавить пару.",
                    color = Neon.Gray,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp)
            ) {
                items(list, key = { it.id }) { l ->
                    LessonCard(lesson = l, accent = vm.accent, onClick = { editing = l })
                }
            }
        }

        FloatingActionButton(
            onClick = { creating = true },
            containerColor = vm.accent,
            contentColor = Neon.Bg,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Добавить пару")
        }
    }

    if (creating) {
        LessonDialog(
            initial = null,
            defaultDay = day,
            initialHomework = "",
            accent = vm.accent,
            onDismiss = { creating = false },
            onSave = { lesson, hw ->
                vm.saveLesson(lesson, hw)
                day = lesson.day
                creating = false
            },
            onDelete = null
        )
    }

    editing?.let { lesson ->
        LessonDialog(
            initial = lesson,
            defaultDay = lesson.day,
            initialHomework = vm.homeworkText(lesson.id),
            accent = vm.accent,
            onDismiss = { editing = null },
            onSave = { updated, hw ->
                vm.saveLesson(updated, hw)
                day = updated.day
                editing = null
            },
            onDelete = {
                vm.deleteLesson(lesson.id)
                editing = null
            }
        )
    }
}

@Composable
fun DayPills(selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Fmt.DAYS_SHORT.forEachIndexed { i, name ->
            val sel = selected == i + 1
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (sel) accent else Neon.Card)
                    .clickable { onSelect(i + 1) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    name,
                    color = if (sel) Neon.Bg else Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NeonField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine,
        modifier = modifier,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = accent,
            unfocusedBorderColor = Neon.Dim,
            focusedLabelColor = accent,
            unfocusedLabelColor = Neon.Gray,
            cursorColor = accent
        )
    )
}

@Composable
fun LessonDialog(
    initial: Lesson?,
    defaultDay: Int,
    initialHomework: String,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (Lesson, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var day by remember { mutableIntStateOf(initial?.day ?: defaultDay) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var start by remember { mutableStateOf(Fmt.time(initial?.startMin ?: (8 * 60 + 30))) }
    var end by remember { mutableStateOf(Fmt.time(initial?.endMin ?: (9 * 60 + 20))) }
    var homework by remember { mutableStateOf(initialHomework) }

    val startMin = Fmt.parseTime(start)
    val endMin = Fmt.parseTime(end)
    val valid = title.isNotBlank() && startMin != null && endMin != null && endMin > startMin

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Neon.Card,
        title = {
            Text(
                if (initial == null) "Новая пара" else "Редактирование пары",
                color = Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DayPills(day, accent) { day = it }
                NeonField(title, { title = it }, "Предмет", accent, Modifier.fillMaxWidth())
                NeonField(teacher, { teacher = it }, "ФИО преподавателя", accent, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonField(type, { type = it }, "Тип (Л/ЛЗ/СПЗ)", accent, Modifier.weight(1f))
                    NeonField(room, { room = it }, "Кабинет", accent, Modifier.weight(1f))
                }
                NeonField(note, { note = it }, "Заметка (например, корпус)", accent, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonField(start, { start = it }, "Начало (ЧЧ:ММ)", accent, Modifier.weight(1f))
                    NeonField(end, { end = it }, "Конец (ЧЧ:ММ)", accent, Modifier.weight(1f))
                }
                NeonField(
                    homework,
                    { homework = it },
                    "Домашнее задание (пусто — без ДЗ)",
                    accent,
                    Modifier.fillMaxWidth(),
                    singleLine = false
                )
                Text(
                    "Задание покажется за 1–2 дня до ближайшего занятия этой пары.",
                    color = Neon.Gray,
                    fontSize = 12.sp
                )
                if (!valid) {
                    Text(
                        "Укажите предмет и время вида 08:30; конец должен быть позже начала.",
                        color = Neon.Gray,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        Lesson(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            day = day,
                            startMin = startMin ?: 0,
                            endMin = endMin ?: 0,
                            title = title.trim(),
                            type = type.trim(),
                            room = room.trim(),
                            teacher = teacher.trim(),
                            note = note.trim()
                        ),
                        homework
                    )
                }
            ) {
                Text("Сохранить", color = if (valid) accent else Neon.Dim)
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Удалить", color = Neon.Danger) }
                }
                TextButton(onClick = onDismiss) { Text("Отмена", color = Neon.Gray) }
            }
        }
    )
}
