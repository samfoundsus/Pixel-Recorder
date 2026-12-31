package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.settings.AudioFormatOption
import com.example.data.settings.AudioQuality
import com.example.data.settings.AudioSourceOption
import com.example.data.settings.BitrateOption
import com.example.data.settings.SampleRateOption
import com.example.data.settings.SettingsManager
import com.example.data.settings.TranscriptionLanguage
import com.example.ui.components.ExpressiveConnectedSegment
import com.example.ui.components.ExpressiveLoadingIndicator
import com.example.ui.theme.ContrastLevel
import com.example.ui.theme.ThemeMode
import com.example.update.UpdateCheckResult
import com.example.update.UpdateChecker
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    settingsManager: SettingsManager,
    themeMode: ThemeMode? = null,
    onBack: () -> Unit,
    onPausePlayback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    // SAF Folder Picker launcher for changing storage location
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val success = settingsManager.setStorageTreeUri(uri)
            if (success) {
                Toast.makeText(
                    context,
                    "Storage location updated to ${settingsManager.formatTreeUriName(uri)}",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(context, "Failed to set storage location", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Settings StateFlows
    val audioQuality by settingsManager.audioQuality.collectAsStateWithLifecycle()
    val audioFormat by settingsManager.audioFormat.collectAsStateWithLifecycle()
    val sampleRate by settingsManager.sampleRate.collectAsStateWithLifecycle()
    val bitrate by settingsManager.bitrate.collectAsStateWithLifecycle()
    val audioSource by settingsManager.audioSource.collectAsStateWithLifecycle()
    val transcriptionLanguage by settingsManager.transcriptionLanguage.collectAsStateWithLifecycle()
    val autoTranscriptionEnabled by settingsManager.autoTranscriptionEnabled.collectAsStateWithLifecycle()
    val skipForwardSec by settingsManager.skipForwardSec.collectAsStateWithLifecycle()
    val skipBackwardSec by settingsManager.skipBackwardSec.collectAsStateWithLifecycle()
    val storedThemeMode by settingsManager.themeMode.collectAsStateWithLifecycle()
    val activeThemeMode = themeMode ?: storedThemeMode
    val contrastLevel by settingsManager.contrastLevel.collectAsStateWithLifecycle()
    val autoCheckUpdates by settingsManager.autoCheckUpdates.collectAsStateWithLifecycle()
    val storageStats by settingsManager.storageStats.collectAsStateWithLifecycle()

    // Update checker UI state
    val updatesConfigured = remember { UpdateChecker.isConfigured }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf("Check for a newer release") }
    var availableUpdate by remember { mutableStateOf<UpdateCheckResult.UpdateAvailable?>(null) }

    // Dialog state
    var showQualityDialog by remember { mutableStateOf(false) }
    var showFormatDialog by remember { mutableStateOf(false) }
    var showSampleRateDialog by remember { mutableStateOf(false) }
    var showBitrateDialog by remember { mutableStateOf(false) }
    var showAudioSourceDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSkipForwardDialog by remember { mutableStateOf(false) }
    var showSkipBackwardDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showStorageLocationDialog by remember { mutableStateOf(false) }
    var showClearCacheConfirmDialog by remember { mutableStateOf(false) }
    var isLicenseExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        settingsManager.refreshStorageStats()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLargeEmphasized
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onPausePlayback()
                            onBack()
                        },
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Library"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                scrollBehavior = scrollBehavior
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // 1. Recording Section (5 segmented items)
            item {
                SettingsSectionHeader(title = "Recording")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSegmentedPreferenceRow(
                        index = 0,
                        count = 5,
                        title = "Audio quality",
                        subtitle = "${audioQuality.displayName} • ${audioQuality.subtitle}",
                        testTag = "setting_audio_quality",
                        onClick = { showQualityDialog = true }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 1,
                        count = 5,
                        title = "Audio format",
                        subtitle = "${audioFormat.displayName} • ${audioFormat.subtitle}",
                        testTag = "setting_audio_format",
                        onClick = { showFormatDialog = true }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 2,
                        count = 5,
                        title = "Sample rate",
                        subtitle = sampleRate.displayName,
                        testTag = "setting_sample_rate",
                        onClick = { showSampleRateDialog = true }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 3,
                        count = 5,
                        title = "Bitrate",
                        subtitle = bitrate.displayName,
                        testTag = "setting_bitrate",
                        onClick = { showBitrateDialog = true }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 4,
                        count = 5,
                        title = "Audio source",
                        subtitle = "${audioSource.displayName} (${audioSource.subtitle})",
                        testTag = "setting_audio_source",
                        onClick = { showAudioSourceDialog = true }
                    )
                }
            }

            // 2. Transcription Section (2 segmented items)
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SettingsSectionHeader(title = "Transcription")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSegmentedPreferenceRow(
                        index = 0,
                        count = 2,
                        title = "Transcription language",
                        subtitle = transcriptionLanguage.displayName,
                        testTag = "setting_transcription_language",
                        onClick = { showLanguageDialog = true }
                    )
                    SettingsSegmentedSwitchRow(
                        index = 1,
                        count = 2,
                        title = "Automatic transcription",
                        subtitle = "Transcribe recordings automatically after saving",
                        checked = autoTranscriptionEnabled,
                        onCheckedChange = { settingsManager.setAutoTranscriptionEnabled(it) },
                        testTag = "setting_auto_transcription_switch"
                    )
                }
            }

            // 3. Playback Section (2 segmented items)
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SettingsSectionHeader(title = "Playback")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSegmentedPreferenceRow(
                        index = 0,
                        count = 2,
                        title = "Skip forward",
                        subtitle = "$skipForwardSec seconds",
                        testTag = "setting_skip_forward",
                        onClick = { showSkipForwardDialog = true }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 1,
                        count = 2,
                        title = "Skip backward",
                        subtitle = "$skipBackwardSec seconds",
                        testTag = "setting_skip_backward",
                        onClick = { showSkipBackwardDialog = true }
                    )
                }
            }

            // 4. Appearance Section (Theme + Contrast)
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SettingsSectionHeader(title = "Appearance")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSegmentedPreferenceRow(
                        index = 0,
                        count = 2,
                        title = "Theme",
                        subtitle = when (activeThemeMode) {
                            ThemeMode.SYSTEM -> "System default"
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.DARK -> "Dark"
                        },
                        testTag = "setting_theme_mode",
                        onClick = { showThemeDialog = true }
                    )
                    SettingsSegmentedContrastRow(
                        index = 1,
                        count = 2,
                        selectedLevel = contrastLevel,
                        onSelect = { level ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            settingsManager.setContrastLevel(level)
                        }
                    )
                }
            }

            // 5. Storage Section (4 segmented items)
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SettingsSectionHeader(title = "Storage")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSegmentedPreferenceRow(
                        index = 0,
                        count = 4,
                        title = "Recording storage location",
                        subtitle = storageStats.storagePath,
                        testTag = "setting_storage_location",
                        onClick = { showStorageLocationDialog = true }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 1,
                        count = 4,
                        title = "Change storage location",
                        subtitle = "Select a folder in shared Internal Storage",
                        testTag = "setting_change_storage_location",
                        onClick = { folderPickerLauncher.launch(null) }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 2,
                        count = 4,
                        title = "Storage used",
                        subtitle = "${storageStats.formatTotalSize()} (${storageStats.recordingCount} audio files)",
                        testTag = "setting_storage_used",
                        onClick = {
                            settingsManager.refreshStorageStats()
                            Toast.makeText(context, "Storage refreshed", Toast.LENGTH_SHORT).show()
                        }
                    )
                    SettingsSegmentedPreferenceRow(
                        index = 3,
                        count = 4,
                        title = "Clear temporary files",
                        subtitle = "Free temporary caches (${storageStats.formatTempSize()})",
                        testTag = "setting_clear_cache",
                        onClick = { showClearCacheConfirmDialog = true }
                    )
                }
            }

            // 6. Updates Section (only when GITHUB_REPO is configured)
            if (updatesConfigured) {
                item {
                    Spacer(modifier = Modifier.height(28.dp))
                    SettingsSectionHeader(title = "Updates")
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SegmentedListItem(
                            onClick = {
                                if (!isCheckingUpdate) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isCheckingUpdate = true
                                    availableUpdate = null
                                    coroutineScope.launch {
                                        val result = UpdateChecker.checkLatestRelease()
                                        settingsManager.markUpdateChecked()
                                        isCheckingUpdate = false
                                        when (result) {
                                            is UpdateCheckResult.UpdateAvailable -> {
                                                availableUpdate = result
                                                updateStatusText = "Version ${result.versionName} is available"
                                            }
                                            UpdateCheckResult.UpToDate -> {
                                                updateStatusText = "You're up to date"
                                            }
                                            UpdateCheckResult.NotConfigured -> {
                                                updateStatusText = "Check for a newer release"
                                            }
                                            is UpdateCheckResult.Error -> {
                                                updateStatusText = "Couldn't check right now"
                                            }
                                        }
                                    }
                                }
                            },
                            shapes = expressiveGroupShapes(index = 0, count = 2),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            supportingContent = {
                                Text(
                                    text = if (isCheckingUpdate) "Checking…" else updateStatusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingContent = {
                                when {
                                    isCheckingUpdate -> {
                                        ExpressiveLoadingIndicator(
                                            modifier = Modifier.size(24.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    availableUpdate != null -> {
                                        TextButton(
                                            onClick = {
                                                val url = availableUpdate?.downloadUrl ?: return@TextButton
                                                try {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                } catch (_: Exception) {}
                                            },
                                            modifier = Modifier.testTag("update_download_button")
                                        ) {
                                            Text("Update", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            },
                            content = {
                                Text(
                                    text = "Check for updates",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("setting_check_updates")
                        )

                        SettingsSegmentedSwitchRow(
                            index = 1,
                            count = 2,
                            title = "Check automatically",
                            subtitle = "Check once a day when opening the app",
                            checked = autoCheckUpdates,
                            onCheckedChange = { enabled ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                settingsManager.setAutoCheckUpdates(enabled)
                            },
                            testTag = "setting_auto_check_updates_switch"
                        )
                    }
                }
            }

            // 7. About Section
            item {
                Spacer(modifier = Modifier.height(28.dp))
                SettingsSectionHeader(title = "About")
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSegmentedPreferenceRow(
                        index = 0,
                        count = 2,
                        title = "Version",
                        subtitle = BuildConfig.VERSION_NAME,
                        testTag = "setting_app_version",
                        onClick = {}
                    )
                    SettingsSegmentedLicenseRow(
                        index = 1,
                        count = 2,
                        expanded = isLicenseExpanded,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isLicenseExpanded = !isLicenseExpanded
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(28.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Recorder",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // --- Dialogs ---

    if (showQualityDialog) {
        SingleChoiceDialog(
            title = "Audio quality",
            options = AudioQuality.values().toList(),
            selectedOption = audioQuality,
            optionLabel = { "${it.displayName} (${it.subtitle})" },
            onSelect = {
                settingsManager.setAudioQuality(it)
                showQualityDialog = false
            },
            onDismiss = { showQualityDialog = false }
        )
    }

    if (showFormatDialog) {
        val formats = AudioFormatOption.values().toList()
        AlertDialog(
            onDismissRequest = { showFormatDialog = false },
            title = { Text("Audio format", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    formats.forEach { format ->
                        val enabled = format.isSupported
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(enabled = enabled) {
                                    settingsManager.setAudioFormat(format)
                                    showFormatDialog = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            RadioButton(
                                selected = audioFormat == format,
                                onClick = if (enabled) {
                                    {
                                        settingsManager.setAudioFormat(format)
                                        showFormatDialog = false
                                    }
                                } else null,
                                enabled = enabled,
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = format.displayName + if (!enabled) " (Unavailable on device)" else "",
                                    style = if (audioFormat == format) {
                                        MaterialTheme.typography.bodyLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = if (enabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                    }
                                )
                                Text(
                                    text = format.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = if (enabled) 0.85f else 0.4f
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFormatDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showSampleRateDialog) {
        SingleChoiceDialog(
            title = "Sample rate",
            options = SampleRateOption.values().toList(),
            selectedOption = sampleRate,
            optionLabel = { it.displayName },
            onSelect = {
                settingsManager.setSampleRate(it)
                showSampleRateDialog = false
            },
            onDismiss = { showSampleRateDialog = false }
        )
    }

    if (showBitrateDialog) {
        SingleChoiceDialog(
            title = "Bitrate",
            options = BitrateOption.values().toList(),
            selectedOption = bitrate,
            optionLabel = { it.displayName },
            onSelect = {
                settingsManager.setBitrate(it)
                showBitrateDialog = false
            },
            onDismiss = { showBitrateDialog = false }
        )
    }

    if (showAudioSourceDialog) {
        SingleChoiceDialog(
            title = "Audio source",
            options = AudioSourceOption.values().toList(),
            selectedOption = audioSource,
            optionLabel = { "${it.displayName} • ${it.subtitle}" },
            onSelect = {
                settingsManager.setAudioSource(it)
                showAudioSourceDialog = false
            },
            onDismiss = { showAudioSourceDialog = false }
        )
    }

    if (showLanguageDialog) {
        SingleChoiceDialog(
            title = "Transcription language",
            options = TranscriptionLanguage.values().toList(),
            selectedOption = transcriptionLanguage,
            optionLabel = { it.displayName },
            onSelect = {
                settingsManager.setTranscriptionLanguage(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showSkipForwardDialog) {
        val options = listOf(5, 10, 15, 30, 60)
        SingleChoiceDialog(
            title = "Skip forward duration",
            options = options,
            selectedOption = skipForwardSec,
            optionLabel = { "$it seconds" },
            onSelect = {
                settingsManager.setSkipForwardSec(it)
                showSkipForwardDialog = false
            },
            onDismiss = { showSkipForwardDialog = false }
        )
    }

    if (showSkipBackwardDialog) {
        val options = listOf(5, 10, 15, 30)
        SingleChoiceDialog(
            title = "Skip backward duration",
            options = options,
            selectedOption = skipBackwardSec,
            optionLabel = { "$it seconds" },
            onSelect = {
                settingsManager.setSkipBackwardSec(it)
                showSkipBackwardDialog = false
            },
            onDismiss = { showSkipBackwardDialog = false }
        )
    }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = "Theme",
            options = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK),
            selectedOption = activeThemeMode,
            optionLabel = {
                when (it) {
                    ThemeMode.SYSTEM -> "System default"
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                }
            },
            onSelect = {
                settingsManager.setThemeMode(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showStorageLocationDialog) {
        val clipboardManager = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showStorageLocationDialog = false },
            title = { Text("Recording storage location", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    Text(
                        text = "Voice recordings are saved directly to your selected folder in shared Internal Storage using Android's Storage Access Framework, keeping your audio files fully user-accessible:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = storageStats.storagePath,
                            style = MaterialTheme.typography.bodySmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            showStorageLocationDialog = false
                            folderPickerLauncher.launch(null)
                        }
                    ) {
                        Text("Change Folder")
                    }
                    TextButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(storageStats.storagePath))
                            Toast.makeText(context, "Path copied to clipboard", Toast.LENGTH_SHORT).show()
                            showStorageLocationDialog = false
                        }
                    ) {
                        Text("Copy Path")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageLocationDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showClearCacheConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheConfirmDialog = false },
            shape = RoundedCornerShape(32.dp),
            title = { Text("Clear temporary files?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = "This will remove cached waveform previews and temporary audio buffers (${storageStats.formatTempSize()}). Your saved voice recordings will NOT be deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showClearCacheConfirmDialog = false
                        coroutineScope.launch {
                            val freed = settingsManager.clearTemporaryFiles()
                            val msg = if (freed > 0) {
                                val mb = freed / (1024.0 * 1024.0)
                                "Cleared %.2f MB of temporary files".format(mb)
                            } else {
                                "Temporary cache is already clean"
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheConfirmDialog = false }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, bottom = 10.dp, top = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSegmentedContrastRow(
    index: Int,
    count: Int,
    selectedLevel: ContrastLevel,
    onSelect: (ContrastLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    val description = when (selectedLevel) {
        ContrastLevel.DEFAULT -> "Balanced colors and surfaces"
        ContrastLevel.MEDIUM -> "Stronger text and outlines"
        ContrastLevel.HIGH -> "Maximum readability and separation"
    }
    SegmentedListItem(
        onClick = {},
        shapes = expressiveGroupShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Contrast",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val levels = ContrastLevel.entries
                    levels.forEachIndexed { levelIdx, level ->
                        ExpressiveConnectedSegment(
                            label = level.label,
                            isSelected = selectedLevel == level,
                            isFirst = levelIdx == 0,
                            isLast = levelIdx == levels.lastIndex,
                            onClick = { onSelect(level) },
                            horizontalPadding = 8.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("contrast_option_${level.name.lowercase()}")
                        )
                    }
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("setting_contrast_level")
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSegmentedLicenseRow(
    index: Int,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectsSpring = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    SegmentedListItem(
        onClick = onToggle,
        shapes = expressiveGroupShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        trailingContent = {
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse license text" else "Expand license text",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Font licenses",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Google Sans Flex & Roboto Flex (SIL OFL 1.1)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(effectsSpring) + expandVertically(spatialSpring),
                    exit = fadeOut(effectsSpring) + shrinkVertically(spatialSpring)
                ) {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        Text(
                            text = "This application bundles Google Sans Flex (with Roboto Flex as fallback). Both typefaces are licensed under the SIL Open Font License, Version 1.1.\n\n" +
                                "Permission is hereby granted, free of charge, to any person obtaining a copy of the Font Software, to use, study, copy, merge, embed, modify, redistribute, and sell modified and unmodified copies of the Font Software, subject to the conditions in the SIL Open Font License 1.1 (https://openfontlicense.org).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("setting_font_licenses")
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSegmentedPreferenceRow(
    index: Int,
    count: Int,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = expressiveGroupShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSegmentedSwitchRow(
    index: Int,
    count: Int,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    SegmentedListItem(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(!checked)
        },
        shapes = expressiveGroupShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    checkedIconColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                    uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
                ),
                modifier = Modifier.testTag(testTag)
            )
        },
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        modifier = modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun expressiveGroupShapes(index: Int, count: Int) = ListItemDefaults.shapes(
    shape = RoundedCornerShape(
        topStart = if (index == 0 || count == 1) 28.dp else 4.dp,
        topEnd = if (index == 0 || count == 1) 28.dp else 4.dp,
        bottomStart = if (index == count - 1 || count == 1) 28.dp else 4.dp,
        bottomEnd = if (index == count - 1 || count == 1) 28.dp else 4.dp
    ),
    selectedShape = RoundedCornerShape(28.dp),
    pressedShape = RoundedCornerShape(14.dp)
)

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLargeEmphasized) },
        text = {
            Column {
                options.forEach { option ->
                    val isSelected = option == selectedOption
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelect(option) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(option) },
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = optionLabel(option),
                            style = if (isSelected) {
                                MaterialTheme.typography.bodyLargeEmphasized
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
