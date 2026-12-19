package com.calendarweather.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.calendarweather.app.data.SettingsStore
import com.calendarweather.app.notify.ReminderWorker
import com.calendarweather.app.notify.WeatherNotifyWorker
import com.calendarweather.app.rakat.RakatCounterScreen
import com.calendarweather.app.ui.AboutScreen
import com.calendarweather.app.ui.CalendarScreen
import com.calendarweather.app.ui.QiblaScreen
import com.calendarweather.app.ui.SettingsScreen
import com.calendarweather.app.ui.WeatherScreen
import com.calendarweather.app.ui.theme.CalendarWeatherTheme
import java.util.concurrent.TimeUnit

/**
 * Main activity hosting the Persian RTL shell with five bottom navigation tabs
 * plus a full-screen Prayer Rakat Counter destination.
 */
class MainActivity : ComponentActivity() {

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            ReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS).build()
        )

        if (SettingsStore(this).load().morningNotify) {
            WeatherNotifyWorker.schedule(this, forceUpdate = false)
        }

        setContent {
            CalendarWeatherRoot()
        }
    }

    /** Requests notification permission on Android 13+ when enabling reminders. */
    fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun CalendarWeatherRoot() {
    val viewModel: MainViewModel = viewModel()
    val settings by viewModel.settings.collectAsState()
    var showRakatCounter by remember { mutableStateOf(false) }

    CalendarWeatherTheme(
        darkTheme = when (settings.themeMode) {
            1 -> false
            2 -> true
            else -> isSystemInDarkTheme()
        },
        accentIndex = settings.accent
    ) {
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalDensity provides Density(density.density, density.fontScale * settings.fontScale())
        ) {
            if (showRakatCounter) {
                RakatCounterScreen(
                    themeMode = settings.themeMode,
                    onBack = { showRakatCounter = false }
                )
            } else {
                MainApp(
                    viewModel = viewModel,
                    onOpenRakatCounter = { showRakatCounter = true }
                )
            }
        }
    }
}

@Composable
fun MainApp(
    viewModel: MainViewModel,
    onOpenRakatCounter: () -> Unit
) {
    var currentTab by remember { mutableStateOf(0) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            if (currentTab in 0..2) {
                ExtendedFloatingActionButton(
                    onClick = onOpenRakatCounter,
                    icon = { Icon(Icons.Filled.Mosque, contentDescription = null) },
                    text = { Text("رکعت‌شمار") },
                    containerColor = Color(0xFF0F4D3A),
                    contentColor = Color(0xFFFAF3E0),
                    modifier = Modifier.testTag("open_rakat_counter_fab")
                )
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Filled.Today, contentDescription = null) },
                    label = { Text("تقویم") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Filled.WbSunny, contentDescription = null) },
                    label = { Text("آب‌وهوا") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Filled.Explore, contentDescription = null) },
                    label = { Text("قبله") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    label = { Text("درباره") }
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { currentTab = 4 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("تنظیمات") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    (
                        fadeIn(animationSpec = tween(220)) +
                            slideInHorizontally(animationSpec = tween(220)) { it / 24 }
                        ).togetherWith(fadeOut(animationSpec = tween(140)))
                },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    0 -> CalendarScreen(viewModel)
                    1 -> WeatherScreen(viewModel, onOpenRakatCounter = onOpenRakatCounter)
                    2 -> QiblaScreen(viewModel, onOpenRakatCounter = onOpenRakatCounter)
                    3 -> AboutScreen()
                    else -> SettingsScreen(viewModel)
                }
            }
        }
    }
}
