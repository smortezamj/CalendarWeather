package com.calendarweather.app.audio

import com.calendarweather.app.weather.PrayerApiClient
import com.calendarweather.app.weather.Timings
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.net.URI

/**
 * Audio content categories in the free Islamic Audio Center.
 */
enum class AudioCategory(val labelFa: String) {
    ADHAN("اذان"),
    QURAN("قرآن"),
    RAMADAN_DUA("ادعیه ماه رمضان"),
    MUNAJAT("مناجات‌های منتخب")
}

/**
 * Supported daily prayers for independent Adhan and Quran-before-Adhan scheduling.
 */
enum class PrayerAudioSlot(val labelFa: String) {
    FAJR("صبح"),
    DHUHR("ظهر"),
    ASR("عصر"),
    MAGHRIB("مغرب"),
    ISHA("عشاء");

    fun rawTimeFrom(timings: Timings?): String? = when (this) {
        FAJR -> timings?.Fajr
        DHUHR -> timings?.Dhuhr
        ASR -> timings?.Asr
        MAGHRIB -> timings?.Maghrib
        ISHA -> timings?.Isha
    }

    fun cleanTimeFrom(timings: Timings?): String? {
        val cleaned = PrayerApiClient.cleanTime(rawTimeFrom(timings))
        return cleaned.takeIf { it != "--" && it.contains(":") }
    }
}

/**
 * Allowed lead intervals for Quran playback before Adhan.
 */
enum class QuranLeadInterval(val minutes: Int, val labelFa: String) {
    MIN_5(5, "۵ دقیقه"),
    MIN_10(10, "۱۰ دقیقه"),
    MIN_15(15, "۱۵ دقیقه"),
    MIN_20(20, "۲۰ دقیقه"),
    MIN_30(30, "۳۰ دقیقه");

    companion object {
        val allowedMinutes: List<Int> = entries.map { it.minutes }

        fun fromMinutes(minutes: Int): QuranLeadInterval =
            entries.firstOrNull { it.minutes == minutes } ?: MIN_10
    }
}

/**
 * Metadata entry for a replaceable audio catalog item.
 * Sample metadata tracks MUST keep [isSampleMetadata] = true and [remoteUrl] = null
 * until a legally distributable HTTPS audio file URL is configured.
 */
data class AudioTrack(
    val id: String,
    val titleFa: String,
    val category: AudioCategory,
    val reciter: String = "",
    val durationSeconds: Int = 0,
    val remoteUrl: String? = null,
    val fileSizeBytes: Long = 0L,
    val licenseInfo: String = "",
    val coverImageUrl: String? = null,
    val arabicText: String? = null,
    val descriptionFa: String = "",
    val isSampleMetadata: Boolean = false
) {
    val hasValidRemoteAudio: Boolean
        get() = !isSampleMetadata && AudioUrlValidator.isValidAudioUrl(remoteUrl)
}

/**
 * Root JSON manifest schema for replaceable remote audio catalogs.
 */
data class AudioCatalog(
    val version: Int = 1,
    val updatedAt: String = "",
    val sourceLabel: String = "",
    val tracks: List<AudioTrack> = emptyList()
)

data class CatalogParseResult(
    val catalog: AudioCatalog,
    val skippedInvalidCount: Int,
    val rejectedUrlCount: Int
)

/**
 * Validates replaceable HTTPS URLs and explicitly rejects Google Drive share pages
 * or non-HTTPS links to avoid broken/hardcoded production dependencies.
 */
object AudioUrlValidator {

    private val disallowedHosts = setOf(
        "drive.google.com",
        "docs.google.com",
        "example.com",
        "example.org",
        "example.net"
    )

    fun isValidHttpsUrl(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val trimmed = raw.trim()
        if (trimmed.length > 2048 || trimmed.any { it.isWhitespace() }) return false
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return@runCatching false
            val host = uri.host?.lowercase() ?: return@runCatching false
            if (scheme != "https") return@runCatching false
            if (host.isBlank() || !host.contains(".")) return@runCatching false
            if (disallowedHosts.any { host == it || host.endsWith(".$it") }) return@runCatching false
            true
        }.getOrDefault(false)
    }

    fun isValidAudioUrl(raw: String?): Boolean {
        if (!isValidHttpsUrl(raw)) return false
        val trimmed = raw!!.trim()
        val lowerPath = runCatching { URI(trimmed).path?.lowercase().orEmpty() }.getOrDefault("")
        // Reject obvious HTML/JSON pages when used directly as audio URLs
        if (lowerPath.endsWith(".html") || lowerPath.endsWith(".htm") || lowerPath.endsWith(".json")) {
            return false
        }
        return true
    }

    fun isValidCatalogUrl(raw: String?): Boolean = isValidHttpsUrl(raw)
}

/**
 * Pure JVM parser for replaceable remote JSON audio manifests.
 */
object AudioCatalogParser {

    const val MAX_CATALOG_CHARS = 2_000_000

