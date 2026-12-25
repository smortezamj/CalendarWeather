package com.calendarweather.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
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
import com.calendarweather.app.agriculture.IrrigationManagementScreen
import com.calendarweather.app.agriculture.IrrigationReminderWorker
import com.calendarweather.app.audio.AudioAlarmScheduler
import com.calendarweather.app.audio.AudioSettingsScreen
import com.calendarweather.app.audio.IslamicAudioHubScreen
import com.calendarweather.app.cards.OccasionCardScreen
import com.calendarweather.app.data.SettingsStore
import com.calendarweather.app.lifestyle.HabitsPlannerScreen
import com.calendarweather.app.lifestyle.SmartRemindersScreen
import com.calendarweather.app.lifestyle.WorshipReportsScreen
import com.calendarweather.app.notify.ReminderWorker
import com.calendarweather.app.notify.SmartReminderWorker
import com.calendarweather.app.notify.WeatherNotifyWorker
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.premium.PremiumScreen
import com.calendarweather.app.rakat.RakatCounterScreen
import com.calendarweather.app.ui.AboutScreen
import com.calendarweather.app.ui.AdvancedDashboardScreen
import com.calendarweather.app.ui.AdvancedWeatherScreen
import com.calendarweather.app.ui.AdvancedWidgetsScreen
import com.calendarweather.app.ui.AgricultureModeScreen
import com.calendarweather.app.ui.AssistantScreen
import com.calendarweather.app.ui.CalendarScreen
import com.calendarweather.app.ui.FamilyCalendarScreen
import com.calendarweather.app.ui.HomeDashboardScreen
import com.calendarweather.app.ui.MoreHubScreen
import com.calendarweather.app.ui.PersonalEventsScreen
import com.calendarweather.app.ui.PrayerTimesScreen
import com.calendarweather.app.ui.QiblaScreen
import com.calendarweather.app.ui.SettingsScreen
import com.calendarweather.app.ui.WeatherScreen
import com.calendarweather.app.ui.theme.CalendarWeatherTheme
import java.util.concurrent.TimeUnit

/**
 * Type-safe non-duplicate route definitions for CalendarWeather 3.0.
 */
sealed interface AppRoute {
    data object Home : AppRoute
    data object Calendar : AppRoute
    data object Weather : AppRoute
    data object Qibla : AppRoute
    data object RakatCounter : AppRoute
    data object More : AppRoute
    data object PrayerTimes : AppRoute
    data object PersonalEvents : AppRoute
    data object IrrigationManagement : AppRoute
    data object IslamicAudio : AppRoute
    data object AudioSettings : AppRoute
    data object About : AppRoute
    data object Settings : AppRoute
    data object Premium : AppRoute
    data class Feature(val feature: PremiumFeature) : AppRoute

    val isPrimaryTab: Boolean
        get() = this is Home || this is Calendar || this is Weather ||
            this is Qibla || this is RakatCounter || this is More
}

