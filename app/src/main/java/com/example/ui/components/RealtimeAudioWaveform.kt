package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.AudioRecorderManager
import kotlinx.coroutines.flow.Flow
import kotlin.math.max

/**
 * Real-time audio waveform driven directly by microphone amplitudes (no decorative looping pulse).
 */
@Composable
fun RealtimeAudioWaveform(
    recordingManager: AudioRecorderManager,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    barWidth: Dp = 6.dp,
    barSpacing: Dp = 4.dp,
    minBarHeight: Dp = 8.dp,
    showCursor: Boolean = true,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    cursorColor: Color = MaterialTheme.colorScheme.primary
) {
    RealtimeAudioWaveform(
        amplitudeFlow = recordingManager.amplitudeFlow,
        modifier = modifier,
        isPaused = isPaused,
        barWidth = barWidth,
        barSpacing = barSpacing,
        minBarHeight = minBarHeight,
        showCursor = showCursor,
        primaryColor = primaryColor,
        cursorColor = cursorColor
    )
}

@Composable
fun RealtimeAudioWaveform(
    amplitudeFlow: Flow<List<Float>>,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    barWidth: Dp = 6.dp,
    barSpacing: Dp = 4.dp,
    minBarHeight: Dp = 8.dp,
    showCursor: Boolean = true,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    cursorColor: Color = MaterialTheme.colorScheme.primary
) {
    val amplitudes by amplitudeFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .testTag("realtime_audio_waveform")
            .semantics {
                contentDescription = if (isPaused) {
                    "Real-time audio waveform paused"
                } else {
                    "Live audio waveform visualizer"
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            if (width <= 0f || height <= 0f) return@Canvas

            val centerY = height / 2f

            drawLine(
                color = onSurfaceVariant.copy(alpha = 0.2f),
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            val barWidthPx = barWidth.toPx()
            val barSpacingPx = barSpacing.toPx()
            val totalBarStep = barWidthPx + barSpacingPx
            val minBarHeightPx = minBarHeight.toPx()

            val cursorMargin = if (showCursor) 18.dp.toPx() else 0f
            val drawableWidth = width - cursorMargin
            val maxVisibleBars = (drawableWidth / totalBarStep).toInt().coerceAtLeast(1)

            val ampCount = amplitudes.size
            val padCount = if (ampCount < maxVisibleBars) maxVisibleBars - ampCount else 0
            val ampOffset = if (ampCount >= maxVisibleBars) ampCount - maxVisibleBars else 0

            for (index in 0 until maxVisibleBars) {
                val x = index * totalBarStep
                if (x + barWidthPx > drawableWidth && showCursor) break

                val rawAmp = if (index < padCount) {
                    0.06f
                } else {
                    val srcIdx = ampOffset + (index - padCount)
                    if (srcIdx in 0 until ampCount) amplitudes[srcIdx] else 0.06f
                }

                val amp = if (isPaused) rawAmp * 0.45f else rawAmp.coerceIn(0.05f, 1f)
                val barHeight = max(minBarHeightPx, amp * (height * 0.84f))
                val top = centerY - (barHeight / 2f)

                val barColor = if (isPaused) {
                    onSurfaceVariant.copy(alpha = 0.4f)
                } else {
                    primaryColor
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, top),
                    size = Size(barWidthPx, barHeight),
                    cornerRadius = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)
                )
            }

            if (showCursor) {
                val cursorX = width - 10.dp.toPx()
                drawLine(
                    color = cursorColor,
                    start = Offset(cursorX, 12.dp.toPx()),
                    end = Offset(cursorX, height - 12.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = cursorColor,
                    radius = 5.5.dp.toPx(),
                    center = Offset(cursorX, centerY)
                )
            }
        }
    }
}
