package com.calendarweather.app.rakat

import com.calendarweather.app.calendar.PersianDate

/**
 * Named daily prayers supported by the Rakat Counter.
 * Each Rakat consists of exactly 2 sequential Sajdah steps (Sajdah 1 -> Sajdah 2).
 */
enum class PrayerType(
    val shortLabelFa: String,
    val labelFa: String,
    val totalRakats: Int
) {
    FAJR("صبح", "نماز صبح", 2),
    DHUHR("ظهر", "نماز ظهر", 4),
    ASR("عصر", "نماز عصر", 4),
    MAGHRIB("مغرب", "نماز مغرب", 3),
    ISHA("عشاء", "نماز عشاء", 4);

    val totalSteps: Int
        get() = totalRakats * STEPS_PER_RAKAT

    companion object {
        const val STEPS_PER_RAKAT = 2
    }
}

/**
 * Lifecycle status of a prayer counting session.
 * PAUSED is retained for safe deserialization of previously stored sessions.
 */
enum class RakatSessionStatus(val labelFa: String) {
    READY("آماده شروع"),
    COUNTING("در حال شمارش"),
    PAUSED("متوقف شده"),
    COMPLETED("نماز تکمیل شد")
}

data class RakatSettings(
    val vibrationEnabled: Boolean = true
)

/**
 * Session state using [completedSteps] as the single source of truth so Rakat,
 * Sajdah, and arrow indicators never go out of sync.
 *
 * Example for Fajr (2 Rakats, 4 counting taps + 1 separate completion tap):
 * 0 -> Idle ("بسم الله", no arrows)
 * 1 -> Rakat 1, Sajdah 1 (1 upward arrow, 1 downward arrow, "سجده اول")
 * 2 -> Rakat 1, Sajdah 2 (1 upward arrow, 2 downward arrows, "سجده دوم")
 * 3 -> Rakat 2, Sajdah 1 (2 upward arrows, 1 downward arrow, "سجده اول")
 * 4 -> Final Sajdah completed (Rakat 2, Sajdah 2; 2 up, 2 down; "تقبل الله" NOT shown yet)
 * 5 (separate tap) -> Displays "تقبل الله" (0 arrows; no count increase, no new prayer)
 */
data class RakatSession(
    val prayerType: PrayerType = PrayerType.DHUHR,
    val completedSteps: Int = 0,
    val status: RakatSessionStatus = RakatSessionStatus.READY,
    val completionPhraseShown: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val totalRakats: Int
        get() = prayerType.totalRakats

    val totalSteps: Int
        get() = prayerType.totalSteps

    val isCompleted: Boolean
        get() = status == RakatSessionStatus.COMPLETED || completedSteps >= totalSteps

    val isIdle: Boolean
        get() = completedSteps <= 0 && !isCompleted

    val isActive: Boolean
        get() = completedSteps > 0 && !isCompleted

    val showCompletionPhrase: Boolean
        get() = isCompleted && completionPhraseShown

    val currentRakat: Int
        get() = when {
            isIdle -> 0
            isCompleted -> totalRakats
            else -> ((completedSteps - 1) / PrayerType.STEPS_PER_RAKAT) + 1
        }

    val currentSajdah: Int
        get() = when {
            isIdle -> 0
            isCompleted -> PrayerType.STEPS_PER_RAKAT
            else -> ((completedSteps - 1) % PrayerType.STEPS_PER_RAKAT) + 1
        }

    /** Exact number of upward arrows to render in the center of the Mihrab. */
    val upArrowCount: Int
        get() = if (isIdle || showCompletionPhrase) 0 else currentRakat

    /** Exact number of downward arrows to render in the lower section of the Mihrab. */
    val downArrowCount: Int
        get() = if (isIdle || showCompletionPhrase) 0 else currentSajdah

    /** True when the Mihrab should show the initial "بسم الله" idle screen. */
    val showInitialDisplay: Boolean
        get() = isIdle

    val remainingSteps: Int
        get() = (totalSteps - completedSteps).coerceAtLeast(0)

    val progressFraction: Float
        get() = if (totalSteps > 0) (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f) else 0f

    val rakatTitleFa: String
        get() = when (currentRakat) {
            1 -> "رکعت اول"
            2 -> "رکعت دوم"
            3 -> "رکعت سوم"
            4 -> "رکعت چهارم"
            else -> if (currentRakat > 0) "رکعت ${PersianDate.faNum(currentRakat)}" else ""
        }

    val sajdahLabelFa: String
        get() = when {
            showCompletionPhrase -> COMPLETION_PHRASE_FA
            isIdle -> "آماده شروع"
            currentSajdah == 1 -> "سجده اول"
            else -> "سجده دوم"
        }

    companion object {
        const val INITIAL_PHRASE_FA = "بسم الله"
        const val COMPLETION_PHRASE_FA = "تقبل الله"
    }
}

data class RakatUiState(
    val session: RakatSession = RakatSession(),
    val settings: RakatSettings = RakatSettings(),
    val lastTapTimestampMillis: Long = 0L,
    val countPulseId: Long = 0L,
    val pendingPrayerChange: PrayerType? = null,
    val showResetConfirm: Boolean = false,
    val showResumePrompt: Boolean = false,
    val statusMessageFa: String? = null
)
