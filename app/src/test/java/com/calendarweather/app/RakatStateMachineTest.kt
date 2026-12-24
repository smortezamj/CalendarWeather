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
 * - Initial idle phrase is "بسم الله".
 * - Exact tap counts for all 5 daily prayers (2 Sajdahs per Rakat).
 * - Arrow counts match current Rakat and Sajdah.
 * - Final Sajdah completes counting without showing "تقبل الله" yet.
 * - One additional separate tap displays "تقبل الله" without changing counts or starting a new prayer.
 * - Further taps after "تقبل الله" are strictly ignored.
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
            completionPhraseShownNow = false,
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
    fun test01_fajrCompletesAfterExactlyFourTapsWithoutShowingPhraseYet() {
        val initial = RakatSession(prayerType = PrayerType.FAJR)
        assertTrue(initial.showInitialDisplay)
        assertEquals("بسم الله", RakatSession.INITIAL_PHRASE_FA)

        val afterThree = runTaps(PrayerType.FAJR, 3)
        assertFalse(afterThree.session.isCompleted)
        assertFalse(afterThree.session.showCompletionPhrase)
        assertEquals(3, afterThree.session.completedSteps)

        val afterFour = RakatStateMachine.onTap(
            afterThree.session,
            nowMillis = afterThree.lastTapTimestampMillis + RakatStateMachine.TAP_DEBOUNCE_MILLIS,
            lastTapTimestampMillis = afterThree.lastTapTimestampMillis
        )
        assertTrue(afterFour.accepted)
        assertTrue(afterFour.completedNow)
        assertFalse(afterFour.completionPhraseShownNow)
        assertTrue(afterFour.session.isCompleted)
        assertFalse(afterFour.session.showCompletionPhrase)
        assertEquals(RakatSessionStatus.COMPLETED, afterFour.session.status)
        assertEquals(4, afterFour.session.completedSteps)
    }

    @Test
    fun test02_dhuhrCompletesAfterExactlyEightTaps() {
        val afterSeven = runTaps(PrayerType.DHUHR, 7)
        assertFalse(afterSeven.session.isCompleted)
        assertEquals(7, afterSeven.session.completedSteps)

        val afterEight = runTaps(PrayerType.DHUHR, 8)
        assertTrue(afterEight.completedNow)
        assertTrue(afterEight.session.isCompleted)
        assertFalse(afterEight.session.showCompletionPhrase)
        assertEquals(8, afterEight.session.completedSteps)
    }

    @Test
    fun test03_asrCompletesAfterExactlyEightTaps() {
        val afterSeven = runTaps(PrayerType.ASR, 7)
        assertFalse(afterSeven.session.isCompleted)

        val afterEight = runTaps(PrayerType.ASR, 8)
        assertTrue(afterEight.completedNow)
        assertTrue(afterEight.session.isCompleted)
        assertFalse(afterEight.session.showCompletionPhrase)
        assertEquals(8, afterEight.session.completedSteps)
    }

    @Test
    fun test04_maghribCompletesAfterExactlySixTaps() {
        val afterFive = runTaps(PrayerType.MAGHRIB, 5)
        assertFalse(afterFive.session.isCompleted)

        val afterSix = runTaps(PrayerType.MAGHRIB, 6)
        assertTrue(afterSix.completedNow)
        assertTrue(afterSix.session.isCompleted)
        assertFalse(afterSix.session.showCompletionPhrase)
        assertEquals(6, afterSix.session.completedSteps)
    }

    @Test
    fun test05_ishaCompletesAfterExactlyEightTaps() {
        val afterSeven = runTaps(PrayerType.ISHA, 7)
        assertFalse(afterSeven.session.isCompleted)

        val afterEight = runTaps(PrayerType.ISHA, 8)
        assertTrue(afterEight.completedNow)
        assertTrue(afterEight.session.isCompleted)
        assertFalse(afterEight.session.showCompletionPhrase)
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
            "سجده اول", "سجده دوم"
        )
        for ((index, label) in expectedLabels.withIndex()) {
            val res = RakatStateMachine.onTap(session, nowMillis = 1_000L + index * 1_000L, lastTapTimestampMillis = lastTap)
            session = res.session
            lastTap = res.lastTapTimestampMillis
            val expectedSajdah = (index % 2) + 1
            assertEquals("Wrong Sajdah at tap ${index + 1}", expectedSajdah, session.currentSajdah)
            assertEquals("Wrong Sajdah label at tap ${index + 1}", label, session.sajdahLabelFa)
            assertFalse("Completion phrase must not appear on counting tap ${index + 1}", session.showCompletionPhrase)
        }
        assertTrue(session.isCompleted)
    }

    @Test
    fun test07_upwardArrowCountMatchesCurrentRakat() {
        var session = RakatSession(prayerType = PrayerType.DHUHR)
        assertEquals(0, session.upArrowCount)

        val expectedRakats = listOf(1, 1, 2, 2, 3, 3, 4, 4)
        var lastTap = 0L
        expectedRakats.forEachIndexed { idx, expectedRakat ->
            val res = RakatStateMachine.onTap(session, nowMillis = 1_000L + idx * 1_000L, lastTapTimestampMillis = lastTap)
            session = res.session
            lastTap = res.lastTapTimestampMillis
            assertEquals("Rakat mismatch at tap ${idx + 1}", expectedRakat, session.currentRakat)
            assertEquals("Upward arrows mismatch at tap ${idx + 1}", expectedRakat, session.upArrowCount)
        }

        // Separate tap reveals "تقبل الله" with 0 upward arrows.
        val phraseStep = RakatStateMachine.onTap(session, nowMillis = 10_000L, lastTapTimestampMillis = lastTap)
        assertTrue(phraseStep.session.showCompletionPhrase)
        assertEquals(0, phraseStep.session.upArrowCount)
    }

    @Test
    fun test08_downwardArrowCountMatchesCurrentSajdah() {
        var session = RakatSession(prayerType = PrayerType.MAGHRIB)
        assertEquals(0, session.downArrowCount)

        val expectedSajdahs = listOf(1, 2, 1, 2, 1, 2)
        var lastTap = 0L
        expectedSajdahs.forEachIndexed { idx, expectedSajdah ->
            val res = RakatStateMachine.onTap(session, nowMillis = 1_000L + idx * 1_000L, lastTapTimestampMillis = lastTap)
            session = res.session
            lastTap = res.lastTapTimestampMillis
            assertEquals("Sajdah mismatch at tap ${idx + 1}", expectedSajdah, session.currentSajdah)
            assertEquals("Downward arrows mismatch at tap ${idx + 1}", expectedSajdah, session.downArrowCount)
        }

        // Separate tap reveals "تقبل الله" with 0 downward arrows.
        val phraseStep = RakatStateMachine.onTap(session, nowMillis = 8_000L, lastTapTimestampMillis = lastTap)
        assertTrue(phraseStep.session.showCompletionPhrase)
        assertEquals(0, phraseStep.session.downArrowCount)
    }

    @Test
    fun test09_separateTapShowsTaqabbalAllahWithoutIncrementOrRestartAndIgnoresFurtherTaps() {
        val completed = runTaps(PrayerType.FAJR, 4)
        assertTrue(completed.session.isCompleted)
        assertFalse(completed.session.showCompletionPhrase)

        // Rapid accidental tap right after final Sajdah is debounced and does not show phrase yet.
        val bounce = RakatStateMachine.onTap(
            completed.session,
            nowMillis = completed.lastTapTimestampMillis + 200L,
            lastTapTimestampMillis = completed.lastTapTimestampMillis
        )
        assertFalse(bounce.accepted)
        assertFalse(bounce.session.showCompletionPhrase)

        // One separate debounced tap reveals EXACT phrase "تقبل الله".
        val acknowledge = RakatStateMachine.onTap(
            completed.session,
            nowMillis = completed.lastTapTimestampMillis + RakatStateMachine.TAP_DEBOUNCE_MILLIS,
            lastTapTimestampMillis = completed.lastTapTimestampMillis
        )
        assertTrue(acknowledge.accepted)
        assertTrue(acknowledge.completionPhraseShownNow)
        assertTrue(acknowledge.session.showCompletionPhrase)
        assertEquals("تقبل الله", acknowledge.session.sajdahLabelFa)
        assertFalse(acknowledge.session.sajdahLabelFa.contains("قبول باشد"))
        // Must NOT increment Rakat or Sajdah or start a new prayer.
        assertEquals(4, acknowledge.session.completedSteps)
        assertEquals(2, acknowledge.session.currentRakat)
        assertEquals(2, acknowledge.session.currentSajdah)
        assertEquals(RakatSessionStatus.COMPLETED, acknowledge.session.status)
        assertEquals(PrayerType.FAJR, acknowledge.session.prayerType)
        assertEquals(0, acknowledge.session.upArrowCount)
        assertEquals(0, acknowledge.session.downArrowCount)

        // Any further taps after "تقبل الله" are strictly ignored.
        val extra = RakatStateMachine.onTap(
            acknowledge.session,
            nowMillis = acknowledge.lastTapTimestampMillis + 5_000L,
            lastTapTimestampMillis = acknowledge.lastTapTimestampMillis
        )
        assertFalse(extra.accepted)
        assertFalse(extra.completedNow)
        assertFalse(extra.completionPhraseShownNow)
        assertEquals(acknowledge.session, extra.session)
    }

    @Test
    fun test10_resetReturnsCounterToInitialState() {
        val active = runTaps(PrayerType.DHUHR, 3).session
        assertTrue(active.isActive)

        val unconfirmed = RakatStateMachine.requestReset(active, confirmed = false)
        assertTrue(unconfirmed.requiresConfirmation)
        assertFalse(unconfirmed.changed)
        assertEquals(3, unconfirmed.session.completedSteps)

        val confirmed = RakatStateMachine.requestReset(active, confirmed = true, nowMillis = 9_999L)
        assertFalse(confirmed.requiresConfirmation)
        assertTrue(confirmed.changed)
        assertTrue(confirmed.session.isIdle)
        assertTrue(confirmed.session.showInitialDisplay)
        assertFalse(confirmed.session.completionPhraseShown)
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

        val samePrayer = RakatStateMachine.requestPrayerChange(active, PrayerType.DHUHR, confirmed = false)
        assertFalse(samePrayer.requiresConfirmation)
        assertFalse(samePrayer.changed)
        assertEquals(4, samePrayer.session.completedSteps)

        val blocked = RakatStateMachine.requestPrayerChange(active, PrayerType.MAGHRIB, confirmed = false)
        assertTrue(blocked.requiresConfirmation)
        assertFalse(blocked.changed)
        assertEquals(PrayerType.DHUHR, blocked.session.prayerType)
        assertEquals(4, blocked.session.completedSteps)

        val switched = RakatStateMachine.requestPrayerChange(active, PrayerType.MAGHRIB, confirmed = true, nowMillis = 8_000L)
        assertFalse(switched.requiresConfirmation)
        assertTrue(switched.changed)
        assertEquals(PrayerType.MAGHRIB, switched.session.prayerType)
        assertEquals(0, switched.session.completedSteps)
        assertTrue(switched.session.isIdle)

        val idleSwitch = RakatStateMachine.requestPrayerChange(RakatSession(prayerType = PrayerType.FAJR), PrayerType.ASR)
        assertFalse(idleSwitch.requiresConfirmation)
        assertTrue(idleSwitch.changed)
        assertEquals(PrayerType.ASR, idleSwitch.session.prayerType)

        // Switching after completion ("تقبل الله") works cleanly with no confirmation.
        val afterPhrase = runTaps(PrayerType.FAJR, 5).session
        assertTrue(afterPhrase.showCompletionPhrase)
        val completedSwitch = RakatStateMachine.requestPrayerChange(afterPhrase, PrayerType.ISHA)
        assertFalse(completedSwitch.requiresConfirmation)
        assertTrue(completedSwitch.changed)
        assertEquals(PrayerType.ISHA, completedSwitch.session.prayerType)
        assertTrue(completedSwitch.session.isIdle)
        assertFalse(completedSwitch.session.completionPhraseShown)
    }

    @Test
    fun test12_rapidTapsDoNotCauseDuplicateCounting() {
        val initial = RakatSession(prayerType = PrayerType.FAJR)
        val first = RakatStateMachine.onTap(initial, nowMillis = 1_000L, lastTapTimestampMillis = 0L)
        assertTrue(first.accepted)
        assertEquals(1, first.session.completedSteps)

        val bounce1 = RakatStateMachine.onTap(first.session, nowMillis = 1_050L, lastTapTimestampMillis = first.lastTapTimestampMillis)
        val bounce2 = RakatStateMachine.onTap(bounce1.session, nowMillis = 1_300L, lastTapTimestampMillis = bounce1.lastTapTimestampMillis)
        val bounce3 = RakatStateMachine.onTap(bounce2.session, nowMillis = 1_599L, lastTapTimestampMillis = bounce2.lastTapTimestampMillis)

        assertFalse(bounce1.accepted)
        assertFalse(bounce2.accepted)
        assertFalse(bounce3.accepted)
        assertEquals(1, bounce3.session.completedSteps)

        val valid = RakatStateMachine.onTap(bounce3.session, nowMillis = 1_600L, lastTapTimestampMillis = bounce3.lastTapTimestampMillis)
        assertTrue(valid.accepted)
        assertEquals(2, valid.session.completedSteps)
        assertEquals(1, valid.session.currentRakat)
        assertEquals(2, valid.session.currentSajdah)
    }
}
