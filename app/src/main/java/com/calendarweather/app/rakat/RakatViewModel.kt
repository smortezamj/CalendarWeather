package com.calendarweather.app.rakat

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * ViewModel for the Prayer Rakat Counter ("رکعت‌شمار").
 * Delegates all counting, debouncing, completion acknowledgment, reset, and prayer-switch
 * guard logic to [RakatStateMachine].
 */
class RakatViewModel(app: Application) : AndroidViewModel(app) {

    private val store = RakatStore(app)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<RakatUiState> = _uiState

    private fun buildInitialState(): RakatUiState {
        val loadedSettings = store.loadSettings()
        val savedSession = store.loadSession()
        val shouldPromptResume = savedSession != null && savedSession.isActive

        val initialSession = when {
            shouldPromptResume -> savedSession!!
            savedSession != null -> RakatSession(prayerType = savedSession.prayerType)
            else -> RakatSession()
        }

        return RakatUiState(
            session = initialSession,
            settings = loadedSettings,
            showResumePrompt = shouldPromptResume
        )
    }

    /**
     * Handles a tap on the main Mihrab area:
     * - Idle/Counting: advances by 1 Sajdah with anti-bounce debounce.
     * - Final Sajdah: completes counting without displaying "تقبل الله" yet.
     * - Next separate tap: reveals "تقبل الله" without changing counts or starting a new prayer.
     * - Further taps while "تقبل الله" is shown: ignored.
     */
    fun onMihrabTap() {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        if (state.showResumePrompt || state.showResetConfirm || state.pendingPrayerChange != null) {
            return
        }

        val result = RakatStateMachine.onTap(
            session = state.session,
            nowMillis = now,
            lastTapTimestampMillis = state.lastTapTimestampMillis
        )

        if (!result.accepted) return

        store.saveSession(result.session)
        _uiState.value = state.copy(
            session = result.session,
            lastTapTimestampMillis = result.lastTapTimestampMillis,
            countPulseId = state.countPulseId + 1L,
            statusMessageFa = if (result.completionPhraseShownNow) {
                RakatSession.COMPLETION_PHRASE_FA
            } else {
                null
            }
        )

        if (state.settings.vibrationEnabled) {
            vibrate(isCompletion = result.completedNow || result.completionPhraseShownNow)
        }
    }

    /**
     * Requests switching to [targetPrayer]. Shows a Persian confirmation dialog if an active
     * counting session is in progress.
     */
    fun onPrayerSelected(targetPrayer: PrayerType) {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val result = RakatStateMachine.requestPrayerChange(
            session = state.session,
            targetPrayer = targetPrayer,
            confirmed = false,
            nowMillis = now
        )
        if (result.requiresConfirmation) {
            _uiState.value = state.copy(pendingPrayerChange = targetPrayer)
            return
        }
        if (result.changed) {
            applyNewSession(result.session)
        }
    }

    fun confirmPrayerChange() {
        val state = _uiState.value
        val target = state.pendingPrayerChange ?: return
        val result = RakatStateMachine.requestPrayerChange(
            session = state.session,
            targetPrayer = target,
            confirmed = true,
            nowMillis = System.currentTimeMillis()
        )
        if (result.changed) {
            applyNewSession(result.session)
        } else {
            _uiState.value = state.copy(pendingPrayerChange = null)
        }
    }

    fun dismissPrayerChange() {
        _uiState.value = _uiState.value.copy(pendingPrayerChange = null)
    }

    /**
     * Requests resetting the current session. Active sessions require confirmation first.
     */
    fun onResetRequested() {
        val state = _uiState.value
        val result = RakatStateMachine.requestReset(
            session = state.session,
            confirmed = false,
            nowMillis = System.currentTimeMillis()
        )
        if (result.requiresConfirmation) {
            _uiState.value = state.copy(showResetConfirm = true)
            return
        }
        if (result.changed) {
            applyNewSession(result.session, clearStorage = true)
        }
    }

    fun confirmReset() {
        val state = _uiState.value
        val result = RakatStateMachine.requestReset(
            session = state.session,
            confirmed = true,
            nowMillis = System.currentTimeMillis()
        )
        applyNewSession(result.session, clearStorage = true)
    }

    fun dismissReset() {
        _uiState.value = _uiState.value.copy(showResetConfirm = false)
    }

    fun resumeSavedSession() {
        _uiState.value = _uiState.value.copy(
            showResumePrompt = false,
            statusMessageFa = null
        )
    }

    fun discardSavedSession() {
        val prayerType = _uiState.value.session.prayerType
        applyNewSession(
            RakatSession(
                prayerType = prayerType,
                completedSteps = 0,
                status = RakatSessionStatus.READY,
                completionPhraseShown = false,
                updatedAtMillis = System.currentTimeMillis()
            ),
            clearStorage = true
        )
    }

    fun toggleVibration() {
        val current = _uiState.value.settings
        val updated = current.copy(vibrationEnabled = !current.vibrationEnabled)
        store.saveSettings(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    private fun applyNewSession(session: RakatSession, clearStorage: Boolean = false) {
        if (clearStorage) {
            store.clearSession()
        }
        store.saveSession(session)
        _uiState.value = _uiState.value.copy(
            session = session,
            lastTapTimestampMillis = 0L,
            pendingPrayerChange = null,
            showResetConfirm = false,
            showResumePrompt = false,
            statusMessageFa = null
        )
    }

    private fun vibrate(isCompletion: Boolean) {
        val app = getApplication<Application>()
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isCompletion) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(longArrayOf(0, 70, 90, 120), -1)
                    )
                } else {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isCompletion) 160L else 40L)
            }
        }
    }
}
