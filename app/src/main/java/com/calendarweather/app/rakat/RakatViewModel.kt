package com.calendarweather.app.rakat

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Independent ViewModel managing the Prayer Rakat Counter state, session persistence,
 * manual touch debouncing, and proximity sensor detection cycles.
 */
class RakatViewModel(app: Application) : AndroidViewModel(app) {

    private val store = RakatStore(app)
    private val sensorManager = app.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private val sensorInfo = buildSensorInfo(proximitySensor)

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<RakatUiState> = _uiState

    // Proximity cycle tracking to eliminate noise and duplicate counts.
    private var nearCandidateSinceMillis: Long? = null
    private var armedAfterFar: Boolean = true
    private var nearCycleCounted: Boolean = false
    private var pendingNearJob: Job? = null
    private var cooldownJob: Job? = null

    private fun buildSensorInfo(sensor: Sensor?): ProximitySensorInfo {
        if (sensor == null) return ProximitySensorInfo(available = false)
        val range = sensor.maximumRange.coerceAtLeast(0f)
        // Many Android phones report strictly 0f (near) and maximumRange (far).
        val isBinary = range <= 5f && sensor.resolution >= range * 0.5f
        return ProximitySensorInfo(
            available = true,
            name = sensor.name.orEmpty(),
            maximumRangeCm = range,
            isBinary = isBinary
        )
    }

    private fun buildInitialState(): RakatUiState {
        val loadedSettings = store.loadSettings().let { settings ->
            if (!sensorInfo.available && settings.mode == RakatCountMode.PROXIMITY) {
                settings.copy(mode = RakatCountMode.MANUAL)
            } else {
                settings
            }
        }
        val savedSession = store.loadSession()
        val shouldPromptResume = savedSession != null &&
            savedSession.completedSteps > 0 &&
            savedSession.status != RakatSessionStatus.COMPLETED

        val initialSession = when {
            shouldPromptResume -> savedSession!!.copy(status = RakatSessionStatus.PAUSED)
            savedSession != null -> RakatSession(prayerType = savedSession.prayerType)
            else -> RakatSession()
        }

        val initialSensorState = when {
            !sensorInfo.available -> ProximityReadingState.UNAVAILABLE
            loadedSettings.mode == RakatCountMode.PROXIMITY -> ProximityReadingState.FAR
            else -> ProximityReadingState.INACTIVE
        }

        return RakatUiState(
            session = initialSession,
            settings = loadedSettings,
            sensorInfo = sensorInfo,
            sensorState = initialSensorState,
            showResumePrompt = shouldPromptResume
        )
    }

    fun selectPrayer(prayerType: PrayerType) {
        val current = _uiState.value.session
        if (current.prayerType == prayerType &&
            current.completedSteps == 0 &&
            current.status == RakatSessionStatus.READY
        ) {
            return
        }
        cancelProximityTimers()
        resetProximityCycle()
        val updated = RakatSession(
            prayerType = prayerType,
            completedSteps = 0,
            status = RakatSessionStatus.READY,
            updatedAtMillis = System.currentTimeMillis()
        )
        store.saveSession(updated)
        _uiState.value = _uiState.value.copy(
            session = updated,
            showResumePrompt = false,
            lastCountTimestampMillis = 0L,
            statusMessageFa = "${prayerType.labelFa} (${com.calendarweather.app.calendar.PersianDate.faNum(prayerType.totalRakats)} رکعت) انتخاب شد",
            sensorState = idleSensorState()
        )
    }

    fun startOrResume() {
        val current = _uiState.value.session
        if (current.status == RakatSessionStatus.COMPLETED) {
            startNewSession()
            return
        }
        resetProximityCycle()
        val updated = current.copy(
            status = RakatSessionStatus.COUNTING,
            updatedAtMillis = System.currentTimeMillis()
        )
        store.saveSession(updated)
        _uiState.value = _uiState.value.copy(
            session = updated,
            showResumePrompt = false,
            statusMessageFa = null,
            sensorState = activeSensorState()
        )
    }

    fun pause() {
        val current = _uiState.value.session
        if (current.status != RakatSessionStatus.COUNTING) return
        cancelProximityTimers()
        val updated = current.copy(
            status = RakatSessionStatus.PAUSED,
            updatedAtMillis = System.currentTimeMillis()
        )
        store.saveSession(updated)
        _uiState.value = _uiState.value.copy(
            session = updated,
            sensorState = idleSensorState()
        )
    }

    fun startNewSession() {
        cancelProximityTimers()
        resetProximityCycle()
        val prayerType = _uiState.value.session.prayerType
        val updated = RakatSession(
            prayerType = prayerType,
            completedSteps = 0,
            status = RakatSessionStatus.READY,
            updatedAtMillis = System.currentTimeMillis()
        )
        store.clearSession()
        store.saveSession(updated)
        _uiState.value = _uiState.value.copy(
            session = updated,
            showResumePrompt = false,
            statusMessageFa = null,
            lastCountTimestampMillis = 0L,
            sensorState = idleSensorState()
        )
    }

