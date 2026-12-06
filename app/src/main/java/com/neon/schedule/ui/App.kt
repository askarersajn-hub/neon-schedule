package com.neon.schedule.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
fun App(vm: ScheduleViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val items = listOf(
        "Сегодня" to Icons.Default.Home,
        "Расписание" to Icons.Default.Menu,
        "Настройки" to Icons.Default.Settings
    )

    Scaffold(
        containerColor = Neon.Bg,
        bottomBar = {
            NavigationBar(containerColor = Neon.Card) {
                items.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Neon.Bg,
                            selectedTextColor = vm.accent,
                            indicatorColor = vm.accent,
                            unselectedIconColor = Neon.Gray,
                            unselectedTextColor = Neon.Gray
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> TodayScreen(vm)
                1 -> ScheduleScreen(vm)
                else -> SettingsScreen(vm)
            }
        }
    }
}
