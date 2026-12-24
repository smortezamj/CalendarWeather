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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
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
 * Main activity hosting the Persian RTL shell with bottom navigation tabs:
 * Calendar, Weather, Qibla, Rakat Counter, About, and Settings.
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
            MainApp(
                viewModel = viewModel,
                themeMode = settings.themeMode
            )
        }
    }
}

@Composable
fun MainApp(
    viewModel: MainViewModel,
    themeMode: Int
) {
    var currentTab by remember { mutableIntStateOf(0) }
    var previousTab by remember { mutableIntStateOf(2) }

    fun navigateToTab(index: Int) {
        if (index == currentTab) return
        if (index == 3) {
            previousTab = currentTab
        }
        currentTab = index
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { navigateToTab(0) },
                    icon = { Icon(Icons.Filled.Today, contentDescription = null) },
                    label = { NavLabel("تقویم") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { navigateToTab(1) },
                    icon = { Icon(Icons.Filled.WbSunny, contentDescription = null) },
                    label = { NavLabel("آب‌وهوا") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { navigateToTab(2) },
                    icon = { Icon(Icons.Filled.Explore, contentDescription = null) },
                    label = { NavLabel("قبله") }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { navigateToTab(3) },
                    icon = { Icon(Icons.Filled.Mosque, contentDescription = null) },
                    label = { NavLabel("رکعت‌شمار") },
                    modifier = Modifier.testTag("nav_rakat_counter")
                )
                NavigationBarItem(
                    selected = currentTab == 4,
                    onClick = { navigateToTab(4) },
                    icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    label = { NavLabel("درباره") }
                )
                NavigationBarItem(
                    selected = currentTab == 5,
                    onClick = { navigateToTab(5) },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { NavLabel("تنظیمات") }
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
                    1 -> WeatherScreen(viewModel, onOpenRakatCounter = { navigateToTab(3) })
                    2 -> QiblaScreen(viewModel, onOpenRakatCounter = { navigateToTab(3) })
                    3 -> RakatCounterScreen(
                        themeMode = themeMode,
                        onBack = { currentTab = if (previousTab == 3) 2 else previousTab },
                        applySafeInsets = false
                    )
                    4 -> AboutScreen()
                    else -> SettingsScreen(viewModel)
                }
            }
        }
    }
}

@Composable
private fun NavLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}