    fun resumeSavedSession() {
        startOrResume()
    }

    fun discardSavedSession() {
        startNewSession()
    }

    /**
     * Registers a single manual touch count with anti-bounce protection.
     */
    fun onManualTouchCount() {
        val state = _uiState.value
        val session = state.session
        if (session.status == RakatSessionStatus.COMPLETED) return
        if (session.status == RakatSessionStatus.PAUSED) {
            _uiState.value = state.copy(statusMessageFa = "برای ادامه شمارش، دکمه ادامه را بزنید")
            return
        }
        val now = System.currentTimeMillis()
        if (now - state.lastCountTimestampMillis < MANUAL_DEBOUNCE_MILLIS) return

        // Automatically transition READY -> COUNTING on the first intentional tap.
        if (session.status == RakatSessionStatus.READY) {
            _uiState.value = state.copy(
                session = session.copy(status = RakatSessionStatus.COUNTING)
            )
        }
        advanceStep(now)
    }

    /**
     * Handles raw distance events from Sensor.TYPE_PROXIMITY.
     * Counts at most once per debounced FAR -> NEAR cycle and enforces cooldown before re-arming.
     */
    fun onProximityChanged(distanceCm: Float) {
        val state = _uiState.value
        if (!state.sensorInfo.available) return
        if (state.settings.mode != RakatCountMode.PROXIMITY) return
        if (state.session.status != RakatSessionStatus.COUNTING) return

        val threshold = proximityThreshold(state.sensorInfo, state.settings.sensitivity)
        val isNear = distanceCm < threshold
        val now = System.currentTimeMillis()
        val cooldownMillis = state.settings.cooldownSeconds * 1000L

        if (!isNear) {
            // Leaving NEAR state cancels any unconfirmed flicker and re-arms once cooldown expires.
            pendingNearJob?.cancel()
            pendingNearJob = null
            nearCandidateSinceMillis = null
            nearCycleCounted = false

            val elapsedSinceCount = now - state.lastCountTimestampMillis
            if (state.lastCountTimestampMillis > 0L && elapsedSinceCount < cooldownMillis) {
                armedAfterFar = false
                scheduleCooldownEnd(cooldownMillis - elapsedSinceCount)
                _uiState.value = _uiState.value.copy(sensorState = ProximityReadingState.COOLDOWN)
            } else {
                armedAfterFar = true
                _uiState.value = _uiState.value.copy(sensorState = ProximityReadingState.FAR)
            }
            return
        }

        // Sensor is in NEAR state.
        if (nearCycleCounted || !armedAfterFar) {
            _uiState.value = _uiState.value.copy(sensorState = ProximityReadingState.NEAR_LOCKED)
            return
        }
        val elapsedSinceCount = now - state.lastCountTimestampMillis
        if (state.lastCountTimestampMillis > 0L && elapsedSinceCount < cooldownMillis) {
            _uiState.value = _uiState.value.copy(sensorState = ProximityReadingState.COOLDOWN)
            return
        }

        if (nearCandidateSinceMillis == null) {
            nearCandidateSinceMillis = now
            val holdMillis = state.settings.sensitivity.holdMillis
            _uiState.value = _uiState.value.copy(sensorState = ProximityReadingState.NEAR_DETECTING)
            pendingNearJob?.cancel()
            pendingNearJob = viewModelScope.launch {
                delay(holdMillis)
                val latest = _uiState.value
                val stillValid = latest.session.status == RakatSessionStatus.COUNTING &&
                    latest.settings.mode == RakatCountMode.PROXIMITY &&
                    !nearCycleCounted &&
                    armedAfterFar &&
                    nearCandidateSinceMillis != null
                if (stillValid) {
                    nearCycleCounted = true
                    armedAfterFar = false
                    val confirmedAt = System.currentTimeMillis()
                    advanceStep(confirmedAt)
                    if (_uiState.value.session.status == RakatSessionStatus.COUNTING) {
                        _uiState.value = _uiState.value.copy(
                            sensorState = ProximityReadingState.NEAR_LOCKED
                        )
                    }
                }
            }
        }
    }

    fun onSensorPaused() {
        cancelProximityTimers()
        nearCandidateSinceMillis = null
        if (_uiState.value.sensorInfo.available) {
            _uiState.value = _uiState.value.copy(sensorState = ProximityReadingState.INACTIVE)
        }
    }

    fun onSensorResumed() {
        _uiState.value = _uiState.value.copy(sensorState = activeSensorState())
    }

