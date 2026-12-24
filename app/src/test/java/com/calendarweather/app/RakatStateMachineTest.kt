package com.calendarweather.app

import com.calendarweather.app.rakat.PrayerType
import com.calendarweather.app.rakat.RakatSession
import com.calendarweather.app.rakat.RakatSessionStatus
import com.calendarweather.app.rakat.RakatStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive verification of all Rakat Counter state machine rules:
 * - Exact tap counts for all 5 daily prayers (2 Sajdahs per Rakat).
 * - Arrow counts matching current Rakat and Sajdah.
 * - Completed sessions ignore extra taps and never restart on the completing tap.
 * - Reset and active prayer-switch confirmation guards.
 * - Anti-bounce debounce protection against rapid double-taps.
 */
class RakatStateMachineTest {

    private fun runTaps(prayer: PrayerType, tapCount: Int, startTime: Long = 1_000L): RakatStateMachine.TapResult {
        var session = RakatSession(prayerType = prayer, updatedAtMillis = startTime)
        var lastTap = 0L
        var result = RakatStateMachine.TapResult(
            session = session,
            accepted = false,
            completedNow = false,
            lastTapTimestampMillis = 0L
        )
        for (i in 0 until tapCount) {
            val now = startTime + (i * (RakatStateMachine.TAP_DEBOUNCE_MILLIS + 100L))
            result = RakatStateMachine.onTap(session, nowMillis = now, lastTapTimestampMillis = lastTap)
            session = result.session
            lastTap = result.lastTapTimestampMillis
        }
        return result
    }

    @Test
    fun test01_fajrCompletesAfterExactlyFourTaps() {
        val afterThree = runTaps(PrayerType.FAJR, 3)
        assertFalse(afterThree.session.isCompleted)
        assertEquals(3, afterThree.session.completedSteps)

        val afterFour = RakatStateMachine.onTap(
            afterThree.session,
            nowMillis = afterThree.lastTapTimestampMillis + RakatStateMachine.TAP_DEBOUNCE_MILLIS,
            lastTapTimestampMillis = afterThree.lastTapTimestampMillis
        )
        assertTrue(afterFour.accepted)
        assertTrue(afterFour.completedNow)
        assertTrue(afterFour.session.isCompleted)
        assertEquals(RakatSessionStatus.COMPLETED, afterFour.session.status)
        assertEquals(4, afterFour.session.completedSteps)
        assertTrue(afterFour.session.showInitialDisplay)
    }

    @Test
    fun test02_dhuhrCompletesAfterExactlyEightTaps() {
        val afterSeven = runTaps(PrayerType.DHUHR, 7)
        assertFalse(afterSeven.session.isCompleted)
        assertEquals(7, afterSeven.session.completedSteps)

        val afterEight = runTaps(PrayerType.DHUHR, 8)
        assertTrue(afterEight.completedNow)
        assertTrue(afterEight.session.isCompleted)
        assertEquals(8, afterEight.session.completedSteps)
    }

    @Test
    fun test03_asrCompletesAfterExactlyEightTaps() {
        val afterSeven = runTaps(PrayerType.ASR, 7)
        assertFalse(afterSeven.session.isCompleted)

        val afterEight = runTaps(PrayerType.ASR, 8)
        assertTrue(afterEight.completedNow)
        assertTrue(afterEight.session.isCompleted)
        assertEquals(8, afterEight.session.completedSteps)
    }

    @Test
    fun test04_maghribCompletesAfterExactlySixTaps() {
        val afterFive = runTaps(PrayerType.MAGHRIB, 5)
        assertFalse(afterFive.session.isCompleted)

        val afterSix = runTaps(PrayerType.MAGHRIB, 6)
        assertTrue(afterSix.completedNow)
        assertTrue(afterSix.session.isCompleted)
        assertEquals(6, afterSix.session.completedSteps)
    }

    @Test
    fun test05_ishaCompletesAfterExactlyEightTaps() {
        val afterSeven = runTaps(PrayerType.ISHA, 7)
        assertFalse(afterSeven.session.isCompleted)

        val afterEight = runTaps(PrayerType.ISHA, 8)
        assertTrue(afterEight.completedNow)
        assertTrue(afterEight.session.isCompleted)
        assertEquals(8, afterEight.session.completedSteps)
    }

