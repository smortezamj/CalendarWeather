package com.calendarweather.app.audio

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate

/**
 * Free Islamic Audio Center («اذان، قرآن و ادعیه»).
 * Includes Adhan management summary, Quran-before-Adhan overview, year-round Ramadan Duas
 * (searchable, favorites, Arabic text, honest unavailable-audio badge), and replaceable
 * remote JSON catalog / offline download management.
 */
@Composable
fun IslamicAudioHubScreen(
    mainViewModel: MainViewModel,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    audioViewModel: IslamicAudioViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val settings by audioViewModel.settings.collectAsState()
    val catalog by audioViewModel.catalog.collectAsState()
    val hasRemoteCatalog by audioViewModel.hasRemoteCatalog.collectAsState()
    val catalogLoading by audioViewModel.catalogLoading.collectAsState()
    val downloadStates by audioViewModel.downloadStates.collectAsState()
    val playbackState by audioViewModel.playbackState.collectAsState()
    val statusMessage by audioViewModel.statusMessage.collectAsState()
    val prayerState by mainViewModel.prayer.collectAsState()
    val city by mainViewModel.city.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var duaSearchQuery by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var expandedDuaId by remember { mutableStateOf<String?>(null) }
    var catalogUrlInput by remember(settings.catalogUrl) { mutableStateOf(settings.catalogUrl) }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        audioViewModel.clearStatusMessage()
    }

    val adhanTracks = remember(catalog) { catalog.tracks.filter { it.category == AudioCategory.ADHAN } }
    val quranTracks = remember(catalog) { catalog.tracks.filter { it.category == AudioCategory.QURAN } }
    val duaTracks = remember(catalog, duaSearchQuery, onlyFavorites, settings.favoriteTrackIds) {
        catalog.tracks
            .filter { it.category == AudioCategory.RAMADAN_DUA || it.category == AudioCategory.MUNAJAT }
            .filter { track ->
                val matchesFav = !onlyFavorites || track.id in settings.favoriteTrackIds
                val q = duaSearchQuery.trim()
                val matchesQuery = q.isBlank() ||
                    track.titleFa.contains(q, ignoreCase = true) ||
                    track.descriptionFa.contains(q, ignoreCase = true) ||
                    (track.arabicText?.contains(q, ignoreCase = true) == true)
                matchesFav && matchesQuery
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("audio_hub_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "اذان، قرآن و ادعیه",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "رایگان",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "شهر فعال: ${city.name} • اوقات شرعی محاسبه‌شده",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("audio_hub_settings_button")
            ) {
                Icon(Icons.Filled.Settings, contentDescription = "تنظیمات اذان و پخش صوتی")
            }
        }

        // Scrollable tabs
        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("اذان") },
                icon = { Icon(Icons.Filled.Mosque, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("audio_tab_adhan")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("قرآن پیش از اذان") },
                icon = { Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("audio_tab_quran")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("ادعیه ماه رمضان") },
                icon = { Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("audio_tab_duas")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("کتابخانه و دانلود") },
                icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("audio_tab_library")
            )
        }

        // Content area
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (settings.masterAdhanEnabled) "پخش خودکار اذان فعال است" else "پخش خودکار اذان غیرفعال است",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val timings = prayerState.data
                                if (timings != null) {
                                    Text(
                                        text = "صبح ${PersianDate.faTime(PrayerAudioSlot.FAJR.cleanTimeFrom(timings) ?: "--")} • ظهر ${PersianDate.faTime(PrayerAudioSlot.DHUHR.cleanTimeFrom(timings) ?: "--")} • مغرب ${PersianDate.faTime(PrayerAudioSlot.MAGHRIB.cleanTimeFrom(timings) ?: "--")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    Text(
                                        text = "پس از دریافت اوقات شرعی شهر انتخابی، زمان‌بندی به‌صورت خودکار محاسبه می‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تنظیمات اذان")
                                    }
                                    OutlinedButton(onClick = { audioViewModel.testAdhanPlayback() }) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("آزمایش")
                                    }
                                }
                            }
                        }
                    }

                    if (!hasRemoteCatalog) {
                        item { SampleCatalogNoticeCard() }
                    }

                    items(adhanTracks, key = { it.id }) { track ->
                        AudioTrackCard(
                            track = track,
                            downloadState = downloadStates[track.id] ?: audioViewModel.downloadManager.stateFor(track),
                            isSelectedDefault = settings.defaultAdhanTrackId == track.id,
                            isPlaying = playbackState.trackId == track.id && playbackState.status == PlaybackStatus.PLAYING,
                            onSelectDefault = {
                                audioViewModel.updateSettings { it.copy(defaultAdhanTrackId = track.id) }
                            },
                            onPlay = { audioViewModel.playTrack(track, isAdhan = true) },
                            onPauseOrStop = { audioViewModel.stopPlayback() },
                            onDownload = { audioViewModel.downloadTrack(track) },
                            onDeleteLocal = { audioViewModel.deleteDownloadedTrack(track) }
                        )
                    }
                }

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "تلاوت قرآن پیش از اذان",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "می‌توانید برای هر نماز به‌طور مستقل پخش قرآن را ۵، ۱۰، ۱۵، ۲۰ یا ۳۰ دقیقه پیش از اذان تنظیم کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                PrayerAudioSlot.entries.forEach { slot ->
                                    val cfg = settings.settingFor(slot)
                                    val statusText = if (cfg.quranBeforeEnabled) {
                                        "فعال • ${PersianDate.faNum(cfg.quranLeadMinutes)} دقیقه قبل (مدت: ${PersianDate.faNum(cfg.quranMaxDurationMinutes)} دقیقه)"
                                    } else {
                                        "غیرفعال"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("نماز ${slot.labelFa}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Text(statusText, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                TextButton(onClick = onOpenSettings) {
                                    Text("ویرایش تنظیمات هر نماز")
                                }
                            }
                        }
                    }

                    if (!hasRemoteCatalog) {
                        item { SampleCatalogNoticeCard() }
                    }

                    items(quranTracks, key = { it.id }) { track ->
                        AudioTrackCard(
                            track = track,
                            downloadState = downloadStates[track.id] ?: audioViewModel.downloadManager.stateFor(track),
                            isSelectedDefault = false,
                            isPlaying = playbackState.trackId == track.id && playbackState.status == PlaybackStatus.PLAYING,
                            onSelectDefault = null,
                            onPlay = { audioViewModel.playTrack(track, isAdhan = false) },
                            onPauseOrStop = { audioViewModel.stopPlayback() },
                            onDownload = { audioViewModel.downloadTrack(track) },
                            onDeleteLocal = { audioViewModel.deleteDownloadedTrack(track) }
                        )
                    }
                }

                2 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = duaSearchQuery,
                                onValueChange = { duaSearchQuery = it },
                                label = { Text("جستجو در ادعیه و مناجات‌ها") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dua_search_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !onlyFavorites,
                                    onClick = { onlyFavorites = false },
                                    label = { Text("همه (${PersianDate.faNum(catalog.tracks.count { it.category == AudioCategory.RAMADAN_DUA || it.category == AudioCategory.MUNAJAT })})") }
                                )
                                FilterChip(
                                    selected = onlyFavorites,
                                    onClick = { onlyFavorites = true },
                                    label = { Text("علاقه‌مندی‌ها (${PersianDate.faNum(settings.favoriteTrackIds.size)})") }
                                )
                            }
                        }
                    }

                    if (!hasRemoteCatalog) {
                        item { SampleCatalogNoticeCard() }
                    }

                    if (duaTracks.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = "موردی مطابق جستجو یا فیلتر علاقه‌مندی‌ها پیدا نشد.",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    } else {
                        items(duaTracks, key = { it.id }) { dua ->
                            val isFav = dua.id in settings.favoriteTrackIds
                            val ds = downloadStates[dua.id] ?: audioViewModel.downloadManager.stateFor(dua)
                            val isExpanded = expandedDuaId == dua.id
                            RamadanDuaCard(
                                track = dua,
                                downloadState = ds,
                                isFavorite = isFav,
                                isExpanded = isExpanded,
                                isPlaying = playbackState.trackId == dua.id && playbackState.status == PlaybackStatus.PLAYING,
                                onToggleExpand = { expandedDuaId = if (isExpanded) null else dua.id },
                                onToggleFavorite = { audioViewModel.toggleFavorite(dua.id) },
                                onPlay = { audioViewModel.playTrack(dua, isAdhan = false) },
                                onStop = { audioViewModel.stopPlayback() },
                                onDownload = { audioViewModel.downloadTrack(dua) },
                                onDeleteLocal = { audioViewModel.deleteDownloadedTrack(dua) }
                            )
                        }
                    }
                }

                3 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "منبع کاتالوگ صوتی (قابل جایگزینی)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "وضعیت فعلی: ${catalog.sourceLabel} • حجم آفلاین: ${AudioFormatters.formatBytesFa(audioViewModel.downloadManager.totalOfflineBytes())}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = catalogUrlInput,
                                    onValueChange = { catalogUrlInput = it },
                                    label = { Text("آدرس HTTPS فایل JSON کاتالوگ") },
                                    placeholder = { Text("https://.../audio-catalog.json") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("audio_catalog_url_input")
                                )
                                Text(
                                    text = "هیچ لینک جعلی یا لینک اشتراک گوگل درایو داخل برنامه قرار نگرفته است. دانلود خودکار بدون اجازه شما انجام نمی‌شود.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { audioViewModel.refreshRemoteCatalog(catalogUrlInput) },
                                        enabled = !catalogLoading,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("audio_fetch_catalog_button")
                                    ) {
                                        if (catalogLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("دریافت کاتالوگ")
                                    }
                                    if (hasRemoteCatalog) {
                                        OutlinedButton(onClick = { audioViewModel.resetToSampleCatalog() }) {
                                            Text("بازنشانی")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(catalog.tracks, key = { "lib_${it.id}" }) { track ->
                        AudioTrackCard(
                            track = track,
                            downloadState = downloadStates[track.id] ?: audioViewModel.downloadManager.stateFor(track),
                            isSelectedDefault = false,
                            isPlaying = playbackState.trackId == track.id && playbackState.status == PlaybackStatus.PLAYING,
                            onSelectDefault = null,
                            onPlay = { audioViewModel.playTrack(track) },
                            onPauseOrStop = { audioViewModel.stopPlayback() },
                            onDownload = { audioViewModel.downloadTrack(track) },
                            onDeleteLocal = { audioViewModel.deleteDownloadedTrack(track) }
                        )
                    }
                }
            }
        }

        // Mini playback bar (shown only while active/paused/error)
        if (playbackState.status != PlaybackStatus.IDLE) {
            MiniPlaybackBar(
                state = playbackState,
                onTogglePauseResume = { audioViewModel.togglePauseResume() },
                onStop = { audioViewModel.stopPlayback() },
                onDismissError = { IslamicAudioController.clearError() }
            )
        }
    }
}

