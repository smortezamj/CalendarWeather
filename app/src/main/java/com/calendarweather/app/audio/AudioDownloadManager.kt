package com.calendarweather.app.audio

import android.content.Context
import com.calendarweather.app.weather.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Pure JVM helper computing safe filenames and download state transitions for unit testing.
 */
object AudioDownloadPolicy {

    fun safeFileNameFor(trackId: String): String {
        val cleaned = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
        return "${cleaned.ifBlank { "track" }}.audio"
    }

    fun initialStateFor(
        track: AudioTrack,
        localFileExists: Boolean,
        localFilePath: String?,
        localFileSize: Long
    ): TrackDownloadState = when {
        localFileExists && localFilePath != null && localFileSize > 0L -> TrackDownloadState(
            trackId = track.id,
            status = DownloadStatus.DOWNLOADED,
            progressPercent = 100,
            bytesDownloaded = localFileSize,
            totalBytes = localFileSize,
            localFilePath = localFilePath
        )
        !track.hasValidRemoteAudio -> TrackDownloadState(
            trackId = track.id,
            status = DownloadStatus.UNAVAILABLE_SOURCE,
            errorMessageFa = "فایل صوتی معتبری برای این مورد در کاتالوگ تنظیم نشده است."
        )
        else -> TrackDownloadState(
            trackId = track.id,
            status = DownloadStatus.NOT_DOWNLOADED
        )
    }

    fun canStartDownload(track: AudioTrack, isDemoMode: Boolean): Boolean =
        !isDemoMode && track.hasValidRemoteAudio
}

/**
 * Handles replaceable remote JSON catalog fetching and streaming downloads into
 * app-private storage (`filesDir/islamic_audio/`).
 *
 * Guarantees:
 * - Zero automatic downloads without explicit user action.
 * - Atomic `.part` temp files cleaned up on interruption/error.
 * - Blocked completely when [isDemoMode] is true.
 */
class AudioDownloadManager(context: Context) {

    private val appContext = context.applicationContext
    private val audioDir = File(appContext.filesDir, AUDIO_DIR_NAME).apply { mkdirs() }
    private val store = AudioStore(appContext)

    private val _states = MutableStateFlow<Map<String, TrackDownloadState>>(emptyMap())
    val states: StateFlow<Map<String, TrackDownloadState>> = _states.asStateFlow()

    init {
        cleanupOrphanPartFiles()
    }

    private fun cleanupOrphanPartFiles() {
        audioDir.listFiles()?.forEach { file ->
            if (file.name.endsWith(".part")) {
                runCatching { file.delete() }
            }
        }
    }

    fun localFileFor(trackId: String): File =
        File(audioDir, AudioDownloadPolicy.safeFileNameFor(trackId))

    fun hasLocalFile(trackId: String): Boolean {
        val file = localFileFor(trackId)
        return file.exists() && file.isFile && file.length() > 0L
    }

    fun totalOfflineBytes(): Long =
        audioDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") }?.sumOf { it.length() } ?: 0L

    fun syncStatesWithCatalog(tracks: List<AudioTrack>) {
        val current = _states.value
        val updated = LinkedHashMap<String, TrackDownloadState>()
        tracks.forEach { track ->
            val existing = current[track.id]
            if (existing?.status == DownloadStatus.DOWNLOADING) {
                updated[track.id] = existing
            } else {
                val file = localFileFor(track.id)
                updated[track.id] = AudioDownloadPolicy.initialStateFor(
                    track = track,
                    localFileExists = file.exists() && file.isFile && file.length() > 0L,
                    localFilePath = file.absolutePath,
                    localFileSize = if (file.exists()) file.length() else 0L
                )
            }
        }
        _states.value = updated
    }

    fun stateFor(track: AudioTrack): TrackDownloadState {
        val existing = _states.value[track.id]
        if (existing != null) return existing
        val file = localFileFor(track.id)
        return AudioDownloadPolicy.initialStateFor(
            track = track,
            localFileExists = file.exists() && file.isFile && file.length() > 0L,
            localFilePath = file.absolutePath,
            localFileSize = if (file.exists()) file.length() else 0L
        )
    }

