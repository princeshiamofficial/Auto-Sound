package com.mehan.autosound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.mehan.autosound.ui.*
import com.mehan.autosound.ui.theme.AutoSoundTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: ScheduleViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle permission result if needed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        checkAndRequestPermissions()

        setContent {
            // ... (rest of the UI remains the same)
            AutoSoundTheme {
                var showSplash by remember { mutableStateOf(true) }
                val schedules by viewModel.schedules.collectAsState()
                var isAddingSchedule by remember { mutableStateOf(false) }

                if (showSplash) {
                    SplashScreen()
                    LaunchedEffect(Unit) {
                        delay(3000)
                        showSplash = false
                    }
                } else {
                    if (isAddingSchedule) {
                        AddEditScheduleScreen(
                            onSave = { newSchedule ->
                                viewModel.addSchedule(newSchedule)
                                isAddingSchedule = false
                            },
                            onBack = { isAddingSchedule = false }
                        )
                    } else {
                        ScheduleListScreen(
                            schedules = schedules,
                            onAddClick = { isAddingSchedule = true },
                            onToggleSchedule = { viewModel.toggleSchedule(it) },
                            onDeleteSchedule = { viewModel.deleteSchedule(it) }
                        )
                    }
                }
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        // 1. Notification Policy (Do Not Disturb) - Needed to change sound mode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !notificationManager.isNotificationPolicyAccessGranted) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            startActivity(intent)
        }

        // 2. POST_NOTIFICATIONS (Android 13+) - Needed for WorkManager/Services
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        // 3. Battery Optimization (Optional but recommended for background tasks)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !powerManager.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }
}