@Composable
private fun SampleCatalogNoticeCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "این فهرست شامل متادیتای نمونه است و فایل صوتی دارای کپی‌رایت داخل برنامه قرار ندارد. برای پخش واقعی صدا، یک کاتالوگ JSON با مجوز قانونی را در تب «کتابخانه و دانلود» وارد کنید.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
private fun AudioTrackCard(
    track: AudioTrack,
    downloadState: TrackDownloadState,
    isSelectedDefault: Boolean,
    isPlaying: Boolean,
    onSelectDefault: (() -> Unit)?,
    onPlay: () -> Unit,
    onPauseOrStop: () -> Unit,
    onDownload: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (track.reciter.isNotBlank()) {
                        Text(
                            text = track.reciter,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (track.descriptionFa.isNotBlank()) {
                        Text(
                            text = track.descriptionFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                DownloadStatusBadge(downloadState.status)
            }

            if (track.durationSeconds > 0 || track.fileSizeBytes > 0L) {
                Text(
                    text = "مدت: ${AudioFormatters.formatDurationFa(track.durationSeconds)} • حجم: ${AudioFormatters.formatBytesFa(track.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (downloadState.status == DownloadStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "در حال دانلود... ${PersianDate.faNum(downloadState.progressPercent)}٪",
                    style = MaterialTheme.typography.labelSmall
                )
            }

            if (downloadState.status == DownloadStatus.ERROR && !downloadState.errorMessageFa.isNullOrBlank()) {
                Text(
                    text = downloadState.errorMessageFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (downloadState.status) {
                    DownloadStatus.DOWNLOADED -> {
                        Button(
                            onClick = if (isPlaying) onPauseOrStop else onPlay,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlaying) "توقف" else "پخش آفلاین")
                        }
                        IconButton(onClick = onDeleteLocal) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف فایل آفلاین", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    DownloadStatus.NOT_DOWNLOADED, DownloadStatus.ERROR -> {
                        OutlinedButton(onClick = onDownload, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (downloadState.status == DownloadStatus.ERROR) "تلاش مجدد" else "دانلود آفلاین")
                        }
                    }
                    DownloadStatus.UNAVAILABLE_SOURCE -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "صدا در دسترس نیست (نیازمند کاتالوگ واقعی)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                    DownloadStatus.DOWNLOADING -> Unit
                }

                if (onSelectDefault != null) {
                    FilterChip(
                        selected = isSelectedDefault,
                        onClick = onSelectDefault,
                        label = { Text(if (isSelectedDefault) "پیش‌فرض" else "انتخاب") }
                    )
                }
            }
        }
    }
}

