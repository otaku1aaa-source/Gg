package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.ConvertQuality
import com.example.data.LocalAppStrings
import com.example.data.ThemeMode
import com.example.media.formatFileSize
import com.example.ui.PulseReelViewModel
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.SubtitleColorPalette

@Composable
fun SettingsScreen(
    viewModel: PulseReelViewModel,
    hasVideoPermission: Boolean,
    hasAudioPermission: Boolean,
    hasNotifPermission: Boolean,
    onRequestPermissions: () -> Unit,
    bottomBarInsetDp: Dp
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val savedThemes by viewModel.savedThemes.collectAsStateWithLifecycle()
    val cacheBytes by viewModel.cacheSizeBytes.collectAsStateWithLifecycle()

    var showAboutDialog by remember { mutableStateOf(false) }
    var showSaveThemeDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var themeNameInput by remember { mutableStateOf("") }
    var folderInput by remember { mutableStateOf(settings.downloadFolder) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateSettings {
                it.copy(backgroundImageUri = uri.toString(), useDefaultAmbientBg = false)
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportBackupToUri(it, strings.backupSuccess) }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importBackupFromUri(it, strings.restoreSuccess, strings.restoreFailed) }
    }

    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(top = topPadding),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomBarInsetDp + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.tabSettings, style = MaterialTheme.typography.displaySmall)
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        strings.offlineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Appearance & Theme Card
        item {
            SettingsCard(title = strings.settingsAppearance, icon = Icons.Rounded.Palette) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val modes = listOf(
                        ThemeMode.DARK to strings.themeDark,
                        ThemeMode.LIGHT to strings.themeLight,
                        ThemeMode.AMOLED to strings.themeAmoled,
                        ThemeMode.CUSTOM to strings.themeCustom
                    )
                    items(modes) { (mode, label) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.updateSettings { it.copy(themeMode = mode) } },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(strings.customAccentColor, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPalette.forEach { hex ->
                        val selected = settings.customAccentHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    viewModel.updateSettings { it.copy(customAccentHex = hex, autoThemeFromBackground = false) }
                                }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(strings.backgroundImage, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("pick_bg_image_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pickFromGallery, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.updateSettings {
                                it.copy(backgroundImageUri = null, useDefaultAmbientBg = true)
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.useDefaultBackdrop, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.blurAmount, style = MaterialTheme.typography.bodyMedium)
                    Text("${settings.backgroundBlur.toInt()} dp", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = settings.backgroundBlur,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(backgroundBlur = v) } },
                    valueRange = 0f..30f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.bgOpacity, style = MaterialTheme.typography.bodyMedium)
                    Text("${(settings.backgroundOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = settings.backgroundOpacity,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(backgroundOpacity = v) } },
                    valueRange = 0.05f..0.85f
                )
                SettingSwitchRow(
                    title = strings.autoThemeFromBg,
                    icon = Icons.Rounded.AutoAwesome,
                    checked = settings.autoThemeFromBackground
                ) { enabled ->
                    viewModel.updateSettings { it.copy(autoThemeFromBackground = enabled) }
                }
            }
        }

        // Backup & Restore Themes Card
        item {
            SettingsCard(title = strings.settingsBackup, icon = Icons.Rounded.Backup) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { exportBackupLauncher.launch("pulsereel_theme_backup.json") },
                        modifier = Modifier.weight(1f).testTag("export_backup_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.backupThemes, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).testTag("import_backup_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.restoreThemes, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showSaveThemeDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(strings.saveCurrentTheme)
                }
                if (savedThemes.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(strings.savedThemes, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    savedThemes.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.applySavedTheme(preset) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.accentHex))
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(preset.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteThemePreset(preset.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Playback & Media Card
        item {
            SettingsCard(title = strings.settingsPlayback, icon = Icons.Rounded.VideoSettings) {
                SettingSwitchRow(strings.autoPlayLabel, null, settings.autoPlay) {
                    viewModel.updateSettings { s -> s.copy(autoPlay = it) }
                }
                SettingSwitchRow(strings.autoReplay, null, settings.autoReplay) {
                    viewModel.updateSettings { s -> s.copy(autoReplay = it) }
                }
                SettingSwitchRow(strings.autoNext, null, settings.autoNext) {
                    viewModel.updateSettings { s -> s.copy(autoNext = it) }
                }
                SettingSwitchRow(strings.pipSetting, Icons.Rounded.PictureInPictureAlt, settings.pipEnabled) {
                    viewModel.updateSettings { s -> s.copy(pipEnabled = it) }
                }
                SettingSwitchRow(strings.lockSetting, null, settings.lockScreenSwipeEnabled) {
                    viewModel.updateSettings { s -> s.copy(lockScreenSwipeEnabled = it) }
                }
                Spacer(Modifier.height(8.dp))
                Text(strings.convertQualityLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConvertQuality.entries.forEach { q ->
                        FilterChip(
                            selected = settings.convertQuality == q,
                            onClick = { viewModel.updateSettings { it.copy(convertQuality = q) } },
                            label = { Text(q.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { folderInput = settings.downloadFolder; showFolderDialog = true }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.downloadFolder, style = MaterialTheme.typography.bodyLarge)
                        Text("Movies/${settings.downloadFolder} • Music/${settings.downloadFolder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Subtitle Defaults Card
        item {
            SettingsCard(title = strings.settingsSubtitles, icon = Icons.Rounded.ClosedCaption) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.subtitleSize, style = MaterialTheme.typography.bodyMedium)
                    Text("${settings.subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = settings.subtitleSizeSp,
                    onValueChange = { v -> viewModel.updateSettings { it.copy(subtitleSizeSp = v) } },
                    valueRange = 12f..28f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SubtitleColorPalette.forEach { hex ->
                        val selected = settings.subtitleColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { viewModel.updateSettings { it.copy(subtitleColorHex = hex) } }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(strings.subtitleSync, style = MaterialTheme.typography.bodyMedium)
                    Text("${if (settings.subtitleSyncMs >= 0) "+" else ""}${settings.subtitleSyncMs / 1000.0}s", style = MaterialTheme.typography.labelSmall)
                }
                Slider(
                    value = settings.subtitleSyncMs.toFloat(),
                    onValueChange = { v -> viewModel.updateSettings { it.copy(subtitleSyncMs = v.toLong()) } },
                    valueRange = -5000f..5000f
                )
            }
        }

        // Storage & Permissions Card
        item {
            SettingsCard(title = strings.settingsStorage, icon = Icons.Rounded.Security) {
                PermissionRow(strings.videoPermissionLabel, hasVideoPermission, strings.granted, strings.missing)
                PermissionRow(strings.audioPermissionLabel, hasAudioPermission, strings.granted, strings.missing)
                PermissionRow(strings.notifPermissionLabel, hasNotifPermission, strings.granted, strings.missing)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRequestPermissions,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.managePermissions, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("OS")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { viewModel.clearCache(strings.cacheCleared) },
                    modifier = Modifier.fillMaxWidth().testTag("clear_cache_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${strings.clearCache} (${formatFileSize(cacheBytes)})")
                }
            }
        }

        // Language & General Card
        item {
            SettingsCard(title = strings.settingsGeneral, icon = Icons.Rounded.Language) {
                Text(strings.language, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { viewModel.updateSettings { it.copy(language = AppLanguage.ENGLISH) } },
                        label = { Text("English") },
                        modifier = Modifier.weight(1f).testTag("lang_en_chip")
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ARABIC,
                        onClick = { viewModel.updateSettings { it.copy(language = AppLanguage.ARABIC) } },
                        label = { Text("العربية") },
                        modifier = Modifier.weight(1f).testTag("lang_ar_chip")
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.aboutApp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val marketIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=${context.packageName}")
                            )
                            runCatching { context.startActivity(marketIntent) }
                                .onFailure { viewModel.emitToast("Thank you for supporting PulseReel!") }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.rateApp, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showSaveThemeDialog) {
        AlertDialog(
            onDismissRequest = { showSaveThemeDialog = false },
            title = { Text(strings.saveCurrentTheme) },
            text = {
                OutlinedTextField(
                    value = themeNameInput,
                    onValueChange = { themeNameInput = it },
                    placeholder = { Text(strings.themeNameHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (themeNameInput.isNotBlank()) {
                        viewModel.saveCurrentThemePreset(themeNameInput)
                        themeNameInput = ""
                    }
                    showSaveThemeDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveThemeDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text(strings.downloadFolder) },
            text = {
                OutlinedTextField(
                    value = folderInput,
                    onValueChange = { folderInput = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (folderInput.isNotBlank()) {
                        viewModel.updateSettings { it.copy(downloadFolder = folderInput.trim()) }
                    }
                    showFolderDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = { Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("PulseReel v1.0") },
            text = { Text(strings.aboutDescription) },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text(strings.close) }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    icon: ImageVector?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, grantedText: String, missingText: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Surface(
            shape = CircleShape,
            color = if (granted) Color(0xFF10B981).copy(alpha = 0.2f) else MaterialTheme.colorScheme.errorContainer
        ) {
            Text(
                if (granted) grantedText else missingText,
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
