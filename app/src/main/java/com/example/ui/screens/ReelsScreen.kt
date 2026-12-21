package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.LocalAppStrings
import com.example.data.VideoItem
import com.example.data.VideoScaleMode
import com.example.media.formatDuration
import com.example.media.formatFileSize
import com.example.ui.PulseReelViewModel
import com.example.ui.components.ConvertQualitySheet
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.PlaylistPickerSheet
import com.example.ui.components.RenameDialog
import com.example.ui.components.SubtitleControlSheet
import com.example.ui.components.SubtitleOverlay
import com.example.ui.components.TrimMediaSheet
import com.example.ui.components.VideoDetailsDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun ReelsScreen(
    viewModel: PulseReelViewModel,
    hasVideoPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onPickVideo: () -> Unit,
    onEnterPip: () -> Unit,
    bottomBarInsetDp: androidx.compose.ui.unit.Dp
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val videos by viewModel.filteredVideos.collectAsStateWithLifecycle()
    val folders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedVideoFolder.collectAsStateWithLifecycle()
    val searchQuery by viewModel.videoSearchQuery.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val favoriteUris by viewModel.favoriteVideoUris.collectAsStateWithLifecycle()
    val videoHistory by viewModel.videoHistory.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val subtitles by viewModel.subtitles.collectAsStateWithLifecycle()
    val subtitleFileName by viewModel.subtitleFileName.collectAsStateWithLifecycle()
    val pendingResume by viewModel.pendingResumeUri.collectAsStateWithLifecycle()
    val isInPip by viewModel.isInPipMode.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentVideoIndex.collectAsStateWithLifecycle()

    var uiVisible by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var is2xSpeed by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var scaleMode by remember { mutableStateOf(VideoScaleMode.FILL) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var showLikeBurst by remember { mutableStateOf(false) }
    var showFabMenu by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showConvertSheet by remember { mutableStateOf(false) }
    var showTrimSheet by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.loadSubtitleUri(it) }
    }

    if (videos.isEmpty()) {
        ReelsEmptyState(
            hasPermission = hasVideoPermission,
            searchQuery = searchQuery,
            onClearSearch = { viewModel.updateVideoSearch(""); viewModel.selectVideoFolder(null) },
            onRequestPermissions = onRequestPermissions,
            onPickVideo = onPickVideo,
            onRescan = { viewModel.scanMedia() },
            bottomBarInsetDp = bottomBarInsetDp
        )
        return
    }

    val safeStart = currentIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { videos.size })
    val activeVideo = videos.getOrNull(pagerState.currentPage) ?: videos.first()

    LaunchedEffect(currentIndex, videos.size) {
        val target = currentIndex.coerceIn(0, (videos.size - 1).coerceAtLeast(0))
        if (target != pagerState.currentPage) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Shared ExoPlayer for crisp instant reel switching
    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = if (settings.autoReplay) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        }
    }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(settings.autoReplay) {
        exoPlayer.repeatMode = if (settings.autoReplay) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(is2xSpeed) {
        exoPlayer.setPlaybackSpeed(if (is2xSpeed) 2f else 1f)
    }

    LaunchedEffect(activeVideo.uri, settings.autoPlay) {
        viewModel.audioController.pause()
        viewModel.updateCurrentVideoIndex(pagerState.currentPage)
        zoomScale = 1f
        val item = MediaItem.fromUri(activeVideo.uri)
        exoPlayer.setMediaItem(item)
        val resumeForThis = pendingResume?.takeIf { it.first == activeVideo.uri.toString() }?.second ?: 0L
        if (resumeForThis > 0L) {
            exoPlayer.seekTo(resumeForThis)
            viewModel.clearPendingResume()
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = settings.autoPlay
        viewModel.recordVideoProgress(activeVideo, resumeForThis, incrementPlay = true)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                viewModel.setVideoPlayingState(playing)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && settings.autoNext && !settings.autoReplay) {
                    val nextPage = (pagerState.currentPage + 1) % videos.size
                    scope.launch { pagerState.animateScrollToPage(nextPage) }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            viewModel.recordVideoProgress(activeVideo, exoPlayer.currentPosition)
            exoPlayer.removeListener(listener)
            viewModel.setVideoPlayingState(false)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (isActive) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.takeIf { it > 0L } ?: activeVideo.durationMs
            delay(250L)
        }
    }

    LaunchedEffect(showLikeBurst) {
        if (showLikeBurst) {
            delay(750L)
            showLikeBurst = false
        }
    }

    val likeScale by animateFloatAsState(
        targetValue = if (showLikeBurst) 1.2f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "likeBurst"
    )

    val isLiked = activeVideo.uri.toString() in favoriteUris
    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(
            state = pagerState,
            userScrollEnabled = !isLocked,
            beyondViewportPageCount = 0,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val video = videos[page]
            val isCurrent = page == pagerState.currentPage

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(isLocked, video.uri) {
                        if (!isLocked) {
                            detectTapGestures(
                                onTap = {
                                    uiVisible = !uiVisible
                                    if (showFabMenu) showFabMenu = false
                                },
                                onDoubleTap = {
                                    if (video.uri.toString() !in favoriteUris) {
                                        viewModel.toggleFavoriteVideo(video)
                                    }
                                    showLikeBurst = true
                                },
                                onLongPress = { is2xSpeed = true },
                                onPress = {
                                    tryAwaitRelease()
                                    is2xSpeed = false
                                }
                            )
                        }
                    }
                    .pointerInput(isLocked) {
                        if (!isLocked) {
                            detectTransformGestures { _, _, zoom, _ ->
                                zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                            }
                        }
                    }
            ) {
                if (isCurrent) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                player = exoPlayer
                                resizeMode = when (scaleMode) {
                                    VideoScaleMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    VideoScaleMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                    VideoScaleMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                }
                            }
                        },
                        update = { view ->
                            if (view.player != exoPlayer) view.player = exoPlayer
                            view.resizeMode = when (scaleMode) {
                                VideoScaleMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                VideoScaleMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                VideoScaleMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val effectiveZoom = if (scaleMode == VideoScaleMode.ZOOM) maxOf(zoomScale, 1.35f) else zoomScale
                                scaleX = effectiveZoom
                                scaleY = effectiveZoom
                            }
                    )
                }

                // Cinematic gradient scrims so text & actions always stay readable
                if (!isInPip && uiVisible && !isLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .align(Alignment.TopCenter)
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    )
                }
            }
        }

        // Subtitle overlay
        if (!isInPip && subtitles.isNotEmpty()) {
            SubtitleOverlay(
                cues = subtitles,
                positionMs = positionMs,
                syncOffsetMs = settings.subtitleSyncMs,
                sizeSp = settings.subtitleSizeSp,
                colorHex = settings.subtitleColorHex,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp)
                    .padding(bottom = bottomBarInsetDp + if (uiVisible && !isLocked) 136.dp else 44.dp)
            )
        }

        // Double-tap heart burst animation
        if (showLikeBurst) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.Center)
                    .scale(likeScale)
            )
        }

        // Long-press 2x speed pill
        AnimatedVisibility(
            visible = is2xSpeed && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = topPadding + 68.dp)
        ) {
            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.72f)) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.speed2x, color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Top controls (Search, Folders, History, PiP, Lock)
        AnimatedVisibility(
            visible = uiVisible && !isLocked && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = topPadding + 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        strings.tabReels,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    TopOverlayIcon(Icons.Rounded.Search, strings.search, "reels_search_button") {
                        showSearch = !showSearch
                    }
                    TopOverlayIcon(Icons.Rounded.History, strings.watchHistory, "reels_history_button") {
                        showHistorySheet = true
                    }
                    if (settings.pipEnabled) {
                        TopOverlayIcon(Icons.Rounded.PictureInPictureAlt, strings.pipMode, "reels_pip_button") {
                            onEnterPip()
                        }
                    }
                    TopOverlayIcon(Icons.Rounded.Lock, strings.lockScreen, "reels_lock_button") {
                        isLocked = true
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.updateVideoSearch(it) },
                        placeholder = { Text(strings.searchReelsHint, color = Color.White.copy(alpha = 0.65f)) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateVideoSearch("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = Color.White)
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color.Black.copy(alpha = 0.58f),
                            unfocusedContainerColor = Color.Black.copy(alpha = 0.52f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("reels_search_input")
                    )
                }

                if (folders.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedFolder == null,
                                onClick = { viewModel.selectVideoFolder(null) },
                                label = { Text(strings.allFolders, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.Black.copy(alpha = 0.45f),
                                    labelColor = Color.White,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                border = null
                            )
                        }
                        items(folders) { folder ->
                            FilterChip(
                                selected = selectedFolder == folder,
                                onClick = { viewModel.selectVideoFolder(if (selectedFolder == folder) null else folder) },
                                label = { Text(folder, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.Black.copy(alpha = 0.45f),
                                    labelColor = Color.White,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                border = null
                            )
                        }
                    }
                }
            }
        }

        // Right-side Reels action rail
        AnimatedVisibility(
            visible = uiVisible && !isLocked && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = bottomBarInsetDp + 106.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReelRailButton(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = strings.like,
                    tint = if (isLiked) MaterialTheme.colorScheme.primary else Color.White,
                    testTag = "reel_like_button",
                    onClick = { viewModel.toggleFavoriteVideo(activeVideo) }
                )
                ReelRailButton(
                    icon = Icons.Rounded.Share,
                    label = strings.share,
                    testTag = "reel_share_button",
                    onClick = { viewModel.shareMedia(activeVideo.uri, activeVideo.mimeType, activeVideo.name) }
                )
                ReelRailButton(
                    icon = Icons.Rounded.Download,
                    label = strings.download,
                    testTag = "reel_download_button",
                    onClick = { viewModel.saveVideoCopy(activeVideo) }
                )
                ReelRailButton(
                    icon = Icons.Rounded.AudioFile,
                    label = strings.convertToAudio,
                    testTag = "reel_convert_button",
                    onClick = { showConvertSheet = true }
                )
                ReelRailButton(
                    icon = Icons.Rounded.Info,
                    label = strings.info,
                    testTag = "reel_info_button",
                    onClick = { showDetailsDialog = true }
                )
            }
        }

        // Bottom info + controls + progress slider
        AnimatedVisibility(
            visible = uiVisible && !isLocked && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 86.dp, bottom = bottomBarInsetDp + 14.dp)
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(activeVideo.folderName, color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        "${formatDuration(durationMs)} • ${formatFileSize(activeVideo.sizeBytes)}",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    activeVideo.name,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                // Quick toggle pills: Auto-replay, Auto-next, Mute, Scale, Subtitles
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    QuickIconToggle(
                        icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        active = !isMuted,
                        desc = if (isMuted) strings.unmute else strings.mute
                    ) { isMuted = !isMuted }
                    QuickIconToggle(
                        icon = Icons.Rounded.RepeatOne,
                        active = settings.autoReplay,
                        desc = strings.autoReplay
                    ) { viewModel.updateSettings { it.copy(autoReplay = !it.autoReplay) } }
                    QuickIconToggle(
                        icon = Icons.Rounded.SkipNext,
                        active = settings.autoNext,
                        desc = strings.autoNext
                    ) { viewModel.updateSettings { it.copy(autoNext = !it.autoNext, autoReplay = if (!it.autoNext) false else it.autoReplay) } }
                    QuickIconToggle(
                        icon = Icons.Rounded.AspectRatio,
                        active = scaleMode != VideoScaleMode.FIT,
                        desc = scaleMode.name
                    ) {
                        scaleMode = when (scaleMode) {
                            VideoScaleMode.FIT -> VideoScaleMode.FILL
                            VideoScaleMode.FILL -> VideoScaleMode.ZOOM
                            VideoScaleMode.ZOOM -> VideoScaleMode.FIT
                        }
                        zoomScale = 1f
                    }
                    QuickIconToggle(
                        icon = Icons.Rounded.ClosedCaption,
                        active = subtitles.isNotEmpty(),
                        desc = strings.subtitles
                    ) { showSubtitleSheet = true }
                }
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.coerceAtLeast(1L).toFloat()),
                    onValueChange = { exoPlayer.seekTo(it.toLong()) },
                    valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth().height(28.dp)
                )
            }
        }

        // Expanding FAB for Reels actions
        if (uiVisible && !isLocked && !isInPip) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomBarInsetDp + 22.dp)
            ) {
                ReelsFabPopupMenu(
                    visible = showFabMenu,
                    onDismiss = { showFabMenu = false },
                    onConvertAudio = { showConvertSheet = true },
                    onDownload = { viewModel.saveVideoCopy(activeVideo) },
                    onShare = { viewModel.shareMedia(activeVideo.uri, activeVideo.mimeType, activeVideo.name) },
                    onAddPlaylist = { showPlaylistSheet = true },
                    onDetails = { showDetailsDialog = true },
                    onDelete = { showDeleteDialog = true },
                    onRename = { showRenameDialog = true },
                    onTrim = { showTrimSheet = true },
                    onAddSubtitle = { showSubtitleSheet = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 68.dp)
                )
                FloatingActionButton(
                    onClick = { showFabMenu = !showFabMenu },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.BottomEnd).testTag("reels_fab")
                ) {
                    Icon(
                        if (showFabMenu) Icons.Rounded.Close else Icons.Rounded.MoreVert,
                        contentDescription = strings.fabActions
                    )
                }
            }
        }

        // Screen lock overlay with slide-to-unlock
        if (isLocked && !isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.12f))
                    .pointerInput(Unit) { detectTapGestures { /* absorb taps while locked */ } }
            ) {
                SlideToUnlockOverlay(
                    onUnlock = { isLocked = false },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomBarInsetDp + 36.dp)
                )
            }
        }
    }

    // Dialogs & sheets
    if (showHistorySheet) {
        WatchHistorySheet(
            history = videoHistory,
            onResume = { uri, pos -> viewModel.resumeVideoFromHistory(uri, pos) },
            onDismiss = { showHistorySheet = false }
        )
    }
    if (showConvertSheet) {
        ConvertQualitySheet(
            title = activeVideo.name,
            defaultQuality = settings.convertQuality,
            onDismiss = { showConvertSheet = false },
            onConfirm = { quality -> viewModel.convertVideoToAudio(activeVideo, quality) }
        )
    }
    if (showTrimSheet) {
        TrimMediaSheet(
            title = activeVideo.name,
            durationMs = durationMs.takeIf { it > 0L } ?: activeVideo.durationMs,
            isVideo = true,
            onDismiss = { showTrimSheet = false },
            onTrim = { start, end -> viewModel.trimMedia(activeVideo.uri, activeVideo.name, true, start, end) }
        )
    }
    if (showSubtitleSheet) {
        SubtitleControlSheet(
            subtitleFileName = subtitleFileName,
            sizeSp = settings.subtitleSizeSp,
            colorHex = settings.subtitleColorHex,
            syncMs = settings.subtitleSyncMs,
            onPickSubtitle = { subtitlePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/plain", "*/*")) },
            onClear = { viewModel.clearSubtitles() },
            onUpdateSize = { sz -> viewModel.updateSettings { it.copy(subtitleSizeSp = sz) } },
            onUpdateColor = { col -> viewModel.updateSettings { it.copy(subtitleColorHex = col) } },
            onUpdateSync = { sync -> viewModel.updateSettings { it.copy(subtitleSyncMs = sync) } },
            onDismiss = { showSubtitleSheet = false }
        )
    }
    if (showPlaylistSheet) {
        PlaylistPickerSheet(
            playlists = playlists,
            onCreatePlaylist = { viewModel.createPlaylist(it) },
            onSelectPlaylist = { pid -> viewModel.addVideoToPlaylist(pid, activeVideo) },
            onDismiss = { showPlaylistSheet = false }
        )
    }
    if (showDetailsDialog) {
        VideoDetailsDialog(activeVideo) { showDetailsDialog = false }
    }
    if (showRenameDialog) {
        RenameDialog(activeVideo.name, { showRenameDialog = false }) { newName ->
            viewModel.renameVideo(activeVideo, newName)
        }
    }
    if (showDeleteDialog) {
        DeleteConfirmDialog({ showDeleteDialog = false }) {
            viewModel.deleteVideo(activeVideo)
        }
    }
}

@Composable
private fun TopOverlayIcon(
    icon: ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ReelRailButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, modifier = Modifier.testTag(testTag)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.44f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Text(
            label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickIconToggle(
    icon: ImageVector,
    active: Boolean,
    desc: String,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    else Color.White.copy(alpha = 0.16f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = desc,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ReelsEmptyState(
    hasPermission: Boolean,
    searchQuery: String,
    onClearSearch: () -> Unit,
    onRequestPermissions: () -> Unit,
    onPickVideo: () -> Unit,
    onRescan: () -> Unit,
    bottomBarInsetDp: androidx.compose.ui.unit.Dp
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = bottomBarInsetDp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_reels_1797848021032),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.45f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                strings.reelsEmptyTitle,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                strings.reelsEmptySubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            if (searchQuery.isNotBlank()) {
                Button(onClick = onClearSearch, shape = RoundedCornerShape(16.dp)) {
                    Text(strings.allFolders)
                }
            } else {
                if (!hasPermission) {
                    Button(
                        onClick = onRequestPermissions,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("reels_grant_permission_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(strings.grantPermission)
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Button(
                        onClick = onRescan,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(strings.refresh)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedButton(
                    onClick = onPickVideo,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("reels_pick_video_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(strings.pickVideo)
                }
            }
        }
    }
}