@Composable
private fun RamadanDuaCard(
    track: AudioTrack,
    downloadState: TrackDownloadState,
    isFavorite: Boolean,
    isExpanded: Boolean,
    isPlaying: Boolean,
    onToggleExpand: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onDownload: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.titleFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = track.descriptionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "حذف از علاقه‌مندی‌ها" else "افزودن به علاقه‌مندی‌ها",
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DownloadStatusBadge(downloadState.status)
                Text(
                    text = if (isExpanded) "بستن متن" else "مشاهده متن عربی",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (isExpanded && !track.arabicText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = track.arabicText,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (downloadState.status) {
                    DownloadStatus.DOWNLOADED -> {
                        Button(
                            onClick = if (isPlaying) onStop else onPlay,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlaying) "توقف پخش" else "پخش آفلاین")
                        }
                        IconButton(onClick = onDeleteLocal) {
                            Icon(Icons.Filled.Delete, contentDescription = "حذف فایل آفلاین", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    DownloadStatus.NOT_DOWNLOADED, DownloadStatus.ERROR -> {
                        OutlinedButton(onClick = onDownload, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دانلود صوت دعا")
                        }
                    }
                    DownloadStatus.UNAVAILABLE_SOURCE -> {
                        Text(
                            text = "فایل صوتی این دعا متصل نشده است؛ متن بالا قابل مطالعه است.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DownloadStatus.DOWNLOADING -> {
                        LinearProgressIndicator(
                            progress = { (downloadState.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadStatusBadge(status: DownloadStatus) {
    val bg = when (status) {
        DownloadStatus.DOWNLOADED -> MaterialTheme.colorScheme.primaryContainer
        DownloadStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
        DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.secondaryContainer
        DownloadStatus.NOT_DOWNLOADED, DownloadStatus.UNAVAILABLE_SOURCE -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when (status) {
        DownloadStatus.DOWNLOADED -> MaterialTheme.colorScheme.onPrimaryContainer
        DownloadStatus.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.onSecondaryContainer
        DownloadStatus.NOT_DOWNLOADED, DownloadStatus.UNAVAILABLE_SOURCE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (status == DownloadStatus.DOWNLOADED) {
                Icon(Icons.Filled.OfflinePin, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            }
            Text(status.labelFa, style = MaterialTheme.typography.labelSmall, color = fg)
        }
    }
}

@Composable
private fun MiniPlaybackBar(
    state: AudioPlaybackState,
    onTogglePauseResume: () -> Unit,
    onStop: () -> Unit,
    onDismissError: () -> Unit
) {
    val isError = state.status == PlaybackStatus.ERROR
    Surface(
        tonalElevation = 6.dp,
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isError) Icons.Filled.Info else Icons.Filled.Mosque,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.titleFa ?: "پخش صوتی",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when (state.status) {
                        PlaybackStatus.PREPARING -> "در حال آماده‌سازی..."
                        PlaybackStatus.PLAYING -> "${AudioFormatters.formatDurationFa(state.positionMs / 1000)} / ${AudioFormatters.formatDurationFa(state.durationMs / 1000)}"
                        PlaybackStatus.PAUSED -> "مکث موقت"
                        PlaybackStatus.COMPLETED -> "پخش به پایان رسید"
                        PlaybackStatus.ERROR -> state.errorMessageFa ?: "خطا در پخش صدا"
                        PlaybackStatus.IDLE -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.status == PlaybackStatus.PLAYING || state.status == PlaybackStatus.PAUSED) {
                IconButton(onClick = onTogglePauseResume) {
                    Icon(
                        imageVector = if (state.status == PlaybackStatus.PLAYING) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.status == PlaybackStatus.PLAYING) "مکث" else "ادامه پخش"
                    )
                }
            }
            IconButton(onClick = if (isError) onDismissError else onStop) {
                Icon(Icons.Filled.Stop, contentDescription = "بستن / قطع پخش")
            }
        }
    }
}
