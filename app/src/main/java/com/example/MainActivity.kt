package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.AppTab
import com.example.data.ArabicStrings
import com.example.data.EnglishStrings
import com.example.data.LocalAppStrings
import com.example.ui.PulseReelViewModel
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.OperationProgressBanner
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PulseReelTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PulseReelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val autoAccent by viewModel.autoAccentColor.collectAsStateWithLifecycle()
            val isArabic = settings.language == AppLanguage.ARABIC
            val strings = if (isArabic) ArabicStrings else EnglishStrings
            val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

            CompositionLocalProvider(
                LocalAppStrings provides strings,
                LocalLayoutDirection provides layoutDir
            ) {
                PulseReelTheme(
                    settings = settings,
                    dynamicAccentOverride = if (settings.autoThemeFromBackground) autoAccent else null
                ) {
                    PulseReelRoot(
                        viewModel = viewModel,
                        onEnterPip = { enterVideoPipMode() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        val mime = intent.type ?: contentResolver.getType(uri).orEmpty()
        if (mime.startsWith("audio/")) {
            viewModel.importPickedAudio(uri)
        } else if (mime.startsWith("video/")) {
            viewModel.importPickedVideo(uri)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.settings.value.pipEnabled &&
            viewModel.selectedTab.value == AppTab.REELS &&
            viewModel.isVideoPlaying.value
        ) {
            enterVideoPipMode()
        }
    }

    private fun enterVideoPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(9, 16))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setPipMode(isInPictureInPictureMode)
    }
}

