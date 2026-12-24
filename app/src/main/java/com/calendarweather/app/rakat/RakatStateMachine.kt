package com.calendarweather.app.rakat

/**
 * Pure JVM state machine governing Prayer Rakat Counter transitions.
 * Kept free of Android framework dependencies so every counting rule, debounce
 * window, and confirmation guard can be deterministically unit-tested.
 */
object RakatStateMachine {

    const val TAP_DEBOUNCE_MILLIS = 600L
    const val COMPLETION_RESTART_COOLDOWN_MILLIS = 1200L

    data class TapResult(
        val session: RakatSession,
        val accepted: Boolean,
        val completedNow: Boolean,
        val lastTapTimestampMillis: Long
    )

    data class GuardResult(
        val session: RakatSession,
        val requiresConfirmation: Boolean,
        val changed: Boolean
    )

    /**
     * Advances the active or ready session by exactly one Sajdah step.
     * - Ignores rapid taps within [debounceMillis] to prevent accidental double-counting.
     * - Leaves a COMPLETED session strictly unchanged (additional taps are no-ops).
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
                lastTapTimestampMillis = lastTapTimestampMillis
            )
        }
        if (session.isCompleted) {
            return TapResult(
                session = session,
                accepted = false,
                completedNow = false,
                lastTapTimestampMillis = lastTapTimestampMillis
            )
        }

        val nextSteps = (session.completedSteps + 1).coerceAtMost(session.totalSteps)
        val completedNow = nextSteps >= session.totalSteps
        val updated = session.copy(
            completedSteps = nextSteps,
            status = if (completedNow) RakatSessionStatus.COMPLETED else RakatSessionStatus.COUNTING,
            updatedAtMillis = nowMillis
        )
        return TapResult(
            session = updated,
            accepted = true,
            completedNow = completedNow,
            lastTapTimestampMillis = nowMillis
        )
    }

    /**
     * Evaluates switching to [targetPrayer].
     * If a session is currently active (progress > 0 and not completed) and [confirmed] is false,
     * returns [GuardResult.requiresConfirmation] = true and leaves the session untouched.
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
            updatedAtMillis = nowMillis
        )
        return GuardResult(session = fresh, requiresConfirmation = false, changed = true)
    }

    /**
     * Starts a fresh counting session from a completed session ONLY on a deliberate new tap
     * after [cooldownMillis] has elapsed since completion. The completing tap itself can never
     * trigger a restart.
     */
    fun startFreshFromTapAfterCompletion(
        session: RakatSession,
        nowMillis: Long,
        completedAtMillis: Long,
        cooldownMillis: Long = COMPLETION_RESTART_COOLDOWN_MILLIS
    ): TapResult {
        if (!session.isCompleted) {
            return onTap(session, nowMillis, lastTapTimestampMillis = 0L)
        }
        if (completedAtMillis > 0L && (nowMillis - completedAtMillis) < cooldownMillis) {
            return TapResult(
                session = session,
                accepted = false,
                completedNow = false,
                lastTapTimestampMillis = completedAtMillis
            )
        }
        val fresh = RakatSession(
            prayerType = session.prayerType,
            completedSteps = 0,
            status = RakatSessionStatus.READY,
            updatedAtMillis = nowMillis
        )
        return onTap(fresh, nowMillis, lastTapTimestampMillis = 0L)
    }
}
