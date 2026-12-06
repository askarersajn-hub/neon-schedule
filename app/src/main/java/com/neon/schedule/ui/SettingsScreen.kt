package com.neon.schedule.ui

import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Neon.Card),
        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
fun SettingsScreen(vm: ScheduleViewModel) {
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }

    val canExact = remember(vm.resumeTick) {
        ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Настройки", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)

        SectionCard("Акцентный цвет") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Неоновый голубой" to Neon.Cyan, "Фиолетовый" to Neon.Violet).forEachIndexed { i, (name, color) ->
                    val selected = vm.accentIndex == i
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) color else Neon.Bg)
                            .clickable { vm.setAccent(i) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            name,
                            color = if (selected) Neon.Bg else color,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Text("Цвет применяется и в приложении, и в виджетах.", color = Neon.Gray, fontSize = 12.sp)
        }

        SectionCard("Точное обновление виджетов") {
            if (canExact) {
                Text(
                    "Включено: виджет меняет пару ровно в момент её начала и окончания.",
                    color = Neon.Gray,
                    fontSize = 13.sp
                )
            } else {
                Text(
                    "Сейчас виджет может менять пару с задержкой до пары минут (экономия батареи). " +
                        "Чтобы переключение было точным, разрешите «Будильники и напоминания».",
                    color = Neon.Gray,
                    fontSize = 13.sp
                )
                TextButton(onClick = {
                    try {
                        ctx.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${ctx.packageName}")
                            )
                        )
                    } catch (e: Exception) {
                        // нет такого экрана на этом устройстве — оставляем неточный режим
                    }
                }) {
                    Text("Открыть настройки разрешения", color = vm.accent)
                }
            }
            Text(
                "Обратный отсчёт тикает средствами системы, поэтому постоянной фоновой работы нет.",
                color = Neon.Gray,
                fontSize = 12.sp
            )
        }

        SectionCard("Виджеты") {
            Text(
                "Долгое нажатие на пустое место рабочего стола → «Виджеты» → Neon Schedule. " +
                    "Доступны размеры 4×2 и 4×4. Нажатие на виджет открывает приложение.",
                color = Neon.Gray,
                fontSize = 13.sp
            )
        }

        SectionCard("Расписание") {
            Text(
                "Редактировать пары можно на вкладке «Расписание»: нажмите на пару, чтобы изменить или удалить её, " +
                    "или «+», чтобы добавить новую.",
                color = Neon.Gray,
                fontSize = 13.sp
            )
            TextButton(onClick = { confirmReset = true }) {
                Text("Сбросить к расписанию по умолчанию", color = Neon.Danger)
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Neon.Card,
            title = { Text("Сбросить расписание?", color = Color.White) },
            text = {
                Text(
                    "Все ваши изменения будут потеряны, вернётся исходное расписание.",
                    color = Neon.Gray
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.resetToDefault()
                    confirmReset = false
                }) { Text("Сбросить", color = Neon.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Отмена", color = Neon.Gray) }
            }
        )
    }
}
