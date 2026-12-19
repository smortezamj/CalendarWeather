package com.calendarweather.app.rakat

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

data class RakatSession(
    val targetRakats: Int = 4,
    val currentRakat: Int = 0,
    val status: RakatSessionStatus = RakatSessionStatus.READY,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val remainingRakats: Int
        get() = (targetRakats - currentRakat).coerceAtLeast(0)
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
