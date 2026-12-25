package com.calendarweather.app.agriculture

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.calendarweather.app.calendar.PersianDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM state container supporting unit testing of irrigation CRUD, completion,
 * history recording, and Demo Mode isolation without Android Context.
 */
class IrrigationStateController(
    initialSchedules: List<IrrigationSchedule> = emptyList(),
    initialHistory: List<IrrigationHistoryEntry> = emptyList(),
    val isDemoMode: Boolean = false,
    private val onPersistSchedules: (List<IrrigationSchedule>) -> Unit = {},
    private val onPersistHistory: (List<IrrigationHistoryEntry>) -> Unit = {},
    private val onScheduleReminder: (IrrigationSchedule) -> Unit = {},
    private val onCancelReminder: (String) -> Unit = {}
) {
    private val _schedules = MutableStateFlow(initialSchedules)
    val schedules: StateFlow<List<IrrigationSchedule>> = _schedules.asStateFlow()

    private val _history = MutableStateFlow(initialHistory.sortedByDescending { it.recordedAtMillis })
    val history: StateFlow<List<IrrigationHistoryEntry>> = _history.asStateFlow()

    fun addOrUpdate(schedule: IrrigationSchedule): Boolean {
        val cleaned = schedule.copy(
            fieldName = schedule.fieldName.trim().take(80),
            notes = schedule.notes.trim().take(240),
            intervalDays = schedule.intervalDays.coerceIn(1, 365),
            durationMinutes = schedule.durationMinutes.coerceIn(1, 1440),
            reminderHour = schedule.reminderHour.coerceIn(0, 23),
            reminderMinute = schedule.reminderMinute.coerceIn(0, 59)
        )
        if (!cleaned.isValid()) return false

        val current = _schedules.value
        val existingIndex = current.indexOfFirst { it.id == cleaned.id }
        val updated = if (existingIndex >= 0) {
            current.toMutableList().apply { set(existingIndex, cleaned) }
        } else {
            current + cleaned
        }
        _schedules.value = updated

        if (!isDemoMode) {
            onPersistSchedules(updated)
            if (cleaned.reminderEnabled) {
                onScheduleReminder(cleaned)
            } else {
                onCancelReminder(cleaned.id)
            }
        }
        return true
    }

    fun delete(scheduleId: String): Boolean {
        val current = _schedules.value
        val updated = current.filterNot { it.id == scheduleId }
        if (updated.size == current.size) return false
        _schedules.value = updated

        if (!isDemoMode) {
            onPersistSchedules(updated)
            onCancelReminder(scheduleId)
        }
        return true
    }

    fun markCompleted(
        scheduleId: String,
        completedJdn: Int,
        durationMinutes: Int? = null,
        notes: String = "",
        recordedAtMillis: Long = System.currentTimeMillis()
    ): IrrigationCompletionResult? {
        val schedule = _schedules.value.firstOrNull { it.id == scheduleId } ?: return null
        val result = IrrigationCalculator.completeIrrigation(
            schedule = schedule,
            completedJdn = completedJdn,
            durationMinutes = durationMinutes ?: schedule.durationMinutes,
            notes = notes,
            recordedAtMillis = recordedAtMillis
        )
        val updatedSchedules = _schedules.value.map {
            if (it.id == scheduleId) result.updatedSchedule else it
        }
        val updatedHistory = (listOf(result.historyEntry) + _history.value)
            .sortedByDescending { it.recordedAtMillis }

        _schedules.value = updatedSchedules
        _history.value = updatedHistory

        if (!isDemoMode) {
            onPersistSchedules(updatedSchedules)
            onPersistHistory(updatedHistory)
            if (result.updatedSchedule.reminderEnabled) {
                onScheduleReminder(result.updatedSchedule)
            }
        }
        return result
    }

    fun deleteHistoryEntry(entryId: String): Boolean {
        val current = _history.value
        val updated = current.filterNot { it.id == entryId }
        if (updated.size == current.size) return false
        _history.value = updated
        if (!isDemoMode) {
            onPersistHistory(updated)
        }
        return true
    }

    fun reload(schedules: List<IrrigationSchedule>, history: List<IrrigationHistoryEntry>) {
        _schedules.value = schedules
        _history.value = history.sortedByDescending { it.recordedAtMillis }
    }
}

/**
 * Android ViewModel backing the free Agriculture Irrigation Management screen.
 */
class IrrigationViewModel(app: Application) : AndroidViewModel(app) {

    private val store = IrrigationStore(app)

    val controller = IrrigationStateController(
        initialSchedules = store.loadSchedules(),
        initialHistory = store.loadHistory(),
        isDemoMode = false,
        onPersistSchedules = store::saveSchedules,
        onPersistHistory = store::saveHistory,
        onScheduleReminder = { schedule ->
            IrrigationReminderWorker.scheduleFor(getApplication(), schedule, isDemoMode = false)
        },
        onCancelReminder = { scheduleId ->
            IrrigationReminderWorker.cancelFor(getApplication(), scheduleId, isDemoMode = false)
        }
    )

    fun refreshFromStore() {
        controller.reload(store.loadSchedules(), store.loadHistory())
    }

    fun createDemoController(): IrrigationStateController {
        val todayJdn = PersianDate.todayJdn()
        return IrrigationStateController(
            initialSchedules = IrrigationCodec.sampleSchedules(todayJdn),
            initialHistory = IrrigationCodec.sampleHistory(todayJdn),
            isDemoMode = true
        )
    }
}
