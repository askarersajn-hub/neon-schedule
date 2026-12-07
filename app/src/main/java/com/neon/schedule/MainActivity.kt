package com.neon.schedule

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.neon.schedule.notify.Notifier
import com.neon.schedule.ui.App
import com.neon.schedule.ui.NeonTheme
import com.neon.schedule.ui.ScheduleViewModel
import com.neon.schedule.widget.WidgetUpdater

class MainActivity : ComponentActivity() {
    private val vm: ScheduleViewModel by viewModels()

    private val askNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { WidgetUpdater.updateAll(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.ensureChannel(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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