@Composable
private fun PulseReelRoot(
    viewModel: PulseReelViewModel,
    onEnterPip: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isInPip by viewModel.isInPipMode.collectAsStateWithLifecycle()
    val opStatus by viewModel.operationStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    fun checkPerm(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    fun readVideoGranted(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        checkPerm(Manifest.permission.READ_MEDIA_VIDEO)
    } else checkPerm(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun readAudioGranted(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        checkPerm(Manifest.permission.READ_MEDIA_AUDIO)
    } else checkPerm(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun notifGranted(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        checkPerm(Manifest.permission.POST_NOTIFICATIONS)
    } else true

    var hasVideoPerm by remember { mutableStateOf(readVideoGranted()) }
    var hasAudioPerm by remember { mutableStateOf(readAudioGranted()) }
    var hasNotifPerm by remember { mutableStateOf(notifGranted()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasVideoPerm = readVideoGranted()
        hasAudioPerm = readAudioGranted()
        hasNotifPerm = notifGranted()
        viewModel.scanMedia()
    }

    val requestMediaPermissions: () -> Unit = {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_VIDEO)
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.importPickedVideo(it) }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importPickedAudio(it) }
    }

    LaunchedEffect(Unit) {
        if (!hasVideoPerm || !hasAudioPerm) {
            requestMediaPermissions()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTopInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp
        val showBottomNav = !isExpanded && !isInPip
        val bottomBarInsetDp = if (showBottomNav) 80.dp + navBarInset else navBarInset

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = bottomBarInsetDp)
                )
            },
            bottomBar = {
                if (showBottomNav) {
                    NavigationBar(
                        containerColor = if (selectedTab == AppTab.REELS) {
                            Color(0xFF0A0C12).copy(alpha = 0.88f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                        },
                        tonalElevation = 6.dp
                    ) {
                        val reelsSelected = selectedTab == AppTab.REELS
                        val mp3Selected = selectedTab == AppTab.MP3
                        val settingsSelected = selectedTab == AppTab.SETTINGS
                        val inactiveColor = if (reelsSelected) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant

                        NavigationBarItem(
                            selected = reelsSelected,
                            onClick = { viewModel.selectTab(AppTab.REELS) },
                            icon = {
                                Icon(
                                    if (reelsSelected) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle,
                                    contentDescription = strings.tabReels,
                                    tint = if (reelsSelected) MaterialTheme.colorScheme.primary else inactiveColor
                                )
                            },
                            label = {
                                Text(
                                    strings.tabReels,
                                    color = if (reelsSelected) Color.White else inactiveColor
                                )
                            },
                            modifier = Modifier.testTag("nav_reels_tab")
                        )
                        NavigationBarItem(
                            selected = mp3Selected,
                            onClick = { viewModel.selectTab(AppTab.MP3) },
                            icon = {
                                Icon(
                                    if (mp3Selected) Icons.Rounded.MusicNote else Icons.Outlined.MusicNote,
                                    contentDescription = strings.tabMp3,
                                    tint = if (mp3Selected) MaterialTheme.colorScheme.primary else inactiveColor
                                )
                            },
                            label = {
                                Text(
                                    strings.tabMp3,
                                    color = if (mp3Selected) MaterialTheme.colorScheme.onSurface else inactiveColor
                                )
                            },
                            modifier = Modifier.testTag("nav_mp3_tab")
                        )
                        NavigationBarItem(
                            selected = settingsSelected,
                            onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                            icon = {
                                Icon(
                                    if (settingsSelected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                    contentDescription = strings.tabSettings,
                                    tint = if (settingsSelected) MaterialTheme.colorScheme.primary else inactiveColor
                                )
                            },
                            label = {
                                Text(
                                    strings.tabSettings,
                                    color = if (settingsSelected) MaterialTheme.colorScheme.onSurface else inactiveColor
                                )
                            },
                            modifier = Modifier.testTag("nav_settings_tab")
                        )
                    }
                }
            }
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                AmbientBackdrop(settings = settings)

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isExpanded && !isInPip) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight().padding(top = statusTopInset),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)
                        ) {
                            NavigationRailItem(
                                selected = selectedTab == AppTab.REELS,
                                onClick = { viewModel.selectTab(AppTab.REELS) },
                                icon = { Icon(if (selectedTab == AppTab.REELS) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle, strings.tabReels) },
                                label = { Text(strings.tabReels) }
                            )
                            NavigationRailItem(
                                selected = selectedTab == AppTab.MP3,
                                onClick = { viewModel.selectTab(AppTab.MP3) },
                                icon = { Icon(if (selectedTab == AppTab.MP3) Icons.Rounded.MusicNote else Icons.Outlined.MusicNote, strings.tabMp3) },
                                label = { Text(strings.tabMp3) }
                            )
                            NavigationRailItem(
                                selected = selectedTab == AppTab.SETTINGS,
                                onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                                icon = { Icon(if (selectedTab == AppTab.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings, strings.tabSettings) },
                                label = { Text(strings.tabSettings) }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Crossfade(targetState = selectedTab, label = "tabCrossfade") { tab ->
                            when (tab) {
                                AppTab.REELS -> ReelsScreen(
                                    viewModel = viewModel,
                                    hasVideoPermission = hasVideoPerm,
                                    onRequestPermissions = requestMediaPermissions,
                                    onPickVideo = {
                                        pickVideoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    onEnterPip = onEnterPip,
                                    bottomBarInsetDp = bottomBarInsetDp
                                )
                                AppTab.MP3 -> MusicScreen(
                                    viewModel = viewModel,
                                    hasAudioPermission = hasAudioPerm,
                                    onRequestPermissions = requestMediaPermissions,
                                    onPickAudio = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                                    bottomBarInsetDp = bottomBarInsetDp
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    viewModel = viewModel,
                                    hasVideoPermission = hasVideoPerm,
                                    hasAudioPermission = hasAudioPerm,
                                    hasNotifPermission = hasNotifPerm,
                                    onRequestPermissions = requestMediaPermissions,
                                    bottomBarInsetDp = bottomBarInsetDp
                                )
                            }
                        }
                    }
                }

                // Floating progress banner for audio extraction & trimming
                OperationProgressBanner(
                    status = opStatus,
                    onDismiss = { viewModel.clearOperationMessage() },
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = statusTopInset + 56.dp)
                )
            }
        }
    }
}
