package com.calendarweather.app.rakat

/**
 * Pure JVM state machine governing Prayer Rakat Counter transitions.
 *
 * Completion sequence:
 * 1. Idle ("بسم الله", no arrows).
 * 2. Each valid debounced tap advances by exactly 1 Sajdah (2 Sajdahs per Rakat).
 * 3. The final Sajdah tap marks the session COMPLETED without showing "تقبل الله" yet.
 * 4. One additional separate debounced tap reveals "تقبل الله" without changing any count
 *    or starting a new prayer.
 * 5. Any further taps after "تقبل الله" is shown are strictly no-ops.
 */
object RakatStateMachine {

    const val TAP_DEBOUNCE_MILLIS = 600L

    data class TapResult(
        val session: RakatSession,
        val accepted: Boolean,
        val completedNow: Boolean,
        val completionPhraseShownNow: Boolean = false,
        val lastTapTimestampMillis: Long
    )

    data class GuardResult(
        val session: RakatSession,
        val requiresConfirmation: Boolean,
        val changed: Boolean
    )

    /**
     * Handles a single Mihrab tap with anti-bounce debounce protection.
     */
    fun onTap(
        session: RakatSession,
        nowMillis: Long,
        lastTapTimestampMillis: Long,
        debounceMillis: Long = TAP_DEBOUNCE_MILLIS
    ): TapResult {
        if (lastTapTimestampMillis > 0L && (nowMillis - lastTapTimestampMillis) < debounceMillis) {
            return TapResult(
                session = session,
                accepted = false,
                completedNow = false,
                completionPhraseShownNow = false,
                lastTapTimestampMillis = lastTapTimestampMillis
            )
        }

        if (session.isCompleted) {
            if (!session.completionPhraseShown) {
                // One separate tap after the final Sajdah reveals "تقبل الله"
                // without incrementing Rakat/Sajdah or starting a new prayer.
                val acknowledged = session.copy(
                    completionPhraseShown = true,
                    updatedAtMillis = nowMillis
                )
                return TapResult(
                    session = acknowledged,
                    accepted = true,
                    completedNow = false,
                    completionPhraseShownNow = true,
                    lastTapTimestampMillis = nowMillis
                )
            }
            // Already displaying "تقبل الله": strictly ignore additional taps.
            return TapResult(
                session = session,
                accepted = false,
                completedNow = false,
                completionPhraseShownNow = false,
                lastTapTimestampMillis = lastTapTimestampMillis
            )
        }

        val nextSteps = (session.completedSteps + 1).coerceAtMost(session.totalSteps)
        val completedNow = nextSteps >= session.totalSteps
        val updated = session.copy(
            completedSteps = nextSteps,
            status = if (completedNow) RakatSessionStatus.COMPLETED else RakatSessionStatus.COUNTING,
            // Final Sajdah completes counting, but MUST NOT show "تقبل الله" yet.
            completionPhraseShown = false,
            updatedAtMillis = nowMillis
        )
        return TapResult(
            session = updated,
            accepted = true,
            completedNow = completedNow,
            completionPhraseShownNow = false,
            lastTapTimestampMillis = nowMillis
        )
    }

    /**
     * Evaluates switching to [targetPrayer].
     * Active sessions require confirmation before discarding progress.
     */
    fun requestPrayerChange(
        session: RakatSession,
        targetPrayer: PrayerType,
        confirmed: Boolean = false,
        nowMillis: Long = session.updatedAtMillis
    ): GuardResult {
        if (session.prayerType == targetPrayer) {
            return GuardResult(session = session, requiresConfirmation = false, changed = false)
        }
        if (session.isActive && !confirmed) {
            return GuardResult(session = session, requiresConfirmation = true, changed = false)
        }
        val fresh = RakatSession(
            prayerType = targetPrayer,
            completedSteps = 0,
            status = RakatSessionStatus.READY,
            completionPhraseShown = false,
            updatedAtMillis = nowMillis
        )
        return GuardResult(session = fresh, requiresConfirmation = false, changed = true)
    }

    /**
     * Evaluates resetting the current session.
     * Active sessions require explicit confirmation before progress is discarded.
     */
    fun requestReset(
        session: RakatSession,
        confirmed: Boolean = false,
        nowMillis: Long = session.updatedAtMillis
    ): GuardResult {
        if (session.isActive && !confirmed) {
            return GuardResult(session = session, requiresConfirmation = true, changed = false)
        }
        if (session.isIdle) {
            return GuardResult(session = session, requiresConfirmation = false, changed = false)
        }
        val fresh = RakatSession(
            prayerType = session.prayerType,
            completedSteps = 0,
            status = RakatSessionStatus.READY,
            completionPhraseShown = false,
            updatedAtMillis = nowMillis
        )
        return GuardResult(session = fresh, requiresConfirmation = false, changed = true)
    }
}