    fun parse(json: String): CatalogParseResult {
        require(json.length <= MAX_CATALOG_CHARS) { "حجم فایل کاتالوگ بیش از حد مجاز است." }
        val trimmed = json.trim()
        require(trimmed.isNotEmpty()) { "پاسخ کاتالوگ خالی است." }

        val root = JsonParser.parseString(trimmed)
        require(root.isJsonObject) { "ساختار JSON کاتالوگ نامعتبر است." }
        val obj = root.asJsonObject

        val version = obj.get("version")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.let { runCatching { it.asInt }.getOrNull() } ?: 1
        val updatedAt = obj.optString("updatedAt").orEmpty()
        val sourceLabel = obj.optString("sourceLabel").orEmpty()

        val tracksElement = obj.get("tracks")
            ?: throw IllegalArgumentException("فهرست tracks در کاتالوگ پیدا نشد.")
        require(tracksElement.isJsonArray) { "فیلد tracks باید آرایه باشد." }

        var skipped = 0
        var rejectedUrls = 0
        val parsedTracks = mutableListOf<AudioTrack>()
        val seenIds = mutableSetOf<String>()

        for (el in tracksElement.asJsonArray) {
            if (!el.isJsonObject) {
                skipped++
                continue
            }
            val t = el.asJsonObject
            val id = t.optString("id")?.trim()?.take(80).orEmpty()
            val titleFa = t.optString("titleFa")?.trim()?.take(120).orEmpty()
            val catRaw = t.optString("category")?.trim()?.uppercase().orEmpty()
            val category = AudioCategory.entries.firstOrNull { it.name == catRaw }

            if (id.isBlank() || titleFa.isBlank() || category == null || !seenIds.add(id)) {
                skipped++
                continue
            }

            val rawRemoteUrl = t.optString("remoteUrl")?.trim()?.takeIf { it.isNotBlank() }
            val validatedAudioUrl = if (rawRemoteUrl != null) {
                if (AudioUrlValidator.isValidAudioUrl(rawRemoteUrl)) {
                    rawRemoteUrl
                } else {
                    rejectedUrls++
                    null
                }
            } else {
                null
            }

            val rawCover = t.optString("coverImageUrl")?.trim()?.takeIf { it.isNotBlank() }
            val validCover = rawCover?.takeIf { AudioUrlValidator.isValidHttpsUrl(it) }

            val duration = t.optInt("durationSeconds")?.coerceAtLeast(0) ?: 0
            val fileSize = t.optLong("fileSizeBytes")?.coerceAtLeast(0L) ?: 0L
            val reciter = t.optString("reciter")?.trim()?.take(100).orEmpty()
            val license = t.optString("licenseInfo")?.trim()?.take(200).orEmpty()
            val arabicText = t.optString("arabicText")?.trim()?.take(8000)?.takeIf { it.isNotBlank() }
            val description = t.optString("descriptionFa")?.trim()?.take(500).orEmpty()
            val isSample = t.optBoolean("isSampleMetadata") ?: (validatedAudioUrl == null)

            parsedTracks += AudioTrack(
                id = id,
                titleFa = titleFa,
                category = category,
                reciter = reciter,
                durationSeconds = duration,
                remoteUrl = validatedAudioUrl,
                fileSizeBytes = fileSize,
                licenseInfo = license,
                coverImageUrl = validCover,
                arabicText = arabicText,
                descriptionFa = description,
                isSampleMetadata = isSample
            )
        }

        return CatalogParseResult(
            catalog = AudioCatalog(
                version = version,
                updatedAt = updatedAt,
                sourceLabel = sourceLabel,
                tracks = parsedTracks
            ),
            skippedInvalidCount = skipped,
            rejectedUrlCount = rejectedUrls
        )
    }

