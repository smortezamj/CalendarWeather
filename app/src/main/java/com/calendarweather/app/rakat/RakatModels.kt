package com.calendarweather.app.rakat

/**
 * Named prayers supported by the Rakat Counter.
 * Each Rakat consists of 3 sequential counting steps:
 * Sajdah 0 (not yet counted) -> Sajdah 1 -> Sajdah 2 -> next Rakat Sajdah 0.
 */
enum class PrayerType(
    val labelFa: String,
    val totalRakats: Int
) {
    FAJR("نماز صبح", 2),
    DHUHR("نماز ظهر", 4),
    ASR("نماز عصر", 4),
    MAGHRIB("نماز مغرب", 3),
    ISHA("نماز عشا", 4);

    val totalSteps: Int
        get() = totalRakats * STEPS_PER_RAKAT

    companion object {
        const val STEPS_PER_RAKAT = 3
    }
}

/**
 * Counting input mode for the Prayer Rakat Counter.
 */
enum class RakatCountMode(val labelFa: String) {
    PROXIMITY("خودکار (سنسور مجاورت)"),
    MANUAL("دستی (لمس محراب)")
}

/**
 * Software debounce sensitivity for proximity detection cycles.
 * Hardware range is controlled by the device sensor itself.
 */
enum class RakatSensitivity(
    val labelFa: String,
    val holdMillis: Long,
    val nearRatio: Float
) {
    HIGH("سریع", 150L, 0.70f),
    BALANCED("معمولی", 300L, 0.50f),
    CAREFUL("دقیق", 500L, 0.35f)
}

/**
 * Current lifecycle status of a prayer counting session.
 */
enum class RakatSessionStatus(val labelFa: String) {
    READY("آماده شروع"),
    COUNTING("در حال شمارش"),
    PAUSED("متوقف شده"),
    COMPLETED("نماز تکمیل شد")
}

/**
 * Live reading state reported by the hardware proximity sensor.
 */
enum class ProximityReadingState(val labelFa: String) {
    UNAVAILABLE("سنسور در دسترس نیست"),
    INACTIVE("غیرفعال"),
    FAR("دور (آماده)"),
    NEAR_DETECTING("در حال بررسی نزدیکی…"),
    NEAR_LOCKED("نزدیک (ثبت شد — منتظر فاصله‌گرفتن)"),
    COOLDOWN("زمان وقفه ایمنی")
}

data class RakatSettings(
    val mode: RakatCountMode = RakatCountMode.MANUAL,
    val vibrationEnabled: Boolean = true,
    val sensitivity: RakatSensitivity = RakatSensitivity.BALANCED,
    val cooldownSeconds: Int = 5
)

/**
 * Session state using completedSteps as the single source of truth so Rakat
 * and Sajdah values never go out of sync.
 *
 * Example for Fajr (2 Rakats, 6 steps):
 * 0 -> Rakat 1, Sajdah 0 (not yet counted)
 * 1 -> Rakat 1, Sajdah 1
 * 2 -> Rakat 1, Sajdah 2
 * 3 -> Rakat 2, Sajdah 0 (not yet counted)
 * 4 -> Rakat 2, Sajdah 1
 * 5 -> Rakat 2, Sajdah 2
 * 6 -> Completed (Rakat 2, Sajdah 2)
 */
data class RakatSession(
    val prayerType: PrayerType = PrayerType.DHUHR,
    val completedSteps: Int = 0,
    val status: RakatSessionStatus = RakatSessionStatus.READY,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val totalRakats: Int
        get() = prayerType.totalRakats

    val totalSteps: Int
        get() = prayerType.totalSteps

    val isCompleted: Boolean
        get() = status == RakatSessionStatus.COMPLETED || completedSteps >= totalSteps

    val currentRakat: Int
        get() = if (isCompleted) {
            totalRakats
        } else {
            (completedSteps.coerceAtLeast(0) / PrayerType.STEPS_PER_RAKAT) + 1
        }

    val currentSajdah: Int
        get() = if (isCompleted) {
            2
        } else {
            completedSteps.coerceAtLeast(0) % PrayerType.STEPS_PER_RAKAT
        }

    val remainingSteps: Int
        get() = (totalSteps - completedSteps).coerceAtLeast(0)

    val progressFraction: Float
        get() = if (totalSteps > 0) (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f) else 0f

    val sajdahLabelFa: String
        get() = when {
            isCompleted -> "تکمیل شد"
            currentSajdah == 0 -> "ثبت نشده"
            currentSajdah == 1 -> "سجده اول"
            else -> "سجده دوم"
        }
}

data class ProximitySensorInfo(
    val available: Boolean = false,
    val name: String = "",
    val maximumRangeCm: Float = 0f,
    val isBinary: Boolean = false
)

data class RakatUiState(
    val session: RakatSession = RakatSession(),
    val settings: RakatSettings = RakatSettings(),
    val sensorInfo: ProximitySensorInfo = ProximitySensorInfo(),
    val sensorState: ProximityReadingState = ProximityReadingState.INACTIVE,
    val lastCountTimestampMillis: Long = 0L,
    val countPulseId: Long = 0L,
    val showResumePrompt: Boolean = false,
    val statusMessageFa: String? = null
)