    /**
     * Advances the prayer sequence by exactly one step (shared by manual touch and proximity sensor).
     * Each Rakat progresses through Sajdah 0 -> Sajdah 1 -> Sajdah 2 before moving to the next Rakat.
     */
    private fun advanceStep(timestampMillis: Long) {
        val current = _uiState.value.session
        if (current.isCompleted || current.completedSteps >= current.totalSteps) return

        val nextStep = current.completedSteps + 1
        val completed = nextStep >= current.totalSteps
        val updated = current.copy(
            completedSteps = nextStep,
            status = if (completed) RakatSessionStatus.COMPLETED else RakatSessionStatus.COUNTING,
            updatedAtMillis = timestampMillis
        )
        store.saveSession(updated)

        if (completed) {
            cancelProximityTimers()
        }

        _uiState.value = _uiState.value.copy(
            session = updated,
            lastCountTimestampMillis = timestampMillis,
            countPulseId = _uiState.value.countPulseId + 1L,
            statusMessageFa = if (completed) {
                "${updated.prayerType.labelFa} با موفقیت تکمیل شد؛ قبول باشد."
            } else {
                null
            },
            sensorState = if (completed) idleSensorState() else _uiState.value.sensorState
        )

        if (_uiState.value.settings.vibrationEnabled) {
            vibrate(isCompletion = completed)
        }
    }

    private fun scheduleCooldownEnd(remainingMillis: Long) {
        cooldownJob?.cancel()
        cooldownJob = viewModelScope.launch {
            delay(remainingMillis.coerceAtLeast(100L))
            val latest = _uiState.value
            if (latest.session.status == RakatSessionStatus.COUNTING &&
                latest.settings.mode == RakatCountMode.PROXIMITY &&
                nearCandidateSinceMillis == null
            ) {
                armedAfterFar = true
                _uiState.value = latest.copy(sensorState = ProximityReadingState.FAR)
            }
        }
    }

    private fun proximityThreshold(info: ProximitySensorInfo, sensitivity: RakatSensitivity): Float {
        if (info.maximumRangeCm <= 0f) return 1f
        return if (info.isBinary) {
            info.maximumRangeCm * 0.5f
        } else {
            (info.maximumRangeCm * sensitivity.nearRatio).coerceAtLeast(0.5f)
        }
    }

    fun updateMode(mode: RakatCountMode) {
        if (mode == RakatCountMode.PROXIMITY && !_uiState.value.sensorInfo.available) {
            _uiState.value = _uiState.value.copy(
                statusMessageFa = "سنسور مجاورت روی این دستگاه یافت نشد؛ از حالت لمسی استفاده کنید."
            )
            return
        }
        cancelProximityTimers()
        resetProximityCycle()
        val updated = _uiState.value.settings.copy(mode = mode)
        store.saveSettings(updated)
        _uiState.value = _uiState.value.copy(
            settings = updated,
            sensorState = if (mode == RakatCountMode.PROXIMITY) activeSensorState() else idleSensorState(),
            statusMessageFa = null
        )
    }

    fun updateVibration(enabled: Boolean) {
        val updated = _uiState.value.settings.copy(vibrationEnabled = enabled)
        store.saveSettings(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    fun updateSensitivity(sensitivity: RakatSensitivity) {
        val updated = _uiState.value.settings.copy(sensitivity = sensitivity)
        store.saveSettings(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    fun updateCooldownSeconds(seconds: Int) {
        val updated = _uiState.value.settings.copy(cooldownSeconds = seconds.coerceIn(2, 20))
        store.saveSettings(updated)
        _uiState.value = _uiState.value.copy(settings = updated)
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessageFa = null)
    }

    private fun activeSensorState(): ProximityReadingState = when {
        !sensorInfo.available -> ProximityReadingState.UNAVAILABLE
        _uiState.value.settings.mode != RakatCountMode.PROXIMITY -> ProximityReadingState.INACTIVE
        _uiState.value.session.status == RakatSessionStatus.COUNTING -> ProximityReadingState.FAR
        else -> ProximityReadingState.INACTIVE
    }

    private fun idleSensorState(): ProximityReadingState = when {
        !sensorInfo.available -> ProximityReadingState.UNAVAILABLE
        else -> ProximityReadingState.INACTIVE
    }

    private fun resetProximityCycle() {
        nearCandidateSinceMillis = null
        nearCycleCounted = false
        armedAfterFar = true
    }

    private fun cancelProximityTimers() {
        pendingNearJob?.cancel()
        pendingNearJob = null
        cooldownJob?.cancel()
        cooldownJob = null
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
                        VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isCompletion) 180L else 45L)
            }
        }
    }

    override fun onCleared() {
        cancelProximityTimers()
        super.onCleared()
    }

    companion object {
        private const val MANUAL_DEBOUNCE_MILLIS = 600L
    }
}
