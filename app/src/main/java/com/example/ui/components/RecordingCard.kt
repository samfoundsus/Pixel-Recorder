package com.example.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RecordingEntity
import com.example.ui.theme.LocalAnimationsEnabled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun RecordingCard(
    recording: RecordingEntity,
    isPlaying: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    itemIndex: Int = 0,
    itemCount: Int = 1,
    onCardClick: () -> Unit,
    onCardLongClick: (() -> Unit)? = null,
    onPlayPauseClick: () -> Unit,
    onPausePlayback: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onTagChange: () -> Unit,
    onShareAudio: () -> Unit,
    onShareTranscript: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    searchHighlight: String = "",
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val animationsEnabled = LocalAnimationsEnabled.current
    val playInteraction = remember { MutableInteractionSource() }
    val isPlayPressed by playInteraction.collectIsPressedAsState()

    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val dateStr = remember(recording.createdAt) { dateFormat.format(Date(recording.createdAt)) }
    val durationStr = remember(recording.durationMs) { formatDuration(recording.durationMs) }
    val transcriptSnippet = remember(recording.transcriptJson) {
        val text = recording.getFullTranscriptText()
        if (text.isNotBlank()) text else "No transcript available"
    }
    val amplitudes = remember(recording.id, recording.amplitudesJson) {
        recording.getAmplitudes()
    }

    val cardInteraction = remember { MutableInteractionSource() }
    val isCardPressed by cardInteraction.collectIsPressedAsState()

    val playButtonCorner by animateDpAsState(
        targetValue = when {
            isPlayPressed -> 10.dp
            isPlaying && !isSelectionMode -> 14.dp
            else -> 28.dp
        },
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "inlinePlayShape"
    )
    val playButtonScale by animateFloatAsState(
        targetValue = if (isPlayPressed) 0.90f else 1f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "inlinePlayScale"
    )
    val playButtonShape = RoundedCornerShape(playButtonCorner)

    val outerCornerTarget = when {
        isCardPressed -> 14.dp
        isSelected -> 30.dp
        else -> 28.dp
    }
    val innerCornerTarget = when {
        isCardPressed -> 12.dp
        isSelected -> 22.dp
        else -> 4.dp
    }
    val outerCorner by animateDpAsState(
        targetValue = outerCornerTarget,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "cardOuterCorner"
    )
    val innerCorner by animateDpAsState(
        targetValue = innerCornerTarget,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "cardInnerCorner"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (isCardPressed) 0.975f else 1f,
        animationSpec = if (animationsEnabled) MaterialTheme.motionScheme.fastSpatialSpec() else snap(),
        label = "cardScale"
    )
    val topCorner = if (itemIndex == 0 || itemCount == 1) outerCorner else innerCorner
    val bottomCorner = if (itemIndex == itemCount - 1 || itemCount == 1) outerCorner else innerCorner
    val cardShape = RoundedCornerShape(
        topStart = topCorner,
        topEnd = topCorner,
        bottomStart = bottomCorner,
        bottomEnd = bottomCorner
    )
    val cardShapes = ListItemDefaults.shapes(
        shape = cardShape,
        selectedShape = cardShape,
        pressedShape = RoundedCornerShape(14.dp)
    )

    val sharedBoundsSpring = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.geometry.Rect>()
    val cardBoundsModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "recording_container_${recording.id}"),
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = { _, _ -> sharedBoundsSpring }
            )
        }
    } else Modifier

    val colors = ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        supportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedSupportingContentColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    SegmentedListItem(
        selected = isSelected,
        interactionSource = cardInteraction,
        onClick = { onCardClick() },
        onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onPausePlayback()
            onCardLongClick?.invoke()
        },
        shapes = cardShapes,
        colors = colors,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .then(cardBoundsModifier)
            .testTag("recording_item_card_${recording.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = recording.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else Color.Transparent
                            )
                            .border(
                                width = 2.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = CircleShape
                            )
                            .testTag("selection_indicator_${recording.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFavorite()
                            },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.testTag("favorite_button_${recording.id}")
                        ) {
                            Crossfade(
                                targetState = recording.isFavorite,
                                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "favoriteIcon"
                            ) { starred ->
                                Icon(
                                    imageVector = if (starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (starred) "Starred" else "Not starred",
                                    tint = if (starred) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = {
                                    onPausePlayback()
                                    menuExpanded = true
                                },
                                shapes = IconButtonDefaults.shapes(),
                                modifier = Modifier.testTag("more_button_${recording.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                shape = MaterialTheme.shapes.large,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename", style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        menuExpanded = false
                                        onRename()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Category", style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        menuExpanded = false
                                        onTagChange()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share audio", style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        menuExpanded = false
                                        onShareAudio()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Audiotrack, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    modifier = Modifier.testTag("menu_share_audio_${recording.id}")
                                )
                                DropdownMenuItem(
                                    text = { Text("Share transcript", style = MaterialTheme.typography.bodyMedium) },
                                    onClick = {
                                        menuExpanded = false
                                        onShareTranscript()
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    modifier = Modifier.testTag("menu_share_transcript_${recording.id}")
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Delete",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onDelete()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$dateStr • $durationStr",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = recording.tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiniWaveformPreview(
                    amplitudes = amplitudes,
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp),
                    barColor = if (isPlaying && !isSelectionMode) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    isPlaying = isPlaying && !isSelectionMode
                )

                Surface(
                    shape = playButtonShape,
                    color = if (isPlaying && !isSelectionMode) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .scale(playButtonScale)
                        .clip(playButtonShape)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = androidx.compose.material3.ripple()
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isSelectionMode) onCardClick() else onPlayPauseClick()
                        }
                        .testTag("play_pause_button_${recording.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Crossfade(
                            targetState = isPlaying && !isSelectionMode,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "inlinePlayIcon"
                        ) { active ->
                            Icon(
                                imageVector = if (active) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (active) "Pause" else "Play",
                                tint = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = transcriptSnippet,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}

fun formatTimer(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
