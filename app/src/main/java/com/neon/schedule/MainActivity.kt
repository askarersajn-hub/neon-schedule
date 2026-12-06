package com.neon.schedule

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.neon.schedule.ui.App
import com.neon.schedule.ui.NeonTheme
import com.neon.schedule.ui.ScheduleViewModel
import com.neon.schedule.widget.WidgetUpdater

class MainActivity : ComponentActivity() {
    private val vm: ScheduleViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            NeonTheme {
                App(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.bumpResume()
        WidgetUpdater.updateAll(this)
    }
}
