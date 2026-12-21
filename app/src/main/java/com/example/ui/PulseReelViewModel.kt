package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PulseReelApp
import com.example.data.AppSettings
import com.example.data.AppTab
import com.example.data.AudioFilterTab
import com.example.data.AudioItem
import com.example.data.AudioSortOption
import com.example.data.ConvertQuality
import com.example.data.EqualizerPreset
import com.example.data.MediaOperationStatus
import com.example.data.SubtitleCue
import com.example.data.ThemeMode
import com.example.data.VideoItem
import com.example.data.db.SavedThemeEntity
import com.example.media.MediaTools
import com.example.playback.AudioPlayerController
import com.example.playback.AudioPlayerUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PulseReelViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PulseReelApp
    private val repository = app.repository
    private val settingsStore = app.settingsStore

    val audioController = AudioPlayerController(
        context = application,
        onTrackStarted = { track, pos ->
            viewModelScope.launch {
                repository.recordHistory(
                    uri = track.uri.toString(),
                    mediaType = "audio",
                    title = track.title,
                    subtitle = track.artist,
                    durationMs = track.durationMs,
                    positionMs = pos,
                    incrementPlayCount = true
                )
            }
        },
        onPositionSnapshot = { track, pos ->
            viewModelScope.launch {
                repository.recordHistory(
                    uri = track.uri.toString(),
                    mediaType = "audio",
                    title = track.title,
                    subtitle = track.artist,
                    durationMs = track.durationMs,
                    positionMs = pos,
                    incrementPlayCount = false
                )
            }
        }
    )

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val audioState: StateFlow<AudioPlayerUiState> = audioController.state

    val videoHistory = repository.videoHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val audioHistory = repository.audioHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val mostPlayedAudio = repository.mostPlayedAudio
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteVideoUris = repository.favoriteVideoUris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favoriteAudioUris = repository.favoriteAudioUris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlists = repository.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val playlistItems = repository.playlistItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedThemes = repository.savedThemes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTab = MutableStateFlow(AppTab.REELS)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
    val videos: StateFlow<List<VideoItem>> = _videos.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<AudioItem>>(emptyList())
    val audioTracks: StateFlow<List<AudioItem>> = _audioTracks.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _videoSearchQuery = MutableStateFlow("")
    val videoSearchQuery: StateFlow<String> = _videoSearchQuery.asStateFlow()

    private val _selectedVideoFolder = MutableStateFlow<String?>(null)
    val selectedVideoFolder: StateFlow<String?> = _selectedVideoFolder.asStateFlow()

    private val _audioSearchQuery = MutableStateFlow("")
    val audioSearchQuery: StateFlow<String> = _audioSearchQuery.asStateFlow()

    private val _audioSort = MutableStateFlow(AudioSortOption.DATE)
    val audioSort: StateFlow<AudioSortOption> = _audioSort.asStateFlow()

    private val _audioFilter = MutableStateFlow(AudioFilterTab.ALL)
    val audioFilter: StateFlow<AudioFilterTab> = _audioFilter.asStateFlow()

    private val _currentVideoIndex = MutableStateFlow(0)
    val currentVideoIndex: StateFlow<Int> = _currentVideoIndex.asStateFlow()

    private val _pendingResumeUri = MutableStateFlow<Pair<String, Long>?>(null)
    val pendingResumeUri: StateFlow<Pair<String, Long>?> = _pendingResumeUri.asStateFlow()

    private val _subtitles = MutableStateFlow<List<SubtitleCue>>(emptyList())
    val subtitles: StateFlow<List<SubtitleCue>> = _subtitles.asStateFlow()

    private val _subtitleFileName = MutableStateFlow<String?>(null)
    val subtitleFileName: StateFlow<String?> = _subtitleFileName.asStateFlow()

    private val _operationStatus = MutableStateFlow(MediaOperationStatus())
    val operationStatus: StateFlow<MediaOperationStatus> = _operationStatus.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private val _autoAccentColor = MutableStateFlow<Color?>(null)
    val autoAccentColor: StateFlow<Color?> = _autoAccentColor.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    private val _isVideoPlaying = MutableStateFlow(false)
    val isVideoPlaying: StateFlow<Boolean> = _isVideoPlaying.asStateFlow()

    private val _currentLyrics = MutableStateFlow<String?>(null)
    val currentLyrics: StateFlow<String?> = _currentLyrics.asStateFlow()

    val videoFolders: StateFlow<List<String>> = _videos.combine(_selectedVideoFolder) { list, _ ->
        list.map { it.folderName }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredVideos: StateFlow<List<VideoItem>> = combine(
        _videos, _videoSearchQuery, _selectedVideoFolder
    ) { list, query, folder ->
        list.filter { v ->
            val matchFolder = folder == null || v.folderName == folder
            val matchQuery = query.isBlank() ||
                v.name.contains(query, ignoreCase = true) ||
                v.folderName.contains(query, ignoreCase = true)
            matchFolder && matchQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAudio: StateFlow<List<AudioItem>> = combine(
        _audioTracks, _audioSearchQuery, _audioSort, _audioFilter, favoriteAudioUris, audioHistory, mostPlayedAudio
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val tracks = args[0] as List<AudioItem>
        val query = args[1] as String
        val sort = args[2] as AudioSortOption
        val filter = args[3] as AudioFilterTab
        @Suppress("UNCHECKED_CAST")
        val favs = (args[4] as List<String>).toSet()
        @Suppress("UNCHECKED_CAST")
        val recent = args[5] as List<com.example.data.db.MediaHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val most = args[6] as List<com.example.data.db.MediaHistoryEntity>

        val base = when (filter) {
            AudioFilterTab.ALL, AudioFilterTab.PLAYLISTS -> tracks
            AudioFilterTab.FAVORITES -> tracks.filter { it.uri.toString() in favs }
            AudioFilterTab.RECENT -> {
                val order = recent.mapIndexed { i, e -> e.mediaUri to i }.toMap()
                tracks.filter { it.uri.toString() in order }.sortedBy { order[it.uri.toString()] ?: Int.MAX_VALUE }
            }
            AudioFilterTab.MOST_PLAYED -> {
                val counts = most.associate { it.mediaUri to it.playCount }
                tracks.filter { (counts[it.uri.toString()] ?: 0) > 0 }
                    .sortedByDescending { counts[it.uri.toString()] ?: 0 }
            }
        }

        val searched = if (query.isBlank()) base else base.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
        }

        if (filter == AudioFilterTab.RECENT || filter == AudioFilterTab.MOST_PLAYED) {
            searched
        } else {
            when (sort) {
                AudioSortOption.NAME -> searched.sortedBy { it.title.lowercase() }
                AudioSortOption.DATE -> searched.sortedByDescending { it.dateAddedSec }
                AudioSortOption.SIZE -> searched.sortedByDescending { it.sizeBytes }
                AudioSortOption.DURATION -> searched.sortedByDescending { it.durationMs }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        audioController.connect()
        refreshCacheSize()
        scanMedia()
        viewModelScope.launch {
            settings.collect { s ->
                if (s.autoThemeFromBackground && s.backgroundImageUri != null) {
                    val c = MediaTools.extractDominantColor(app, Uri.parse(s.backgroundImageUri))
                    _autoAccentColor.value = c
                } else {
                    _autoAccentColor.value = null
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun setPipMode(inPip: Boolean) {
        _isInPipMode.value = inPip
    }

    fun setVideoPlayingState(playing: Boolean) {
        _isVideoPlaying.value = playing
    }

    fun scanMedia() {
        viewModelScope.launch {
            _isScanning.value = true
            val scannedVideos = repository.scanDeviceVideos()
            val scannedAudio = repository.scanDeviceAudio()
            val userVideos = _videos.value.filter { it.isUserAdded }
            val userAudio = _audioTracks.value.filter { it.isUserAdded }
            _videos.value = (userVideos + scannedVideos).distinctBy { it.uri }
            _audioTracks.value = (userAudio + scannedAudio).distinctBy { it.uri }
            _isScanning.value = false
            refreshCacheSize()
        }
    }

    fun importPickedVideo(uri: Uri) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch {
            val item = repository.videoFromPickedUri(uri)
            _videos.update { (listOf(item) + it).distinctBy { v -> v.uri } }
            _selectedTab.value = AppTab.REELS
            _currentVideoIndex.value = 0
            _videoSearchQuery.value = ""
            _selectedVideoFolder.value = null
        }
    }

    fun importPickedAudio(uri: Uri) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch {
            val item = repository.audioFromPickedUri(uri)
            _audioTracks.update { (listOf(item) + it).distinctBy { a -> a.uri } }
            _selectedTab.value = AppTab.MP3
            audioController.playTrack(item, _audioTracks.value)
        }
    }

    fun updateVideoSearch(query: String) {
        _videoSearchQuery.value = query
    }

    fun selectVideoFolder(folder: String?) {
        _selectedVideoFolder.value = folder
        _currentVideoIndex.value = 0
    }

    fun updateCurrentVideoIndex(index: Int) {
        _currentVideoIndex.value = index
    }

    fun updateAudioSearch(query: String) {
        _audioSearchQuery.value = query
    }

    fun setAudioSort(sort: AudioSortOption) {
        _audioSort.value = sort
    }

    fun setAudioFilter(filter: AudioFilterTab) {
        _audioFilter.value = filter
    }

    fun recordVideoProgress(video: VideoItem, positionMs: Long, incrementPlay: Boolean = false) {
        viewModelScope.launch {
            repository.recordHistory(
                uri = video.uri.toString(),
                mediaType = "video",
                title = video.name,
                subtitle = video.folderName,
                durationMs = video.durationMs,
                positionMs = positionMs,
                incrementPlayCount = incrementPlay
            )
        }
    }

    fun resumeVideoFromHistory(uriString: String, positionMs: Long) {
        val idx = filteredVideos.value.indexOfFirst { it.uri.toString() == uriString }
        if (idx >= 0) {
            _pendingResumeUri.value = uriString to positionMs
            _currentVideoIndex.value = idx
            _selectedTab.value = AppTab.REELS
        } else {
            val allIdx = _videos.value.indexOfFirst { it.uri.toString() == uriString }
            if (allIdx >= 0) {
                _selectedVideoFolder.value = null
                _videoSearchQuery.value = ""
                _pendingResumeUri.value = uriString to positionMs
                _currentVideoIndex.value = allIdx
                _selectedTab.value = AppTab.REELS
            }
        }
    }

    fun clearPendingResume() {
        _pendingResumeUri.value = null
    }

    fun toggleFavoriteVideo(video: VideoItem) {
        viewModelScope.launch {
            repository.toggleFavorite(video.uri.toString(), "video", video.name)
        }
    }

    fun toggleFavoriteAudio(track: AudioItem) {
        viewModelScope.launch {
            repository.toggleFavorite(track.uri.toString(), "audio", track.title)
        }
    }

    fun playAudioTrack(track: AudioItem, queue: List<AudioItem> = filteredAudio.value, startPos: Long = 0L) {
        _currentLyrics.value = null
        audioController.playTrack(track, queue.ifEmpty { _audioTracks.value }, startPos)
    }

    fun playPlaylistTracks(playlistId: Long) {
        val entries = playlistItems.value.filter { it.playlistId == playlistId && it.mediaType == "audio" }
        val uris = entries.map { it.mediaUri }.toSet()
        val matching = _audioTracks.value.filter { it.uri.toString() in uris }
        if (matching.isNotEmpty()) {
            playAudioTrack(matching.first(), matching)
        } else {
            emitToast("No playable audio tracks in this playlist")
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name)
            emitToast("Playlist created")
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(id)
        }
    }

    fun addVideoToPlaylist(playlistId: Long, video: VideoItem) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, video.uri.toString(), "video", video.name, video.folderName, video.durationMs)
            emitToast("Added to playlist")
        }
    }

    fun addAudioToPlaylist(playlistId: Long, track: AudioItem) {
        viewModelScope.launch {
            repository.addToPlaylist(playlistId, track.uri.toString(), "audio", track.title, track.artist, track.durationMs)
            emitToast("Added to playlist")
        }
    }

    fun loadSubtitleUri(uri: Uri) {
        viewModelScope.launch {
            val cues = MediaTools.parseSubtitleFile(app, uri)
            _subtitles.value = cues
            _subtitleFileName.value = uri.lastPathSegment?.substringAfterLast('/') ?: "subtitle.srt"
            if (cues.isEmpty()) {
                emitToast("No valid subtitle cues found")
            } else {
                emitToast("Loaded ${cues.size} subtitle cues")
            }
        }
    }

    fun loadLyricsUri(uri: Uri) {
        viewModelScope.launch {
            val text = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            _currentLyrics.value = text?.takeIf { it.isNotBlank() }
        }
    }

    fun clearSubtitles() {
        _subtitles.value = emptyList()
        _subtitleFileName.value = null
    }

    fun convertVideoToAudio(video: VideoItem, quality: ConvertQuality) {
        viewModelScope.launch {
            _operationStatus.value = MediaOperationStatus(isRunning = true, label = "Converting to audio (${quality.label})…", progress = 0.05f)
            val result = MediaTools.extractAudioFromVideo(
                context = app,
                videoUri = video.uri,
                baseName = video.name,
                quality = quality,
                folderName = settings.value.downloadFolder,
                onProgress = { p ->
                    _operationStatus.update { it.copy(progress = p) }
                }
            )
            result.onSuccess { path ->
                _operationStatus.value = MediaOperationStatus(isRunning = false, message = "Saved: $path")
                emitToast("Saved: $path")
                scanMedia()
            }.onFailure { err ->
                _operationStatus.value = MediaOperationStatus(
                    isRunning = false,
                    message = err.message ?: "Audio extraction failed",
                    isError = true
                )
                emitToast(err.message ?: "Audio extraction failed")
            }
        }
    }

    fun trimMedia(
        uri: Uri,
        baseName: String,
        isVideo: Boolean,
        startMs: Long,
        endMs: Long
    ) {
        viewModelScope.launch {
            _operationStatus.value = MediaOperationStatus(isRunning = true, label = "Trimming media…", progress = 0.05f)
            val result = MediaTools.trimMedia(
                context = app,
                sourceUri = uri,
                baseName = baseName,
                isVideo = isVideo,
                startMs = startMs,
                endMs = endMs,
                folderName = settings.value.downloadFolder,
                onProgress = { p -> _operationStatus.update { it.copy(progress = p) } }
            )
            result.onSuccess { path ->
                _operationStatus.value = MediaOperationStatus(isRunning = false, message = "Trimmed: $path")
                emitToast("Trimmed: $path")
                scanMedia()
            }.onFailure { err ->
                _operationStatus.value = MediaOperationStatus(
                    isRunning = false,
                    message = err.message ?: "Trim failed",
                    isError = true
                )
                emitToast(err.message ?: "Trim failed")
            }
        }
    }

    fun saveVideoCopy(video: VideoItem) {
        viewModelScope.launch {
            val saved = repository.saveCopyToFolder(video.uri, video.displayName, settings.value.downloadFolder, true)
            if (saved != null) {
                emitToast("Saved copy: $saved")
                scanMedia()
            } else {
                emitToast("Could not save copy")
            }
        }
    }

    fun renameVideo(video: VideoItem, newBaseName: String) {
        val ext = video.displayName.substringAfterLast('.', "mp4")
        val target = if (newBaseName.contains('.')) newBaseName else "$newBaseName.$ext"
        viewModelScope.launch {
            val ok = repository.renameMedia(video.uri, target)
            if (ok) {
                emitToast("Renamed to $target")
                scanMedia()
            } else {
                emitToast("Rename requires permission on Android 11+")
            }
        }
    }

    fun deleteVideo(video: VideoItem) {
        viewModelScope.launch {
            val ok = repository.deleteMedia(video.uri)
            if (ok) {
                _videos.update { it.filterNot { v -> v.uri == video.uri } }
                emitToast("Deleted ${video.name}")
            } else {
                emitToast("Could not delete this system-protected file")
            }
        }
    }

    fun shareMedia(uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            app.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.updateSettings(transform) }
    }

    fun applySavedTheme(preset: SavedThemeEntity) {
        val mode = ThemeMode.entries.find { it.id == preset.themeMode } ?: ThemeMode.DARK
        updateSettings {
            it.copy(
                themeMode = mode,
                customAccentHex = preset.accentHex,
                backgroundImageUri = preset.backgroundUri,
                useDefaultAmbientBg = preset.useDefaultBackdrop,
                backgroundBlur = preset.blur,
                backgroundOpacity = preset.opacity
            )
        }
        emitToast("Applied ${preset.name}")
    }

    fun saveCurrentThemePreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveThemePreset(name, settings.value)
            emitToast("Theme saved")
        }
    }

    fun deleteThemePreset(id: Long) {
        viewModelScope.launch { repository.deleteThemePreset(id) }
    }

    fun exportBackupToUri(uri: Uri, successMessage: String) {
        viewModelScope.launch {
            val json = settingsStore.exportBackupJson()
            val ok = runCatching {
                app.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                true
            }.getOrDefault(false)
            emitToast(if (ok) successMessage else "Export failed")
        }
    }

    fun importBackupFromUri(uri: Uri, successMessage: String, failMessage: String) {
        viewModelScope.launch {
            val ok = settingsStore.importBackupFromUri(uri)
            emitToast(if (ok) successMessage else failMessage)
        }
    }

    fun clearCache(doneMessage: String) {
        viewModelScope.launch {
            repository.clearAppCache()
            refreshCacheSize()
            emitToast(doneMessage)
        }
    }

    fun refreshCacheSize() {
        _cacheSizeBytes.value = repository.calculateCacheSizeBytes()
    }

    fun clearOperationMessage() {
        _operationStatus.value = MediaOperationStatus()
    }

    fun selectEqPreset(preset: EqualizerPreset) = audioController.selectEqPreset(preset)
    fun setEqEnabled(enabled: Boolean) = audioController.setEqEnabled(enabled)
    fun updateEqBand(idx: Int, level: Int) = audioController.updateEqBand(idx, level)
    fun updateBassBoost(strength: Int) = audioController.updateBassBoost(strength)

    fun emitToast(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }
}