    @Test
    fun test06_eachRakatHasExactlyTwoSajdahs() {
        assertEquals(2, PrayerType.STEPS_PER_RAKAT)
        var session = RakatSession(prayerType = PrayerType.DHUHR)
        var lastTap = 0L
        val expectedLabels = listOf(
            "سجده اول", "سجده دوم",
            "سجده اول", "سجده دوم",
            "سجده اول", "سجده دوم",
            "سجده اول"
        )
        for ((index, label) in expectedLabels.withIndex()) {
            val res = RakatStateMachine.onTap(session, nowMillis = 1_000L + index * 1_000L, lastTapTimestampMillis = lastTap)
            session = res.session
            lastTap = res.lastTapTimestampMillis
            val expectedSajdah = (index % 2) + 1
            assertEquals("Wrong Sajdah at tap ${index + 1}", expectedSajdah, session.currentSajdah)
            assertEquals("Wrong Sajdah label at tap ${index + 1}", label, session.sajdahLabelFa)
        }
        val finalRes = RakatStateMachine.onTap(session, nowMillis = 9_000L, lastTapTimestampMillis = lastTap)
        assertEquals(2, finalRes.session.currentSajdah)
        assertTrue(finalRes.session.isCompleted)
    }

    @Test
    fun test07_upwardArrowCountMatchesCurrentRakat() {
        var session = RakatSession(prayerType = PrayerType.DHUHR)
        assertEquals(0, session.upArrowCount)

        val expectedRakats = listOf(1, 1, 2, 2, 3, 3, 4)
        var lastTap = 0L
        expectedRakats.forEachIndexed { idx, expectedRakat ->
            val res = RakatStateMachine.onTap(session, nowMillis = 1_000L + idx * 1_000L, lastTapTimestampMillis = lastTap)
            session = res.session
            lastTap = res.lastTapTimestampMillis
            assertEquals("Rakat mismatch at tap ${idx + 1}", expectedRakat, session.currentRakat)
            assertEquals("Upward arrows mismatch at tap ${idx + 1}", expectedRakat, session.upArrowCount)
        }

        // Upon completion, display returns to initial idle view with 0 arrows.
        val done = RakatStateMachine.onTap(session, nowMillis = 10_000L, lastTapTimestampMillis = lastTap)
        assertTrue(done.session.isCompleted)
        assertEquals(0, done.session.upArrowCount)
    }

    @Test
    fun test08_downwardArrowCountMatchesCurrentSajdah() {
        var session = RakatSession(prayerType = PrayerType.MAGHRIB)
        assertEquals(0, session.downArrowCount)

        val expectedSajdahs = listOf(1, 2, 1, 2, 1)
        var lastTap = 0L
        expectedSajdahs.forEachIndexed { idx, expectedSajdah ->
            val res = RakatStateMachine.onTap(session, nowMillis = 1_000L + idx * 1_000L, lastTapTimestampMillis = lastTap)
            session = res.session
            lastTap = res.lastTapTimestampMillis
            assertEquals("Sajdah mismatch at tap ${idx + 1}", expectedSajdah, session.currentSajdah)
            assertEquals("Downward arrows mismatch at tap ${idx + 1}", expectedSajdah, session.downArrowCount)
        }

        // Upon completion, display returns to initial idle view with 0 downward arrows.
        val done = RakatStateMachine.onTap(session, nowMillis = 8_000L, lastTapTimestampMillis = lastTap)
        assertTrue(done.session.isCompleted)
        assertEquals(0, done.session.downArrowCount)
    }

    @Test
    fun test09_noAdditionalTapChangesCompletedSession() {
        val completed = runTaps(PrayerType.FAJR, 4)
        assertTrue(completed.session.isCompleted)

        val extra1 = RakatStateMachine.onTap(
            completed.session,
            nowMillis = completed.lastTapTimestampMillis + 5_000L,
            lastTapTimestampMillis = completed.lastTapTimestampMillis
        )
        assertFalse(extra1.accepted)
        assertFalse(extra1.completedNow)
        assertEquals(completed.session, extra1.session)

        // Same tap / within cooldown cannot restart a new session.
        val immediateRestart = RakatStateMachine.startFreshFromTapAfterCompletion(
            completed.session,
            nowMillis = completed.lastTapTimestampMillis + 200L,
            completedAtMillis = completed.lastTapTimestampMillis
        )
        assertFalse(immediateRestart.accepted)
        assertTrue(immediateRestart.session.isCompleted)

        // Deliberate fresh tap after cooldown starts Rakat 1, Sajdah 1.
        val deliberateRestart = RakatStateMachine.startFreshFromTapAfterCompletion(
            completed.session,
            nowMillis = completed.lastTapTimestampMillis + RakatStateMachine.COMPLETION_RESTART_COOLDOWN_MILLIS + 100L,
            completedAtMillis = completed.lastTapTimestampMillis
        )
        assertTrue(deliberateRestart.accepted)
        assertEquals(1, deliberateRestart.session.completedSteps)
        assertEquals(1, deliberateRestart.session.currentRakat)
        assertEquals(1, deliberateRestart.session.currentSajdah)
    }