    private fun com.google.gson.JsonObject.optString(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString

    private fun com.google.gson.JsonObject.optInt(key: String): Int? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.let { runCatching { it.asInt }.getOrNull() }

    private fun com.google.gson.JsonObject.optLong(key: String): Long? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
            ?.let { runCatching { it.asLong }.getOrNull() }

    private fun com.google.gson.JsonObject.optBoolean(key: String): Boolean? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean
}

/**
 * Independent settings per daily prayer.
 */
data class PerPrayerAudioSetting(
    val slot: PrayerAudioSlot,
    val adhanEnabled: Boolean = true,
    val adhanTrackId: String? = null,
    val quranBeforeEnabled: Boolean = false,
    val quranLeadMinutes: Int = QuranLeadInterval.MIN_10.minutes,
    val quranTrackId: String? = null,
    val quranMaxDurationMinutes: Int = 5
) {
    fun normalized(): PerPrayerAudioSetting {
        val safeLead = if (quranLeadMinutes in QuranLeadInterval.allowedMinutes) {
            quranLeadMinutes
        } else {
            QuranLeadInterval.MIN_10.minutes
        }
        return copy(
            quranLeadMinutes = safeLead,
            quranMaxDurationMinutes = quranMaxDurationMinutes.coerceIn(1, safeLead)
        )
    }
}

/**
 * Persisted settings for the free Islamic Audio Center.
 */
data class IslamicAudioSettings(
    val masterAdhanEnabled: Boolean = false,
    val defaultAdhanTrackId: String? = AudioSampleCatalog.DEFAULT_ADHAN_ID,
    val adhanVolume: Float = 0.85f,
    val quranVolume: Float = 0.70f,
    val perPrayer: List<PerPrayerAudioSetting> = defaultPerPrayerSettings(),
    val catalogUrl: String = "",
    val favoriteTrackIds: Set<String> = emptySet(),
    val playedEventKeys: Set<String> = emptySet()
) {
    fun settingFor(slot: PrayerAudioSlot): PerPrayerAudioSetting =
        (perPrayer.firstOrNull { it.slot == slot } ?: PerPrayerAudioSetting(slot)).normalized()

    fun updatePrayer(updated: PerPrayerAudioSetting): IslamicAudioSettings {
        val normalized = updated.normalized()
        val list = PrayerAudioSlot.entries.map { slot ->
            if (slot == normalized.slot) normalized else settingFor(slot)
        }
        return copy(perPrayer = list)
    }

    fun resolvedAdhanTrackId(slot: PrayerAudioSlot): String? =
        settingFor(slot).adhanTrackId ?: defaultAdhanTrackId

    fun normalized(): IslamicAudioSettings = copy(
        adhanVolume = adhanVolume.coerceIn(0f, 1f),
        quranVolume = quranVolume.coerceIn(0f, 1f),
        perPrayer = PrayerAudioSlot.entries.map { slot -> settingFor(slot) },
        playedEventKeys = playedEventKeys.toList().takeLast(60).toSet()
    )

    companion object {
        fun defaultPerPrayerSettings(): List<PerPrayerAudioSetting> =
            PrayerAudioSlot.entries.map { PerPrayerAudioSetting(slot = it) }

        fun toJson(settings: IslamicAudioSettings): String = Gson().toJson(settings.normalized())

        fun fromJson(json: String?): IslamicAudioSettings {
            if (json.isNullOrBlank()) return IslamicAudioSettings()
            return runCatching {
                Gson().fromJson(json, IslamicAudioSettings::class.java)?.normalized()
                    ?: IslamicAudioSettings()
            }.getOrDefault(IslamicAudioSettings())
        }
    }
}

enum class DownloadStatus(val labelFa: String) {
    NOT_DOWNLOADED("دانلود نشده"),
    DOWNLOADING("در حال دانلود"),
    DOWNLOADED("ذخیره آفلاین"),
    ERROR("خطا در دانلود"),
    UNAVAILABLE_SOURCE("فایل صوتی متصل نشده")
}

data class TrackDownloadState(
    val trackId: String,
    val status: DownloadStatus,
    val progressPercent: Int = 0,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val localFilePath: String? = null,
    val errorMessageFa: String? = null
)

enum class PlaybackStatus {
    IDLE,
    PREPARING,
    PLAYING,
    PAUSED,
    COMPLETED,
    ERROR
}

data class AudioPlaybackState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val trackId: String? = null,
    val titleFa: String? = null,
    val subtitleFa: String? = null,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val isOfflineFile: Boolean = false,
    val errorMessageFa: String? = null
)

enum class ScheduledAudioKind(val labelFa: String) {
    ADHAN("اذان"),
    QURAN_BEFORE("قرآن پیش از اذان")
}

data class ScheduledAudioEvent(
    val eventKey: String,
    val slot: PrayerAudioSlot,
    val kind: ScheduledAudioKind,
    val triggerAtMillis: Long,
    val trackId: String?,
    val maxDurationMinutes: Int,
    val prayerTimeText: String,
    val requestCode: Int
)

/**
 * Pure JVM helper for formatting byte sizes and durations in Persian.
 */
object AudioFormatters {

    fun formatDurationFa(seconds: Int): String {
        if (seconds <= 0) return "--"
        val m = seconds / 60
        val s = seconds % 60
        return if (m >= 60) {
            val h = m / 60
            val remM = m % 60
            "${com.calendarweather.app.calendar.PersianDate.faNum(h)}:${remM.toString().padStart(2, '0').let { toFaDigits(it) }}:${s.toString().padStart(2, '0').let { toFaDigits(it) }}"
        } else {
            "${com.calendarweather.app.calendar.PersianDate.faNum(m)}:${s.toString().padStart(2, '0').let { toFaDigits(it) }}"
        }
    }

    fun formatBytesFa(bytes: Long): String {
        if (bytes <= 0L) return "نامشخص"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) {
            "${com.calendarweather.app.calendar.PersianDate.faDecimal(mb, 1)} مگابایت"
        } else {
            "${com.calendarweather.app.calendar.PersianDate.faDecimal(kb, 0)} کیلوبایت"
        }
    }

    private fun toFaDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (c in raw) {
            sb.append(if (c in '0'..'9') ('۰' + (c - '0')) else c)
        }
        return sb.toString()
    }
}
