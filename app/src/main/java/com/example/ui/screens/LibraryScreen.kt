package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.PlayerState
import com.example.data.model.RecordingEntity
import com.example.ui.RecordingShareHelper
import com.example.ui.components.ExpressiveConnectedSegment
import com.example.ui.components.PixelRecordFab
import com.example.ui.components.RecordingCard

@OptIn(
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun LibraryScreen(
    recordings: List<RecordingEntity>,
    playingRecordingId: Long? = null,
    playerState: PlayerState? = null,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedTag: String,
    onTagSelect: (String) -> Unit,
    availableTags: List<String>,
    isStorageConfigured: Boolean,
    onStorageFolderSelected: (Uri) -> Unit,
    onRecordClick: () -> Unit,
    onCardClick: (RecordingEntity) -> Unit,
    onPlayPause: (RecordingEntity) -> Unit,
    onPausePlayback: () -> Unit = {},
    onToggleFavorite: (RecordingEntity) -> Unit,
    onRename: (recordingId: Long, newTitle: String) -> Unit,
    onTagChange: (recordingId: Long, newTag: String) -> Unit,
    onDelete: (recordingId: Long) -> Unit,
    onBulkDelete: (recordingIds: Set<Long>) -> Unit = { ids -> ids.forEach { onDelete(it) } },
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }
    var bulkShareMenuExpanded by remember { mutableStateOf(false) }

    BackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
        isSelectionMode = false
    }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showPermissionRationale by remember { mutableStateOf(false) }
    var showStoragePromptDialog by remember { mutableStateOf(false) }

    val storageFolderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            onStorageFolderSelected(uri)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasMicPermission = isGranted
        if (!isGranted) {
            showPermissionRationale = true
        }
    }

    val handleRecordTrigger: () -> Unit = {
        onPausePlayback()
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = isGranted
        if (!isGranted) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (!isStorageConfigured) {
            showStoragePromptDialog = true
        } else {
            onRecordClick()
        }
    }

    var renameTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var renameInputText by remember { mutableStateOf("") }
    var tagTarget by remember { mutableStateOf<RecordingEntity?>(null) }
    var selectedTagOption by remember { mutableStateOf("Notes") }
    var deleteTarget by remember { mutableStateOf<RecordingEntity?>(null) }

    val voiceNoteCountLabel = if (recordings.size == 1) "1 voice note" else "${recordings.size} voice notes"

    if (showStoragePromptDialog) {
        AlertDialog(
            onDismissRequest = { showStoragePromptDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Select recording folder",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Recorder saves all voice recordings directly to a folder in your device's shared Internal Storage (such as Documents or Recordings) so your audio files are always user-accessible and easy to manage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showStoragePromptDialog = false
                        storageFolderPickerLauncher.launch(null)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("choose_storage_folder_button")
                ) {
                    Text("Choose folder", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStoragePromptDialog = false }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Microphone permission required", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Recorder needs microphone access to capture clear audio and transcribe recordings. You can enable this permission here or in device Settings.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showPermissionRationale = false
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("grant_permission_confirm_button")
                ) {
                    Text("Grant permission", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showPermissionRationale = false
                            try {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }
                    ) {
                        Text("App settings", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(onClick = { showPermissionRationale = false }) {
                        Text("Not now", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Rename recording", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = renameInputText,
                    onValueChange = { renameInputText = it },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_rename_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (renameInputText.isNotBlank()) {
                            onRename(target.id, renameInputText)
                        }
                        renameTarget = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_library_rename")
                ) {
                    Text("Rename", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    tagTarget?.let { target ->
        val tags = listOf("Notes", "Meetings", "Ideas", "Interviews", "Lectures")
        AlertDialog(
            onDismissRequest = { tagTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Select category", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    tags.forEach { tagOption ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTagOption = tagOption
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            RadioButton(
                                selected = selectedTagOption == tagOption,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTagOption = tagOption
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = tagOption, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTagChange(target.id, selectedTagOption)
                        tagTarget = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Apply", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { tagTarget = null }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete recording?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("Delete \"${target.title}\"? This cannot be undone.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDelete(target.id)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    if (showBulkDeleteDialog) {
        val count = selectedIds.size
        AlertDialog(
            onDismissRequest = { showBulkDeleteDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete $count ${if (count == 1) "recording" else "recordings"}?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("Delete $count selected ${if (count == 1) "recording" else "recordings"}? This cannot be undone.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBulkDelete(selectedIds)
                        selectedIds = emptySet()
                        isSelectionMode = false
                        showBulkDeleteDialog = false
                    },
                    modifier = Modifier.testTag("confirm_bulk_delete_button")
                ) {
                    Text("Delete", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteDialog = false }) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.testTag("selection_count_text")
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                selectedIds = emptySet()
                                isSelectionMode = false
                            },
                            modifier = Modifier.testTag("cancel_selection_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel selection"
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                selectedIds = if (selectedIds.size == recordings.size && recordings.isNotEmpty()) {
                                    emptySet()
                                } else {
                                    recordings.map { it.id }.toSet()
                                }
                            },
                            modifier = Modifier.testTag("select_all_button")
                        ) {
                            Text(
                                text = if (selectedIds.size == recordings.size && recordings.isNotEmpty()) "Deselect all" else "Select all",
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }

                        Box {
                            IconButton(
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        onPausePlayback()
                                        bulkShareMenuExpanded = true
                                    }
                                },
                                enabled = selectedIds.isNotEmpty(),
                                modifier = Modifier.testTag("bulk_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share selected"
                                )
                            }

                            DropdownMenu(
                                expanded = bulkShareMenuExpanded,
                                onDismissRequest = { bulkShareMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share selected audio") },
                                    onClick = {
                                        bulkShareMenuExpanded = false
                                        val selectedRecs = recordings.filter { it.id in selectedIds }
                                        RecordingShareHelper.shareMultipleAudio(context, selectedRecs)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    modifier = Modifier.testTag("bulk_share_audio_button")
                                )
                                DropdownMenuItem(
                                    text = { Text("Share selected transcripts") },
                                    onClick = {
                                        bulkShareMenuExpanded = false
                                        val selectedRecs = recordings.filter { it.id in selectedIds }
                                        RecordingShareHelper.shareMultipleTranscripts(context, selectedRecs)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    modifier = Modifier.testTag("bulk_share_transcript_button")
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    onPausePlayback()
                                    showBulkDeleteDialog = true
                                }
                            },
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier.testTag("bulk_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Delete selected",
                                tint = if (selectedIds.isNotEmpty()) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            } else {
                LargeFlexibleTopAppBar(
                    title = {
                        Text(
                            text = "Recorder",
                            style = MaterialTheme.typography.headlineLargeEmphasized
                        )
                    },
                    subtitle = {
                        Text(
                            text = voiceNoteCountLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                onPausePlayback()
                                onSettingsClick()
                            },
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(
                    top = 4.dp,
                    bottom = if (isSelectionMode) 32.dp else 120.dp
                )
            ) {
                if (!isSelectionMode) {
                    item(key = "search_and_filters") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            // Full-width search bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = "Search recordings",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                trailingIcon = {
                                    AnimatedVisibility(
                                        visible = searchQuery.isNotEmpty(),
                                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                            scaleIn(initialScale = 0.8f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()),
                                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                            scaleOut(targetScale = 0.8f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
                                    ) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Clear",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    cursorColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("library_search_input")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Connected category toggle group with Dayfall-style spring morphing
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                availableTags.forEachIndexed { index, tag ->
                                    ExpressiveConnectedSegment(
                                        label = tag,
                                        isSelected = selectedTag == tag,
                                        isFirst = index == 0,
                                        isLast = index == availableTags.lastIndex,
                                        horizontalPadding = 16.dp,
                                        unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        onClick = { onTagSelect(tag) },
                                        modifier = Modifier.testTag("tag_chip_$tag")
                                    )
                                }
                            }
                        }
                    }
                }

                if (!hasMicPermission && !isSelectionMode) {
                    item(key = "mic_permission_banner") {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("mic_permission_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Microphone access needed",
                                        style = MaterialTheme.typography.titleSmallEmphasized,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Enable to record memos and transcribe speech.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("enable_microphone_button")
                                ) {
                                    Text(
                                        text = "Enable",
                                        style = MaterialTheme.typography.labelLargeEmphasized
                                    )
                                }
                            }
                        }
                    }
                }

                if (recordings.isEmpty()) {
                    item(key = "empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 64.dp, start = 16.dp, end = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (searchQuery.isNotEmpty()) Icons.Default.Search else Icons.Default.Mic,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = if (searchQuery.isNotEmpty()) {
                                        "No recordings match \"$searchQuery\""
                                    } else {
                                        "Your recordings will appear here"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (searchQuery.isNotEmpty()) {
                                            onSearchQueryChange("")
                                        } else {
                                            handleRecordTrigger()
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("empty_state_action_button")
                                ) {
                                    Text(
                                        text = if (searchQuery.isNotEmpty()) "Clear search" else "Start recording",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = recordings,
                        key = { _, rec -> rec.id },
                        contentType = { _, _ -> "recording_card" }
                    ) { index, recording ->
                        val isCurrentPlaying = playingRecordingId?.let { it == recording.id }
                            ?: (playerState?.currentRecordingId == recording.id && playerState.isPlaying)
                        val isSelected = recording.id in selectedIds
                        RecordingCard(
                            recording = recording,
                            isPlaying = isCurrentPlaying,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            itemIndex = index,
                            itemCount = recordings.size,
                            modifier = Modifier.animateItem(
                                fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                                placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                fadeOutSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                            ),
                            onCardClick = {
                                if (isSelectionMode) {
                                    selectedIds = if (isSelected) {
                                        selectedIds - recording.id
                                    } else {
                                        selectedIds + recording.id
                                    }
                                } else {
                                    onCardClick(recording)
                                }
                            },
                            onCardLongClick = {
                                onPausePlayback()
                                if (!isSelectionMode) {
                                    isSelectionMode = true
                                    selectedIds = setOf(recording.id)
                                } else {
                                    selectedIds = if (isSelected) {
                                        selectedIds - recording.id
                                    } else {
                                        selectedIds + recording.id
                                    }
                                }
                            },
                            onPlayPauseClick = { onPlayPause(recording) },
                            onPausePlayback = onPausePlayback,
                            onToggleFavorite = { onToggleFavorite(recording) },
                            onRename = {
                                onPausePlayback()
                                renameTarget = recording
                                renameInputText = recording.title
                            },
                            onTagChange = {
                                onPausePlayback()
                                tagTarget = recording
                                selectedTagOption = recording.tag
                            },
                            onShareAudio = {
                                onPausePlayback()
                                RecordingShareHelper.shareAudio(context, recording)
                            },
                            onShareTranscript = {
                                onPausePlayback()
                                RecordingShareHelper.shareTranscript(context, recording)
                            },
                            onDelete = {
                                onPausePlayback()
                                deleteTarget = recording
                            },
                            searchHighlight = searchQuery,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    }
                }
            }

            if (!isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                ) {
                    PixelRecordFab(
                        onClick = { handleRecordTrigger() }
                    )
                }
            }
        }
    }
}