    /**
     * Fetches and validates a replaceable remote JSON catalog manifest.
     */
    suspend fun fetchRemoteCatalog(
        catalogUrl: String,
        isDemoMode: Boolean = false
    ): Result<CatalogParseResult> = withContext(Dispatchers.IO) {
        if (isDemoMode) {
            return@withContext Result.failure(IllegalStateException("در حالت آزمایشی دریافت کاتالوگ غیرفعال است."))
        }
        if (!AudioUrlValidator.isValidCatalogUrl(catalogUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException("آدرس کاتالوگ باید با HTTPS معتبر باشد (لینک‌های اشتراک گوگل درایو مجاز نیستند).")
            )
        }
        runCatching {
            val request = Request.Builder().url(catalogUrl.trim()).get().build()
            ApiClient.httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("پاسخ ناموفق سرور (کد ${response.code()})")
                }
                val body = response.body()?.string().orEmpty()
                val parsed = AudioCatalogParser.parse(body)
                if (parsed.catalog.tracks.isEmpty()) {
                    throw IllegalArgumentException("هیچ آیتم معتبری در کاتالوگ دریافت نشد.")
                }
                store.saveCachedCatalogJson(body)
                parsed
            }
        }.recoverCatching { e ->
            throw IOException(friendlyNetworkError(e), e)
        }
    }

    /**
     * Downloads an audio file explicitly requested by the user into app-private storage.
     */
    suspend fun downloadTrack(
        track: AudioTrack,
        isDemoMode: Boolean = false
    ): Result<File> = withContext(Dispatchers.IO) {
        if (isDemoMode) {
            return@withContext Result.failure(IllegalStateException("در حالت آزمایشی دانلود واقعی غیرفعال است."))
        }
        val url = track.remoteUrl
        if (!AudioDownloadPolicy.canStartDownload(track, isDemoMode = false) || url == null) {
            updateState(
                TrackDownloadState(
                    trackId = track.id,
                    status = DownloadStatus.UNAVAILABLE_SOURCE,
                    errorMessageFa = "آدرس فایل صوتی معتبری برای دانلود تنظیم نشده است."
                )
            )
            return@withContext Result.failure(IllegalStateException("فایل صوتی معتبری متصل نیست."))
        }

        val targetFile = localFileFor(track.id)
        val partFile = File(audioDir, "${targetFile.name}.part")
        updateState(
            TrackDownloadState(
                trackId = track.id,
                status = DownloadStatus.DOWNLOADING,
                progressPercent = 0,
                totalBytes = track.fileSizeBytes
            )
        )

        runCatching {
            val request = Request.Builder().url(url).get().build()
            ApiClient.httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("خطای سرور هنگام دانلود (کد ${response.code()})")
                }
                val body = response.body() ?: throw IOException("پاسخ صوتی از سرور خالی بود")
                val contentType = response.header("Content-Type")?.lowercase().orEmpty()
                if (contentType.contains("text/html")) {
                    throw IOException("آدرس انتخاب‌شده صفحه وب است و فایل صوتی نیست.")
                }
                val total = body.contentLength().takeIf { it > 0L } ?: track.fileSizeBytes
                var downloaded = 0L
                var lastReportedPercent = -1

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val percent = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 99) else 0
                            if (percent != lastReportedPercent) {
                                lastReportedPercent = percent
                                updateState(
                                    TrackDownloadState(
                                        trackId = track.id,
                                        status = DownloadStatus.DOWNLOADING,
                                        progressPercent = percent,
                                        bytesDownloaded = downloaded,
                                        totalBytes = total
                                    )
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (downloaded <= 0L) {
                    throw IOException("فایل دریافت‌شده خالی است.")
                }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                updateState(
                    TrackDownloadState(
                        trackId = track.id,
                        status = DownloadStatus.DOWNLOADED,
                        progressPercent = 100,
                        bytesDownloaded = downloaded,
                        totalBytes = downloaded,
                        localFilePath = targetFile.absolutePath
                    )
                )
                targetFile
            }
        }.onFailure { e ->
            if (partFile.exists()) runCatching { partFile.delete() }
            updateState(
                TrackDownloadState(
                    trackId = track.id,
                    status = DownloadStatus.ERROR,
                    errorMessageFa = friendlyNetworkError(e)
                )
            )
        }
    }

    fun deleteLocalTrack(track: AudioTrack): Boolean {
        val file = localFileFor(track.id)
        val part = File(audioDir, "${file.name}.part")
        if (part.exists()) runCatching { part.delete() }
        val deleted = if (file.exists()) file.delete() else true
        updateState(
            AudioDownloadPolicy.initialStateFor(
                track = track,
                localFileExists = false,
                localFilePath = null,
                localFileSize = 0L
            )
        )
        return deleted
    }

    private fun updateState(state: TrackDownloadState) {
        _states.value = _states.value.toMutableMap().apply {
            put(state.trackId, state)
        }
    }

    private fun friendlyNetworkError(e: Throwable): String = when (e) {
        is UnknownHostException -> "اتصال به اینترنت برقرار نیست."
        is SocketTimeoutException -> "پاسخی از سرور دریافت نشد؛ لطفاً دوباره تلاش کنید."
        is IllegalArgumentException, is IllegalStateException -> e.message ?: "درخواست نامعتبر است."
        is IOException -> e.message ?: "خطا در دریافت فایل از اینترنت."
        else -> "خطای غیرمنتظره در عملیات دانلود."
    }

    companion object {
        const val AUDIO_DIR_NAME = "islamic_audio"
    }
}
