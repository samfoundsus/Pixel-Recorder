package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.ActiveRecordingState
import com.example.audio.AudioRecorderManager
import com.example.ui.components.LiveRecordingWaveform
import com.example.ui.components.RealtimeAudioWaveform
import com.example.ui.components.formatDuration
import com.example.ui.components.formatTimer
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecordScreen(
    recordingState: ActiveRecordingState,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    onSave: (customTitle: String?) -> Unit,
    modifier: Modifier = Modifier,
    recordingManager: AudioRecorderManager? = null,
    amplitudeFlow: Flow<List<Float>>? = null,
    onPausePlayback: () -> Unit = {}
) {
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var showSaveNamingDialog by remember { mutableStateOf(false) }
    var customTitleInput by remember { mutableStateOf("") }
    var wasRecordingBeforeDialog by remember { mutableStateOf(false) }

    val onDismissOrCancelDialog = {
        if (wasRecordingBeforeDialog) {
            onResume()
        }
        wasRecordingBeforeDialog = false
    }

    BackHandler(enabled = true) {
        if (showSaveNamingDialog) {
            showSaveNamingDialog = false
            onDismissOrCancelDialog()
        } else if (showDiscardConfirmDialog) {
            showDiscardConfirmDialog = false
            onDismissOrCancelDialog()
        } else {
            onPausePlayback()
            val wasRecording = recordingState.isRecording && !recordingState.isPaused
            wasRecordingBeforeDialog = wasRecording
            if (wasRecording) {
                onPause()
            }
            showDiscardConfirmDialog = true
        }
    }

    val dotAlpha = if (!recordingState.isPaused) {
        val infiniteTransition = rememberInfiniteTransition(label = "recDot")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 0.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotAlpha"
        )
        alpha
    } else 1.0f

    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showDiscardConfirmDialog = false
                onDismissOrCancelDialog()
            },
            title = { Text("Discard recording?", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = { Text("This recording and its live transcript will not be saved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmDialog = false
                        wasRecordingBeforeDialog = false
                        onDiscard()
                    },
                    modifier = Modifier.testTag("confirm_discard_button")
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirmDialog = false
                        onDismissOrCancelDialog()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSaveNamingDialog) {
        AlertDialog(
            onDismissRequest = {
                showSaveNamingDialog = false
                onDismissOrCancelDialog()
            },
            title = { Text("Save recording", style = MaterialTheme.typography.titleLargeEmphasized) },
            text = {
                Column {
                    Text(
                        "Enter a title or leave blank for automatic timestamp:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = customTitleInput,
                        onValueChange = { customTitleInput = it },
                        placeholder = { Text("e.g. Brainstorming session") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveNamingDialog = false
                        wasRecordingBeforeDialog = false
                        onSave(customTitleInput.ifBlank { null })
                    },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("confirm_save_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSaveNamingDialog = false
                        onDismissOrCancelDialog()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Top Status Bar: Status Pill & Mic Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (recordingState.isPaused) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (recordingState.isPaused) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.primary.copy(alpha = dotAlpha)
                                )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (recordingState.isPaused) "PAUSED" else "RECORDING",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = if (recordingState.isPaused) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Standard • 44.1 kHz",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Large Emphasized Timer (steps down when >= 1 hour so HH:MM:SS stays single-line)
            val timerText = formatTimer(recordingState.durationMs)
            val timerStyle = if (recordingState.durationMs >= 3_600_000L) {
                MaterialTheme.typography.displayMediumEmphasized
            } else {
                MaterialTheme.typography.displayLargeEmphasized
            }
            Text(
                text = timerText,
                style = timerStyle.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(24.dp))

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
                    onCheckedChange = { if (it) onTabSelected(0) },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    colors = tabColors,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .semantics { role = Role.RadioButton }
                        .testTag("record_tab_audio")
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
                    onCheckedChange = { if (it) onTabSelected(1) },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    colors = tabColors,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .semantics { role = Role.RadioButton }
                        .testTag("record_tab_transcript")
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

            Spacer(modifier = Modifier.height(24.dp))

            // Center Content: Thick Rounded Waveform vs Live Transcript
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
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(232.dp),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            when {
                                recordingManager != null -> {
                                    RealtimeAudioWaveform(
                                        recordingManager = recordingManager,
                                        isPaused = recordingState.isPaused,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp, vertical = 18.dp)
                                    )
                                }
                                amplitudeFlow != null -> {
                                    RealtimeAudioWaveform(
                                        amplitudeFlow = amplitudeFlow,
                                        isPaused = recordingState.isPaused,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp, vertical = 18.dp)
                                    )
                                }
                                else -> {
                                    LiveRecordingWaveform(
                                        amplitudes = recordingState.amplitudes,
                                        isPaused = recordingState.isPaused,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp, vertical = 18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Mic Level / dB Indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (recordingState.isPaused) "Recording paused"
                                else "Sound level: ${recordingState.currentDb.toInt()} dB",
                                style = MaterialTheme.typography.bodyMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!recordingState.isPaused) {
                                val meterProgress = ((recordingState.currentDb - 30f) / 50f).coerceIn(0.1f, 1f)
                                Surface(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(8.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(fraction = meterProgress)
                                            .background(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                                        MaterialTheme.colorScheme.primary
                                                    )
                                                ),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val listState = rememberLazyListState()

                    LaunchedEffect(recordingState.segments.size, recordingState.liveTranscript) {
                        if (recordingState.segments.isNotEmpty()) {
                            listState.animateScrollToItem(recordingState.segments.lastIndex)
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp)
                        ) {
                            if (recordingState.segments.isEmpty() && recordingState.liveTranscript.isBlank()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No transcript available\nOn-device transcription runs after saving.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            items(
                                items = recordingState.segments,
                                key = { it.startMs },
                                contentType = { "live_segment" }
                            ) { segment ->
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = formatDuration(segment.startMs),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = segment.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (recordingState.liveTranscript.isNotBlank()) {
                                item {
                                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = "Live Transcription",
                                            style = MaterialTheme.typography.labelSmallEmphasized,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = recordingState.liveTranscript,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontStyle = FontStyle.Italic
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom Actions Bar: Discard, Morphing Pause/Resume, Large Save
            val pauseButtonCorner by animateDpAsState(
                targetValue = if (recordingState.isPaused) 40.dp else 24.dp,
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                label = "pauseResumeCorner"
            )
            val pauseButtonShape = RoundedCornerShape(pauseButtonCorner)
            val pauseButtonColor = if (recordingState.isPaused) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
            val pauseIconTint = if (recordingState.isPaused) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Discard Button
                FilledTonalIconButton(
                    onClick = {
                        onPausePlayback()
                        val wasRecording = recordingState.isRecording && !recordingState.isPaused
                        wasRecordingBeforeDialog = wasRecording
                        if (wasRecording) {
                            onPause()
                        }
                        showDiscardConfirmDialog = true
                    },
                    shapes = IconButtonDefaults.shapes(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("discard_recording_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Discard Recording",
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Morphing Pause / Resume Button (Circle when paused <-> Rounded Square when recording)
                Surface(
                    shape = pauseButtonShape,
                    color = pauseButtonColor,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(pauseButtonShape)
                        .clickable {
                            if (recordingState.isPaused) onResume() else onPause()
                        }
                        .testTag("pause_resume_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (recordingState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (recordingState.isPaused) "Resume" else "Pause",
                            tint = pauseIconTint,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                // Large Save Button
                Button(
                    onClick = {
                        onPausePlayback()
                        val wasRecording = recordingState.isRecording && !recordingState.isPaused
                        wasRecordingBeforeDialog = wasRecording
                        if (wasRecording) {
                            onPause()
                        }
                        showSaveNamingDialog = true
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(64.dp)
                        .testTag("save_recording_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                }
            }
        }
    }
}
