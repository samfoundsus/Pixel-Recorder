package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnimationsEnabled

/**
 * Connected toggle segment matching the calm Material 3 Expressive look:
 * - Selected: primaryContainer fill, onPrimaryContainer text, full pill shape, animated check icon
 * - Unselected: surfaceContainerHigh fill, outer/inner rounded corners
 * - Spring corner-radius & subtle scale morph on press and selection via MaterialTheme.motionScheme
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveConnectedSegment(
    label: String,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unselectedIcon: ImageVector? = null,
    height: Dp = 42.dp,
    horizontalPadding: Dp = 10.dp,
    maxLines: Int = 1,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val spatialSpring = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val scaleSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effectsSpring = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val sizeSpring = MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.IntSize>()

    val startTarget = when {
        isSelected -> 24.dp
        isPressed -> 12.dp
        isFirst -> 22.dp
        else -> 6.dp
    }
    val endTarget = when {
        isSelected -> 24.dp
        isPressed -> 12.dp
        isLast -> 22.dp
        else -> 6.dp
    }

    val startCorner by animateDpAsState(targetValue = startTarget, animationSpec = spatialSpring, label = "segStart")
    val endCorner by animateDpAsState(targetValue = endTarget, animationSpec = spatialSpring, label = "segEnd")
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = scaleSpring,
        label = "segScale"
    )
    val shape = RoundedCornerShape(
        topStart = startCorner,
        bottomStart = startCorner,
        topEnd = endCorner,
        bottomEnd = endCorner
    )

    Surface(
        shape = shape,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else unselectedContainerColor,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = height)
            .scale(pressScale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .semantics {
                role = Role.RadioButton
                selected = isSelected
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(effectsSpring) + expandHorizontally(sizeSpring),
                exit = fadeOut(effectsSpring) + shrinkHorizontally(sizeSpring)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }
            if (!isSelected && unselectedIcon != null) {
                Icon(
                    imageVector = unselectedIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = maxLines
            )
        }
    }
}

/**
 * Morphing LoadingIndicator when animations are enabled; static circular indicator when
 * Settings.Global.ANIMATOR_DURATION_SCALE == 0f.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    if (LocalAnimationsEnabled.current) {
        LoadingIndicator(modifier = modifier, color = color)
    } else {
        CircularProgressIndicator(
            progress = { 0.72f },
            modifier = modifier,
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeWidth = 3.dp
        )
    }
}

/**
 * LinearWavyProgressIndicator when animations are enabled; static LinearProgressIndicator when
 * Settings.Global.ANIMATOR_DURATION_SCALE == 0f.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    amplitude: Float = 1f
) {
    if (LocalAnimationsEnabled.current) {
        LinearWavyProgressIndicator(
            progress = { progress },
            modifier = modifier,
            color = color,
            trackColor = trackColor,
            amplitude = { amplitude },
            wavelength = WavyProgressIndicatorDefaults.LinearDeterminateWavelength
        )
    } else {
        LinearProgressIndicator(
            progress = { progress },
            modifier = modifier,
            color = color,
            trackColor = trackColor
        )
    }
}
