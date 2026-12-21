package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AudioFilterTab
import com.example.data.AudioItem
import com.example.data.AudioSortOption
import com.example.data.LocalAppStrings
import com.example.media.formatDuration
import com.example.media.formatFileSize
import com.example.ui.PulseReelViewModel
import com.example.ui.components.PlaylistPickerSheet
import com.example.ui.components.TrimMediaSheet

@Composable
fun MusicScreen(
    viewModel: PulseReelViewModel,
    hasAudioPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onPickAudio: () -> Unit,
    bottomBarInsetDp: Dp
) {
    val strings = LocalAppStrings.current
    val tracks by viewModel.filteredAudio.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.audioSearchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.audioSort.collectAsStateWithLifecycle()
    val filterTab by viewModel.audioFilter.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteAudioUris.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playlistItems by viewModel.playlistItems.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()

    var showFullPlayer by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var trimTarget by remember { mutableStateOf<AudioItem?>(null) }
    var playlistTarget by remember { mutableStateOf<AudioItem?>(null) }
    var newPlaylistName by remember { mutableStateOf("") }

    val lyricsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.loadLyricsUri(it) }
    }

    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val miniPlayerHeight = if (audioState.currentTrack != null) 78.dp else 0.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.tabMp3, style = MaterialTheme.typography.displaySmall)
                    Text(
                        "${tracks.size} ${strings.tracksCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showEqSheet = true }, modifier = Modifier.testTag("music_eq_button")) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = strings.equalizer, tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { viewModel.scanMedia() }, modifier = Modifier.testTag("music_refresh_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = strings.refresh)
                }
                IconButton(onClick = onPickAudio, modifier = Modifier.testTag("music_pick_audio_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = strings.pickAudio)
                }
            }

            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateAudioSearch(it) },
                placeholder = { Text(strings.searchMusicHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateAudioSearch("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("music_search_input")
            )

            Spacer(Modifier.height(10.dp))

            // Filter tabs
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    AudioFilterTab.ALL to strings.filterAll,
                    AudioFilterTab.FAVORITES to strings.filterFavorites,
                    AudioFilterTab.RECENT to strings.filterRecent,
                    AudioFilterTab.MOST_PLAYED to strings.filterMostPlayed,
                    AudioFilterTab.PLAYLISTS to strings.filterPlaylists
                )
                items(tabs) { (tab, label) ->
                    FilterChip(
                        selected = filterTab == tab,
                        onClick = { viewModel.setAudioFilter(tab) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }

            // Sort chips when viewing lists
            if (filterTab != AudioFilterTab.PLAYLISTS && filterTab != AudioFilterTab.RECENT && filterTab != AudioFilterTab.MOST_PLAYED) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val sorts = listOf(
                        AudioSortOption.NAME to strings.sortName,
                        AudioSortOption.DATE to strings.sortDate,
                        AudioSortOption.SIZE to strings.sortSize,
                        AudioSortOption.DURATION to strings.sortDuration
                    )
                    items(sorts) { (opt, label) ->
                        FilterChip(
                            selected = sortOption == opt,
                            onClick = { viewModel.setAudioSort(opt) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }

            if (filterTab == AudioFilterTab.PLAYLISTS) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomBarInsetDp + miniPlayerHeight + 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                placeholder = { Text(strings.playlistNameHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newPlaylistName.isNotBlank()) {
                                        viewModel.createPlaylist(newPlaylistName)
                                        newPlaylistName = ""
                                    }
                                },
                                modifier = Modifier.height(54.dp).testTag("create_playlist_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.createPlaylist)
                            }
                        }
                    }
                    if (playlists.isEmpty()) {
                        item {
                            Text(
                                strings.noPlaylists,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            val count = playlistItems.count { it.playlistId == pl.id }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.playPlaylistTracks(pl.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                        Text("$count ${strings.tracksCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (tracks.isEmpty()) {
                MusicEmptyState(
                    hasPermission = hasAudioPermission,
                    onRequestPermissions = onRequestPermissions,
                    onPickAudio = onPickAudio,
                    onRescan = { viewModel.scanMedia() },
                    bottomInset = bottomBarInsetDp + miniPlayerHeight
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomBarInsetDp + miniPlayerHeight + 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tracks, key = { it.uri.toString() }) { track ->
                        val isCurrent = audioState.currentTrack?.uri == track.uri
                        val isFav = track.uri.toString() in favorites
                        AudioTrackRow(
                            track = track,
                            isCurrent = isCurrent,
                            isPlaying = isCurrent && audioState.isPlaying,
                            isFavorite = isFav,
                            onClick = { viewModel.playAudioTrack(track, tracks) },
                            onToggleFav = { viewModel.toggleFavoriteAudio(track) },
                            onTrim = { trimTarget = track },
                            onAddPlaylist = { playlistTarget = track },
                            onShare = { viewModel.shareMedia(track.uri, track.mimeType, track.title) }
                        )
                    }
                }
            }
        }

        // Persistent Mini Player
        AnimatedVisibility(
            visible = audioState.currentTrack != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp)
                .padding(bottom = bottomBarInsetDp + 8.dp)
        ) {
            audioState.currentTrack?.let { current ->
                val progress = if (audioState.durationMs > 0L) {
                    (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFullPlayer = true }
                        .testTag("mini_player")
                ) {
                    Column {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))) {
                                if (current.albumArtUri != null) {
                                    AsyncImage(
                                        model = current.albumArtUri,
                                        contentDescription = current.title,
                                        contentScale = ContentScale.Crop,
                                        error = painterResource(R.drawable.img_default_album_art_1797848018987),
                                        placeholder = painterResource(R.drawable.img_default_album_art_1797848018987),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(R.drawable.img_default_album_art_1797848018987),
                                        contentDescription = current.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(current.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(current.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            IconButton(onClick = { viewModel.audioController.togglePlayPause() }) {
                                Icon(
                                    if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { viewModel.audioController.next() }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(2.5.dp)
                        )
                    }
                }
            }
        }
    }

    if (showFullPlayer && audioState.currentTrack != null) {
        val current = audioState.currentTrack!!
        FullMusicPlayerSheet(
            state = audioState,
            isFavorite = current.uri.toString() in favorites,
            lyrics = lyrics,
            onTogglePlay = { viewModel.audioController.togglePlayPause() },
            onNext = { viewModel.audioController.next() },
            onPrevious = { viewModel.audioController.previous() },
            onSeek = { viewModel.audioController.seekTo(it) },
            onToggleShuffle = { viewModel.audioController.toggleShuffle() },
            onCycleRepeat = { viewModel.audioController.cycleRepeatMode() },
            onToggleFavorite = { viewModel.toggleFavoriteAudio(current) },
            onSetSpeed = { viewModel.audioController.setPlaybackSpeed(it) },
            onSetSleepTimer = { viewModel.audioController.setSleepTimerMinutes(it) },
            onOpenEqualizer = { showEqSheet = true },
            onOpenTrim = { trimTarget = current },
            onAddPlaylist = { playlistTarget = current },
            onShare = { viewModel.shareMedia(current.uri, current.mimeType, current.title) },
            onPickLyrics = { lyricsPicker.launch(arrayOf("text/plain", "*/*")) },
            onDismiss = { showFullPlayer = false }
        )
    }

    if (showEqSheet) {
        EqualizerSheet(
            enabled = audioState.eqEnabled,
            activePreset = audioState.eqPreset,
            bandsMb = audioState.eqBandsMb,
            bassBoost = audioState.bassBoostStrength,
            language = settings.language,
            onToggleEnabled = { viewModel.setEqEnabled(it) },
            onSelectPreset = { viewModel.selectEqPreset(it) },
            onUpdateBand = { i, v -> viewModel.updateEqBand(i, v) },
            onUpdateBass = { viewModel.updateBassBoost(it) },
            onDismiss = { showEqSheet = false }
        )
    }

    trimTarget?.let { track ->
        TrimMediaSheet(
            title = track.title,
            durationMs = track.durationMs,
            isVideo = false,
            onDismiss = { trimTarget = null },
            onTrim = { start, end -> viewModel.trimMedia(track.uri, track.title, false, start, end) }
        )
    }

    playlistTarget?.let { track ->
        PlaylistPickerSheet(
            playlists = playlists,
            onCreatePlaylist = { viewModel.createPlaylist(it) },
            onSelectPlaylist = { pid -> viewModel.addAudioToPlaylist(pid, track) },
            onDismiss = { playlistTarget = null }
        )
    }
}

@Composable
private fun AudioTrackRow(
    track: AudioItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFav: () -> Unit,
    onTrim: () -> Unit,
    onAddPlaylist: () -> Unit,
    onShare: () -> Unit
) {
    val strings = LocalAppStrings.current
    var menuExpanded by remember { mutableStateOf(false) }
    val ext = track.mimeType.substringAfterLast('/').uppercase().take(4)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp))) {
                if (track.albumArtUri != null) {
                    AsyncImage(
                        model = track.albumArtUri,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        error = painterResource(R.drawable.img_default_album_art_1797848018987),
                        placeholder = painterResource(R.drawable.img_default_album_art_1797848018987),
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.img_default_album_art_1797848018987),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isPlaying) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${track.artist} • ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "$ext • ${formatDuration(track.durationMs)} • ${formatFileSize(track.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = strings.like,
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More", modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(strings.trimAudio) },
                        leadingIcon = { Icon(Icons.Rounded.ContentCut, null) },
                        onClick = { menuExpanded = false; onTrim() }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.addToPlaylist) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null) },
                        onClick = { menuExpanded = false; onAddPlaylist() }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.share) },
                        leadingIcon = { Icon(Icons.Rounded.MoreVert, null) },
                        onClick = { menuExpanded = false; onShare() }
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicEmptyState(
    hasPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onPickAudio: () -> Unit,
    onRescan: () -> Unit,
    bottomInset: Dp
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp)
            .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.img_default_album_art_1797848018987),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(164.dp).clip(CircleShape)
        )
        Spacer(Modifier.height(20.dp))
        Text(strings.musicEmptyTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            strings.musicEmptySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        if (!hasPermission) {
            Button(
                onClick = onRequestPermissions,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(strings.grantPermission)
            }
        } else {
            Button(
                onClick = onRescan,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(strings.refresh)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPickAudio,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.pickAudio)
        }
    }
}
