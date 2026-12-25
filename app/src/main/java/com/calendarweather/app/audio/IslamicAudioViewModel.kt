package com.calendarweather.app.audio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendarweather.app.weather.Timings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Shared ViewModel for «اذان، قرآن و ادعیه» and «تنظیمات اذان و پخش صوتی».
 * Keeps audio catalog, downloads, playback state, and prayer-time alarm scheduling cleanly separated from UI.
 */
class IslamicAudioViewModel(app: Application) : AndroidViewModel(app) {

    private val store = AudioStore(app)
    val downloadManager = AudioDownloadManager(app)

    private val _settings = MutableStateFlow(store.loadSettings())
    val settings: StateFlow<IslamicAudioSettings> = _settings.asStateFlow()

    private val _catalog = MutableStateFlow(store.loadCachedCatalog())
    val catalog: StateFlow<AudioCatalog> = _catalog.asStateFlow()

    private val _hasRemoteCatalog = MutableStateFlow(store.hasRemoteCachedCatalog())
    val hasRemoteCatalog: StateFlow<Boolean> = _hasRemoteCatalog.asStateFlow()

    private val _catalogLoading = MutableStateFlow(false)
    val catalogLoading: StateFlow<Boolean> = _catalogLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _scheduleReport = MutableStateFlow(
        AlarmScheduleReport(
            scheduledCount = 0,
            usedExactAlarms = AudioAlarmScheduler.canScheduleExactAlarms(app),
            exactAlarmPermissionGranted = AudioAlarmScheduler.canScheduleExactAlarms(app)
        )
    )
    val scheduleReport: StateFlow<AlarmScheduleReport> = _scheduleReport.asStateFlow()

    val downloadStates: StateFlow<Map<String, TrackDownloadState>> = downloadManager.states
    val playbackState: StateFlow<AudioPlaybackState> = IslamicAudioController.state

    init {
        downloadManager.syncStatesWithCatalog(_catalog.value.tracks)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun updateSettings(transform: (IslamicAudioSettings) -> IslamicAudioSettings) {
        val next = transform(_settings.value).normalized()
        _settings.value = next
        store.saveSettings(next)
        _scheduleReport.value = AudioAlarmScheduler.reconcile(getApplication(), isDemoMode = false)
    }

    fun updatePrayerSetting(updated: PerPrayerAudioSetting) {
        updateSettings { it.updatePrayer(updated) }
    }

    fun toggleFavorite(trackId: String) {
        val current = _settings.value.favoriteTrackIds
        val nextSet = if (trackId in current) current - trackId else current + trackId
        val next = _settings.value.copy(favoriteTrackIds = nextSet)
        _settings.value = next
        store.saveSettings(next)
    }

    fun reconcileAlarms(timingsOverride: Timings? = null, cityName: String? = null) {
        if (timingsOverride != null && !cityName.isNullOrBlank()) {
            store.saveLastPrayerTimings(timingsOverride, cityName)
        }
        val report = AudioAlarmScheduler.reconcile(
            context = getApplication(),
            timingsOverride = timingsOverride,
            isDemoMode = false
        )
        _scheduleReport.value = report
        _statusMessage.value = if (!_settings.value.masterAdhanEnabled) {
            "پخش خودکار اذان غیرفعال است."
        } else if (timingsOverride == null && store.loadLastPrayerTimings() == null) {
            "هنوز اوقات شرعی شهر انتخابی دریافت نشده است."
        } else {
            val modeText = if (report.usedExactAlarms) "دقیق" else "تقریبی (محدودیت سیستم)"
            "زمان‌بندی به‌روزرسانی شد (${com.calendarweather.app.calendar.PersianDate.faNum(report.scheduledCount)} رویداد، حالت $modeText)."
        }
    }

    fun refreshRemoteCatalog(url: String) {
        val trimmed = url.trim()
        updateSettings { it.copy(catalogUrl = trimmed) }
        if (trimmed.isBlank()) {
            _statusMessage.value = "لطفاً آدرس HTTPS فایل JSON کاتالوگ را وارد کنید."
            return
        }
        viewModelScope.launch {
            _catalogLoading.value = true
            val result = downloadManager.fetchRemoteCatalog(trimmed, isDemoMode = false)
            _catalogLoading.value = false
            result.onSuccess { parsed ->
                _catalog.value = parsed.catalog
                _hasRemoteCatalog.value = true
                downloadManager.syncStatesWithCatalog(parsed.catalog.tracks)
                _statusMessage.value = buildString {
                    append("کاتالوگ با ")
                    append(com.calendarweather.app.calendar.PersianDate.faNum(parsed.catalog.tracks.size))
                    append(" مورد بارگذاری شد.")
                    if (parsed.rejectedUrlCount > 0) {
                        append(" (")
                        append(com.calendarweather.app.calendar.PersianDate.faNum(parsed.rejectedUrlCount))
                        append(" لینک نامعتبر رد شد)")
                    }
                }
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "دریافت کاتالوگ ناموفق بود."
            }
        }
    }

    fun resetToSampleCatalog() {
        store.clearCachedCatalog()
        val sample = AudioSampleCatalog.create()
        _catalog.value = sample
        _hasRemoteCatalog.value = false
        downloadManager.syncStatesWithCatalog(sample.tracks)
        _statusMessage.value = "کاتالوگ به ساختار نمونه محلی بازگردانده شد."
    }

    fun downloadTrack(track: AudioTrack) {
        if (!track.hasValidRemoteAudio) {
            _statusMessage.value = "فایل صوتی معتبری برای «${track.titleFa}» در کاتالوگ متصل نیست."
            return
        }
        viewModelScope.launch {
            val result = downloadManager.downloadTrack(track, isDemoMode = false)
            result.onSuccess {
                _statusMessage.value = "«${track.titleFa}» برای پخش آفلاین ذخیره شد."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "خطا در دانلود فایل صوتی."
            }
        }
    }

    fun deleteDownloadedTrack(track: AudioTrack) {
        if (playbackState.value.trackId == track.id) {
            IslamicAudioController.stop(getApplication())
        }
        downloadManager.deleteLocalTrack(track)
        _statusMessage.value = "فایل آفلاین «${track.titleFa}» حذف شد."
    }

    fun playTrack(track: AudioTrack, isAdhan: Boolean = track.category == AudioCategory.ADHAN) {
        val localFile = downloadManager.localFileFor(track.id)
        if (!downloadManager.hasLocalFile(track.id)) {
            _statusMessage.value = if (track.hasValidRemoteAudio) {
                "ابتدا فایل «${track.titleFa}» را دانلود کنید تا پخش آفلاین انجام شود."
            } else {
                "برای «${track.titleFa}» هنوز فایل صوتی واقعی متصل نشده است."
            }
            return
        }
        val volume = if (isAdhan) _settings.value.adhanVolume else _settings.value.quranVolume
        IslamicAudioController.playLocalFile(
            context = getApplication(),
            track = track,
            localFile = localFile,
            volume = volume,
            subtitleFa = track.category.labelFa,
            isDemoMode = false
        )
    }

    fun togglePauseResume() {
        IslamicAudioController.togglePauseResume(getApplication())
    }

    fun stopPlayback() {
        IslamicAudioController.stop(getApplication())
    }

    fun testAdhanPlayback() {
        val trackId = _settings.value.defaultAdhanTrackId
        val track = trackId?.let { id -> _catalog.value.tracks.firstOrNull { it.id == id } }
        if (track == null) {
            _statusMessage.value = "یک فایل اذان پیش‌فرض انتخاب کنید."
            return
        }
        playTrack(track, isAdhan = true)
    }
}
