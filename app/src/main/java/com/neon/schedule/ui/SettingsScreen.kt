package com.neon.schedule.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.core.content.ContextCompat
import com.neon.schedule.data.Palettes
import com.neon.schedule.data.WidgetColor
import com.neon.schedule.data.WidgetColors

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
private fun Chip(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    dots: List<Color> = emptyList(),
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Neon.Bg)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        dots.forEach { c ->
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(c)
            )
            Spacer(Modifier.size(4.dp))
        }
        Text(
            label,
            color = if (selected) Neon.Bg else accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ColorSwatch(
    wc: WidgetColor,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = Color(wc.color)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) Color.White else Color(0x33FFFFFF),
                    shape = CircleShape
                )
                .padding(5.dp)
                .clip(CircleShape)
                .background(c),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Text("✓", color = Neon.Bg, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            wc.name,
            color = if (selected) Color.White else Neon.Gray,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
fun SettingsScreen(vm: ScheduleViewModel) {
    val ctx = LocalContext.current
    var confirmReset by remember { mutableStateOf(false) }

    val canExact = remember(vm.resumeTick) {
        ctx.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
    }
    val notifGranted = remember(vm.resumeTick) {
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Настройки", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)

        SectionCard("Цветовая схема") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Palettes.all.forEachIndexed { i, p ->
                    Chip(
                        label = p.name,
                        selected = vm.paletteIndex == i,
                        accent = Color(p.primary),
                        modifier = Modifier.weight(1f),
                        dots = listOf(Color(p.primary), Color(p.secondary)),
                        onClick = { vm.changePalette(i) }
                    )
                }
            }
            Text(
                "Цвет применяется в приложении.",
                color = Neon.Gray,
                fontSize = 12.sp
            )
        }

        SectionCard("Цвет виджета") {
            val colors = WidgetColors.all
            colors.chunked(4).forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEachIndexed { colIdx, wc ->
                        val index = rowIdx * 4 + colIdx
                        ColorSwatch(
                            wc = wc,
                            selected = vm.widgetColorIndex == index,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.changeWidgetColor(index) }
                        )
                    }
                }
            }
            Text(
                "Таймер, рамка и акценты обоих виджетов. Выбрано: " +
                    WidgetColors.get(vm.widgetColorIndex).name + ".",
                color = Neon.Gray,
                fontSize = 12.sp
            )
        }

        SectionCard("Задания") {
            Text("Показывать задание за:", color = Neon.Gray, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("1 день", vm.leadDays == 1, vm.accent, Modifier.weight(1f)) { vm.changeLeadDays(1) }
                Chip("2 дня", vm.leadDays == 2, vm.accent, Modifier.weight(1f)) { vm.changeLeadDays(2) }
            }
            Text(
                "Вечером в 20:00 придёт уведомление со списком заданий на следующие дни.",
                color = Neon.Gray,
                fontSize = 12.sp
            )
        }

        SectionCard("Уведомления") {
            if (notifGranted) {
                Text(
                    "Включены: за 5 минут до пары, при начале и при окончании пары, вечером — задания.",
                    color = Neon.Gray,
                    fontSize = 13.sp
                )
            } else {
                Text(
                    "Уведомления выключены. Разрешите их, чтобы получать сообщения о парах и заданиях.",
                    color = Neon.Gray,
                    fontSize = 13.sp
                )
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) {
                    Text("Разрешить уведомления", color = vm.accent)
                }
            }
        }

        SectionCard("Точное обновление") {
            if (canExact) {
                Text(
                    "Включено: виджет и уведомления срабатывают точно в момент начала и окончания пары.",
                    color = Neon.Gray,
                    fontSize = 13.sp
                )
            } else {
                Text(
                    "Сейчас время может сдвигаться на несколько минут (экономия батареи). " +
                        "Для точности разрешите «Будильники и напоминания».",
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
                        // на этом устройстве нет такого экрана — остаётся неточный режим
                    }
                }) {
                    Text("Открыть настройки разрешения", color = vm.accent)
                }
            }
        }

        SectionCard("Виджеты") {
            Text(
                "Долгое нажатие на пустое место рабочего стола → «Виджеты» → UNIVO. " +
                    "Доступны размеры 4×2 и 4×4. Нажатие на виджет открывает приложение.",
                color = Neon.Gray,
                fontSize = 13.sp
            )
        }

        SectionCard("Расписание") {
            Text(
                "Нажмите на пару на вкладке «Расписание», чтобы изменить её, добавить ФИО преподавателя " +
                    "или задание. Кнопка «+» добавляет новую пару.",
                color = Neon.Gray,
                fontSize = 13.sp
            )
            TextButton(onClick = { confirmReset = true }) {
                Text("Сбросить к расписанию по умолчанию", color = Neon.Danger)
            }
        }

        SectionCard("Автор") {
            Text("Ерсаин Асқар", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "askarersayn73@gmail.com",
                color = vm.accent,
                fontSize = 14.sp,
                modifier = Modifier.clickable {
                    try {
                        ctx.startActivity(
                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:askarersayn73@gmail.com"))
                        )
                    } catch (e: Exception) {
                        // нет почтового приложения
                    }
                }
            )
            Text(
                "UNIVO — расписание, задания и уведомления для студентов. Версия 1.1.",
                color = Neon.Gray,
                fontSize = 12.sp
            )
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
                    "Все ваши изменения пар будут потеряны, вернётся исходное расписание.",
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