    @Test
    fun test10_resetReturnsCounterToInitialState() {
        val active = runTaps(PrayerType.DHUHR, 3).session
        assertTrue(active.isActive)

        // Unconfirmed reset on active session MUST require confirmation and preserve progress.
        val unconfirmed = RakatStateMachine.requestReset(active, confirmed = false)
        assertTrue(unconfirmed.requiresConfirmation)
        assertFalse(unconfirmed.changed)
        assertEquals(3, unconfirmed.session.completedSteps)

        // Confirmed reset returns cleanly to initial idle state.
        val confirmed = RakatStateMachine.requestReset(active, confirmed = true, nowMillis = 9_999L)
        assertFalse(confirmed.requiresConfirmation)
        assertTrue(confirmed.changed)
        assertTrue(confirmed.session.isIdle)
        assertTrue(confirmed.session.showInitialDisplay)
        assertEquals(PrayerType.DHUHR, confirmed.session.prayerType)
        assertEquals(0, confirmed.session.completedSteps)
        assertEquals(0, confirmed.session.upArrowCount)
        assertEquals(0, confirmed.session.downArrowCount)
        assertEquals(RakatSessionStatus.READY, confirmed.session.status)
    }

    @Test
    fun test11_changingPrayerWhileActiveCannotSilentlyDiscardProgress() {
        val active = runTaps(PrayerType.DHUHR, 4).session
        assertTrue(active.isActive)

        // Tapping same prayer is a harmless no-op.
        val samePrayer = RakatStateMachine.requestPrayerChange(active, PrayerType.DHUHR, confirmed = false)
        assertFalse(samePrayer.requiresConfirmation)
        assertFalse(samePrayer.changed)
        assertEquals(4, samePrayer.session.completedSteps)

        // Tapping another prayer without confirmation MUST guard progress.
        val blocked = RakatStateMachine.requestPrayerChange(active, PrayerType.MAGHRIB, confirmed = false)
        assertTrue(blocked.requiresConfirmation)
        assertFalse(blocked.changed)
        assertEquals(PrayerType.DHUHR, blocked.session.prayerType)
        assertEquals(4, blocked.session.completedSteps)

        // Confirming switches cleanly to the selected prayer at idle state.
        val switched = RakatStateMachine.requestPrayerChange(active, PrayerType.MAGHRIB, confirmed = true, nowMillis = 8_000L)
        assertFalse(switched.requiresConfirmation)
        assertTrue(switched.changed)
        assertEquals(PrayerType.MAGHRIB, switched.session.prayerType)
        assertEquals(0, switched.session.completedSteps)
        assertTrue(switched.session.isIdle)

        // Switching freely when idle or completed requires no confirmation.
        val idleSwitch = RakatStateMachine.requestPrayerChange(RakatSession(prayerType = PrayerType.FAJR), PrayerType.ASR)
        assertFalse(idleSwitch.requiresConfirmation)
        assertTrue(idleSwitch.changed)
        assertEquals(PrayerType.ASR, idleSwitch.session.prayerType)

        val completedSession = runTaps(PrayerType.FAJR, 4).session
        val completedSwitch = RakatStateMachine.requestPrayerChange(completedSession, PrayerType.ISHA)
        assertFalse(completedSwitch.requiresConfirmation)
        assertTrue(completedSwitch.changed)
        assertEquals(PrayerType.ISHA, completedSwitch.session.prayerType)
    }

    @Test
    fun test12_rapidTapsDoNotCauseDuplicateCounting() {
        val initial = RakatSession(prayerType = PrayerType.FAJR)
        val first = RakatStateMachine.onTap(initial, nowMillis = 1_000L, lastTapTimestampMillis = 0L)
        assertTrue(first.accepted)
        assertEquals(1, first.session.completedSteps)

        // Rapid taps inside 600ms debounce window are all rejected.
        val bounce1 = RakatStateMachine.onTap(first.session, nowMillis = 1_050L, lastTapTimestampMillis = first.lastTapTimestampMillis)
        val bounce2 = RakatStateMachine.onTap(bounce1.session, nowMillis = 1_300L, lastTapTimestampMillis = bounce1.lastTapTimestampMillis)
        val bounce3 = RakatStateMachine.onTap(bounce2.session, nowMillis = 1_599L, lastTapTimestampMillis = bounce2.lastTapTimestampMillis)

        assertFalse(bounce1.accepted)
        assertFalse(bounce2.accepted)
        assertFalse(bounce3.accepted)
        assertEquals(1, bounce3.session.completedSteps)

        // Tap once debounce window expires advances by exactly 1 step.
        val valid = RakatStateMachine.onTap(bounce3.session, nowMillis = 1_600L, lastTapTimestampMillis = bounce3.lastTapTimestampMillis)
        assertTrue(valid.accepted)
        assertEquals(2, valid.session.completedSteps)
        assertEquals(1, valid.session.currentRakat)
        assertEquals(2, valid.session.currentSajdah)
    }
}