/**
 * Main activity hosting the Persian RTL shell for CalendarWeather 3.0.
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

        // Reconcile active per-reminder WorkManager jobs on launch/app-update
        // and remove any legacy periodic polling work.
        SmartReminderWorker.reconcileAll(this)
        IrrigationReminderWorker.reconcileAll(this)
        AudioAlarmScheduler.reconcile(this, isDemoMode = false)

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
    val premiumManager = remember { PremiumManager() }
    DisposableEffect(premiumManager) {
        onDispose { premiumManager.release() }
    }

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
                premiumManager = premiumManager,
                themeMode = settings.themeMode
            )
        }
    }
}

@Composable
fun MainApp(
    viewModel: MainViewModel,
    premiumManager: PremiumManager,
    themeMode: Int
) {
    val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.Home) }
    val currentRoute = backStack.last()

    fun selectTab(route: AppRoute) {
        if (currentRoute == route) return
        backStack.clear()
        backStack.add(route)
    }

    fun pushRoute(route: AppRoute) {
        if (currentRoute == route) return
        backStack.add(route)
    }

    fun popRoute() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else if (currentRoute != AppRoute.Home) {
            backStack.clear()
            backStack.add(AppRoute.Home)
        }
    }

    BackHandler(enabled = !currentRoute.isPrimaryTab || (currentRoute != AppRoute.Home && backStack.size > 1)) {
        popRoute()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (currentRoute.isPrimaryTab) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == AppRoute.Home,
                        onClick = { selectTab(AppRoute.Home) },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { NavLabel("خانه") },
                        modifier = Modifier.testTag("nav_home")
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoute.Calendar,
                        onClick = { selectTab(AppRoute.Calendar) },
                        icon = { Icon(Icons.Filled.Today, contentDescription = null) },
                        label = { NavLabel("تقویم") },
                        modifier = Modifier.testTag("nav_calendar")
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoute.Weather,
                        onClick = { selectTab(AppRoute.Weather) },
                        icon = { Icon(Icons.Filled.WbSunny, contentDescription = null) },
                        label = { NavLabel("آب‌وهوا") },
                        modifier = Modifier.testTag("nav_weather")
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoute.Qibla,
                        onClick = { selectTab(AppRoute.Qibla) },
                        icon = { Icon(Icons.Filled.Explore, contentDescription = null) },
                        label = { NavLabel("قبله") },
                        modifier = Modifier.testTag("nav_qibla")
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoute.RakatCounter,
                        onClick = { pushRoute(AppRoute.RakatCounter) },
                        icon = { Icon(Icons.Filled.Mosque, contentDescription = null) },
                        label = { NavLabel("رکعت‌شمار") },
                        modifier = Modifier.testTag("nav_rakat_counter")
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoute.More,
                        onClick = { selectTab(AppRoute.More) },
                        icon = { Icon(Icons.Filled.GridView, contentDescription = null) },
                        label = { NavLabel("بیشتر") },
                        modifier = Modifier.testTag("nav_more")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    (
                        fadeIn(animationSpec = tween(200)) +
                            slideInHorizontally(animationSpec = tween(200)) { it / 28 }
                        ).togetherWith(fadeOut(animationSpec = tween(130)))
                },
                label = "routeContent"
            ) { route ->
                when (route) {
                    AppRoute.Home -> HomeDashboardScreen(
                        viewModel = viewModel,
                        premiumManager = premiumManager,
                        onOpenCalendar = { selectTab(AppRoute.Calendar) },
                        onOpenWeather = { selectTab(AppRoute.Weather) },
                        onOpenPrayerTimes = { pushRoute(AppRoute.PrayerTimes) },
                        onOpenQibla = { selectTab(AppRoute.Qibla) },
                        onOpenRakatCounter = { pushRoute(AppRoute.RakatCounter) },
                        onOpenPersonalEvents = { pushRoute(AppRoute.PersonalEvents) },
                        onOpenPremium = { pushRoute(AppRoute.Premium) },
                        onOpenAdvancedDashboard = { pushRoute(AppRoute.Feature(PremiumFeature.ADVANCED_DASHBOARD)) }
                    )
                    AppRoute.Calendar -> CalendarScreen(viewModel)
                    AppRoute.Weather -> WeatherScreen(
                        viewModel = viewModel,
                        onOpenRakatCounter = { pushRoute(AppRoute.RakatCounter) }
                    )
                    AppRoute.Qibla -> QiblaScreen(
                        viewModel = viewModel,
                        onOpenRakatCounter = { pushRoute(AppRoute.RakatCounter) }
                    )
                    AppRoute.RakatCounter -> RakatCounterScreen(
                        themeMode = themeMode,
                        onBack = {
                            if (backStack.size > 1) popRoute() else selectTab(AppRoute.Qibla)
                        },
                        applySafeInsets = false
                    )
                    AppRoute.More -> MoreHubScreen(
                        premiumManager = premiumManager,
                        onOpenPrayerTimes = { pushRoute(AppRoute.PrayerTimes) },
                        onOpenIslamicAudio = { pushRoute(AppRoute.IslamicAudio) },
                        onOpenIrrigationManagement = { pushRoute(AppRoute.IrrigationManagement) },
                        onOpenQibla = { selectTab(AppRoute.Qibla) },
                        onOpenRakatCounter = { pushRoute(AppRoute.RakatCounter) },
                        onOpenAbout = { pushRoute(AppRoute.About) },
                        onOpenPersonalEvents = { pushRoute(AppRoute.PersonalEvents) },
                        onOpenSettings = { pushRoute(AppRoute.Settings) },
                        onOpenPremium = { pushRoute(AppRoute.Premium) },
                        onOpenFeature = { feature -> pushRoute(AppRoute.Feature(feature)) }
                    )
                    AppRoute.PrayerTimes -> PrayerTimesScreen(
                        viewModel = viewModel,
                        onOpenQibla = { selectTab(AppRoute.Qibla) },
                        onOpenRakatCounter = { pushRoute(AppRoute.RakatCounter) },
                        onBack = { popRoute() }
                    )
                    AppRoute.IrrigationManagement -> IrrigationManagementScreen(
                        onBack = { popRoute() },
                        isDemoMode = false
                    )
                    AppRoute.IslamicAudio -> IslamicAudioHubScreen(
                        mainViewModel = viewModel,
                        onOpenSettings = { pushRoute(AppRoute.AudioSettings) },
                        onBack = { popRoute() }
                    )
                    AppRoute.AudioSettings -> AudioSettingsScreen(
                        mainViewModel = viewModel,
                        onBack = { popRoute() }
                    )
                    AppRoute.PersonalEvents -> PersonalEventsScreen(
                        viewModel = viewModel,
                        onBack = { popRoute() }
                    )
                    AppRoute.About -> {
                        BackHandler(onBack = { popRoute() })
                        AboutScreen(onBack = { popRoute() })
                    }
                    AppRoute.Settings -> {
                        BackHandler(onBack = { popRoute() })
                        SettingsScreen(
                            viewModel = viewModel,
                            onOpenAudioSettings = { pushRoute(AppRoute.AudioSettings) },
                            onBack = { popRoute() }
                        )
                    }
                    AppRoute.Premium -> PremiumScreen(
                        premiumManager = premiumManager,
                        onOpenFeature = { feature -> pushRoute(AppRoute.Feature(feature)) },
                        onBack = { popRoute() }
                    )
                    is AppRoute.Feature -> when (route.feature) {
                        PremiumFeature.ADVANCED_DASHBOARD -> AdvancedDashboardScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.ADVANCED_WIDGETS -> AdvancedWidgetsScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.SMART_REMINDERS -> SmartRemindersScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.WORSHIP_REPORTS -> WorshipReportsScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.HABITS_PLANNER -> HabitsPlannerScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.OCCASION_CARDS -> OccasionCardScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.ADVANCED_WEATHER -> AdvancedWeatherScreen(
                            viewModel = viewModel,
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.AGRICULTURE_MODE -> AgricultureModeScreen(
                            viewModel = viewModel,
                            premiumManager = premiumManager,
                            onOpenIrrigationManagement = { pushRoute(AppRoute.IrrigationManagement) },
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.FAMILY_CALENDAR -> FamilyCalendarScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                        PremiumFeature.SMART_ASSISTANT -> AssistantScreen(
                            premiumManager = premiumManager,
                            onOpenPremium = { pushRoute(AppRoute.Premium) },
                            onBack = { popRoute() }
                        )
                    }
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
