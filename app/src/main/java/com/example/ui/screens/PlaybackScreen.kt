package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.data.model.RecordingEntity
import com.example.data.model.TranscriptSegment
import com.example.transcription.TranscriptionStage
import com.example.transcription.TranscriptionState
import com.example.ui.RecordingShareHelper
import com.example.ui.components.PlaybackWaveform
import com.example.ui.components.formatDuration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlaybackScreen(
    recording: RecordingEntity,
    playerState: PlayerState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onPausePlayback: () -> Unit = {},
    onSeek: (Long) -> Unit,
    onReplay10: () -> Unit,
    onForward30: () -> Unit,
    onSpeedCycle: () -> Unit,
    onSetSpeed: (Float) -> Unit = {},
    onToggleFavorite: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onUpdateTag: (String) -> Unit,
    onDelete: () -> Unit,
    onSegmentClick: (TranscriptSegment) -> Unit,
    transcriptionState: TranscriptionState = TranscriptionState.Idle,
    onTranscribe: () -> Unit = {},
    configuredLanguageDisplayName: String = "System Default",
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(recording.title) { mutableStateOf(recording.title) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var shareMenuExpanded by remember { mutableStateOf(false) }
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var transcriptSearchQuery by remember { mutableStateOf("") }

    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM d, yyyy • h:mm a", Locale.getDefault()) }
    val fullDateStr = remember(recording.createdAt) { dateFormat.format(Date(recording.createdAt)) }

    val segments = remember(recording.transcriptJson) {
        recording.getTranscriptSegments().filter { it.text.isNotBlank() }
    }
    val filteredSegments = remember(segments, transcriptSearchQuery) {
        if (transcriptSearchQuery.isBlank()) segments
        else segments.filter { it.text.contains(transcriptSearchQuery, ignoreCase = true) }
    }
    val recordingAmplitudes = remember(recording.id, recording.amplitudesJson) {
        recording.getAmplitudes()
    }
    val availableSpeeds = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f) }

    val isForThisRecording = playerState.currentRecordingId == recording.id
    val effectivePositionMs = if (isForThisRecording) playerState.currentPositionMs else 0L
    val effectiveDurationMs = if (isForThisRecording && playerState.totalDurationMs > 0L) {
        playerState.totalDurationMs
    } else {
        recording.durationMs
    }
    val effectiveIsPlaying = isForThisRecording && playerState.isPlaying
    val playbackProgress = if (effectiveDurationMs > 0L) {
        (effectivePositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val waveAmplitude by animateFloatAsState(
        targetValue = if (effectiveIsPlaying) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "waveAmplitude"
    )

    DisposableEffect(Unit) {
        onDispose {
            onPausePlayback()
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename recording", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_title_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRenameDialog = false
                        onUpdateTitle(renameText)
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("confirm_rename_button")
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete recording?", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text("Are you sure you want to permanently delete \"${recording.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDelete()
                    },
                    modifier = Modifier.testTag("confirm_delete_playback_button")
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val screenBoundsModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "recording_container_${recording.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ ->
                    tween(durationMillis = 350, easing = FastOutSlowInEasing)
                }
            )
        }
    } else Modifier

    Surface(
        modifier = modifier
            .fillMaxSize()
            .then(screenBoundsModifier)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top Bar: Back & Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onPausePlayback()
                        onBack()
                    },
                    modifier = Modifier.testTag("playback_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("playback_star_button")
                    ) {
                        Icon(
                            imageVector = if (recording.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (recording.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        IconButton(
                            onClick = {
                                onPausePlayback()
                                shareMenuExpanded = true
                            },
                            modifier = Modifier.testTag("playback_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = shareMenuExpanded,
                            onDismissRequest = { shareMenuExpanded = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Share audio") },
                                onClick = {
                                    shareMenuExpanded = false
                                    RecordingShareHelper.shareAudio(context, recording)
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("playback_share_audio_option")
                            )
                            DropdownMenuItem(
                                text = { Text("Share transcript") },
                                onClick = {
                                    shareMenuExpanded = false
                                    RecordingShareHelper.shareTranscript(context, recording)
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("playback_share_transcript_option")
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onPausePlayback()
                            showDeleteConfirmDialog = true
                        },
                        modifier = Modifier.testTag("playback_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Title & Timestamp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable {
                        onPausePlayback()
                        showRenameDialog = true
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = recording.title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Rename",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = fullDateStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = recording.tag,
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Connected Button Group: Audio vs Transcript
            val tabColors = ToggleButtonDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToggleButton(
                    checked = selectedTab == 0,
                    onCheckedChange = {
                        if (it) {
                            onPausePlayback()
                            onTabSelected(0)
                        }
                    },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = tabColors,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .semantics { role = Role.RadioButton }
                        .testTag("playback_tab_audio")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Audio",
                        style = MaterialTheme.typography.labelLargeEmphasized
                    )
                }

                ToggleButton(
                    checked = selectedTab == 1,
                    onCheckedChange = {
                        if (it) {
                            onPausePlayback()
                            onTabSelected(1)
                        }
                    },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = tabColors,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .semantics { role = Role.RadioButton }
                        .testTag("playback_tab_transcript")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Transcript",
                        style = MaterialTheme.typography.labelLargeEmphasized
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Seekable Waveform Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            PlaybackWaveform(
                                amplitudes = recordingAmplitudes,
                                currentPositionMs = effectivePositionMs,
                                totalDurationMs = effectiveDurationMs,
                                onSeek = onSeek,
                                isPlaying = effectiveIsPlaying,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .testTag("playback_waveform")
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Material 3 Expressive Wavy Progress Indicator
                        LinearWavyProgressIndicator(
                            progress = { playbackProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            amplitude = { waveAmplitude }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Duration indicators
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatDuration(effectivePositionMs),
                                style = MaterialTheme.typography.bodyMediumEmphasized.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Text(
                                text = formatDuration(effectiveDurationMs),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Transcript Tab: On-device ML Kit Speech Recognition Transcripts
                    Column(modifier = Modifier.fillMaxSize()) {
                        when (transcriptionState) {
                            is TranscriptionState.Transcribing -> {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(48.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 4.dp
                                        )
                                        Spacer(modifier = Modifier.height(20.dp))
                                        Text(
                                            text = "Transcribing…",
                                            style = MaterialTheme.typography.titleMediumEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        val stageLabel = when (transcriptionState.stage) {
                                            TranscriptionStage.PREPARING_AUDIO -> "Preparing audio format locally…"
                                            TranscriptionStage.CHECKING_MODEL -> "Checking on-device speech model…"
                                            TranscriptionStage.DOWNLOADING_MODEL -> "Downloading speech model…"
                                            TranscriptionStage.RECOGNIZING -> "Processing speech recognition on device…"
                                            TranscriptionStage.FINALIZING -> "Finalizing transcript…"
                                        }
                                        Text(
                                            text = stageLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        if (transcriptionState.progress > 0f) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            LinearWavyProgressIndicator(
                                                progress = { transcriptionState.progress },
                                                modifier = Modifier.fillMaxWidth(0.8f),
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                amplitude = { 1f },
                                                wavelength = WavyProgressIndicatorDefaults.LinearDeterminateWavelength
                                            )
                                        }
                                        if (transcriptionState.partialText.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(20.dp))
                                            Surface(
                                                shape = MaterialTheme.shapes.large,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(16.dp)) {
                                                    Text(
                                                        text = "LIVE SPEECH",
                                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = transcriptionState.partialText,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            is TranscriptionState.Error -> {
                                Surface(
                                    modifier = Modifier.fillMaxSize(),
                                    shape = MaterialTheme.shapes.extraLarge,
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No transcript available",
                                            style = MaterialTheme.typography.titleMediumEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = transcriptionState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(0.9f)
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Button(
                                            onClick = onTranscribe,
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("retry_transcription_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Retry transcription")
                                        }
                                    }
                                }
                            }
                            else -> {
                                if (segments.isEmpty()) {
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Text(
                                                text = "No transcript available",
                                                style = MaterialTheme.typography.titleMediumEmphasized,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Transcribe this audio locally using on-device speech recognition.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth(0.85f)
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "Language: $configuredLanguageDisplayName",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Spacer(modifier = Modifier.height(24.dp))
                                            Button(
                                                onClick = onTranscribe,
                                                shapes = ButtonDefaults.shapes(),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("start_transcription_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AutoAwesome,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Transcribe audio")
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = transcriptSearchQuery,
                                            onValueChange = { transcriptSearchQuery = it },
                                            placeholder = { Text("Search transcript...") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Search,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            shape = CircleShape,
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = Color.Transparent
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("transcript_search_input")
                                        )

                                        Spacer(modifier = Modifier.width(4.dp))

                                        IconButton(
                                            onClick = {
                                                onPausePlayback()
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("Transcript", recording.getFullTranscriptText())
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "Transcript copied to clipboard", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.testTag("copy_transcript_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy Transcript",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                onPausePlayback()
                                                RecordingShareHelper.shareTranscript(context, recording)
                                            },
                                            modifier = Modifier.testTag("share_transcript_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Share,
                                                contentDescription = "Share Transcript",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        LazyColumn(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp)
                                        ) {
                                            if (filteredSegments.isEmpty()) {
                                                item {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 40.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = if (transcriptSearchQuery.isBlank())
                                                                "No transcript available for this recording."
                                                            else "No matches found in transcript.",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                }
                                            }

                                            items(
                                                items = filteredSegments,
                                                key = { it.startMs },
                                                contentType = { "transcript_segment" }
                                            ) { segment ->
                                                val isActive = effectivePositionMs >= segment.startMs &&
                                                    effectivePositionMs <= segment.endMs

                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(MaterialTheme.shapes.medium)
                                                        .clickable { onSegmentClick(segment) }
                                                        .background(
                                                            if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                            else Color.Transparent
                                                        )
                                                        .padding(10.dp)
                                                        .testTag("transcript_segment_${segment.startMs}")
                                                ) {
                                                    Text(
                                                        text = formatDuration(segment.startMs),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = if (isActive) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    Text(
                                                        text = segment.text,
                                                        style = if (isActive) {
                                                            MaterialTheme.typography.bodyMediumEmphasized
                                                        } else {
                                                            MaterialTheme.typography.bodyMedium
                                                        },
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Speed selector pill centered above transport button group
            val currentSpeedText = if (playerState.speed % 1f == 0f) {
                "${playerState.speed.toInt()}x"
            } else {
                "${playerState.speed}x"
            }
            Box(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onPausePlayback()
                            speedMenuExpanded = true
                        }
                        .testTag("playback_speed_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = currentSpeedText,
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                DropdownMenu(
                    expanded = speedMenuExpanded,
                    onDismissRequest = { speedMenuExpanded = false },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    availableSpeeds.forEach { speedVal ->
                        val label = if (speedVal % 1f == 0f) "${speedVal.toInt()}x" else "${speedVal}x"
                        val isSelected = abs(playerState.speed - speedVal) < 0.05f
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = label,
                                    style = if (isSelected) {
                                        MaterialTheme.typography.bodyLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                speedMenuExpanded = false
                                onSetSpeed(speedVal)
                            },
                            trailingIcon = if (isSelected) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            modifier = Modifier.testTag("speed_option_$label")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Expressive ButtonGroup for Rewind, Play/Pause, Forward
            val playCorner by animateDpAsState(
                targetValue = if (effectiveIsPlaying) 22.dp else 40.dp,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "playbackPlayCorner"
            )
            val replayInteraction = remember { MutableInteractionSource() }
            val playInteraction = remember { MutableInteractionSource() }
            val forwardInteraction = remember { MutableInteractionSource() }

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
            ) {
                customItem(
                    buttonGroupContent = {
                        FilledTonalIconButton(
                            onClick = onReplay10,
                            interactionSource = replayInteraction,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .animateWidth(replayInteraction)
                                .size(width = 72.dp, height = 64.dp)
                                .testTag("replay_10_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Replay10,
                                contentDescription = "Replay 10 seconds",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text("Replay 10s") },
                            onClick = {
                                onReplay10()
                                state.dismiss()
                            }
                        )
                    }
                )

                customItem(
                    buttonGroupContent = {
                        Surface(
                            onClick = onPlayPause,
                            interactionSource = playInteraction,
                            shape = RoundedCornerShape(playCorner),
                            color = if (effectiveIsPlaying) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (effectiveIsPlaying) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                            modifier = Modifier
                                .animateWidth(playInteraction)
                                .size(width = 104.dp, height = 76.dp)
                                .testTag("main_play_pause_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (effectiveIsPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (effectiveIsPlaying) "Pause" else "Play",
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(if (effectiveIsPlaying) "Pause" else "Play") },
                            onClick = {
                                onPlayPause()
                                state.dismiss()
                            }
                        )
                    }
                )

                customItem(
                    buttonGroupContent = {
                        FilledTonalIconButton(
                            onClick = onForward30,
                            interactionSource = forwardInteraction,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .animateWidth(forwardInteraction)
                                .size(width = 72.dp, height = 64.dp)
                                .testTag("forward_30_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forward30,
                                contentDescription = "Forward 30 seconds",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text("Forward 30s") },
                            onClick = {
                                onForward30()
                                state.dismiss()
                            }
                        )
                    }
                )
            }
        }
    }
}
