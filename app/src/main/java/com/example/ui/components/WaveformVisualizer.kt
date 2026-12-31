package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Live dynamic waveform during active recording with rounded pill bars and calm single accent.
 */
@Composable
fun LiveRecordingWaveform(
    amplitudes: List<Float>,
    isPaused: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            if (width <= 0f || height <= 0f) return@Canvas
            val centerY = height / 2f

            drawLine(
                color = onSurfaceVariantColor.copy(alpha = 0.2f),
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            val barWidth = 6.dp.toPx()
            val barSpacing = 4.dp.toPx()
            val totalBarStep = barWidth + barSpacing
            val maxBars = (width / totalBarStep).toInt().coerceAtLeast(1)
            val minBarHeightPx = 8.dp.toPx()
            val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)

            val ampCount = amplitudes.size
            val padCount = if (ampCount < maxBars) maxBars - ampCount else 0
            val ampOffset = if (ampCount >= maxBars) ampCount - maxBars else 0

            for (index in 0 until maxBars) {
                val x = index * totalBarStep
                val rawAmp = if (index < padCount) {
                    0.06f
                } else {
                    val srcIdx = ampOffset + (index - padCount)
                    if (srcIdx in 0 until ampCount) amplitudes[srcIdx] else 0.06f
                }

                val amp = if (isPaused) rawAmp * 0.5f else rawAmp.coerceIn(0.05f, 1f)
                val barHeight = max(minBarHeightPx, amp * (height * 0.84f))
                val top = centerY - barHeight / 2f

                val barColor = if (isPaused) {
                    onSurfaceVariantColor.copy(alpha = 0.4f)
                } else {
                    primaryColor
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = cornerRadius
                )
            }

            val cursorX = width - 12.dp.toPx()
            drawLine(
                color = primaryColor,
                start = Offset(cursorX, 10.dp.toPx()),
                end = Offset(cursorX, height - 10.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = primaryColor,
                radius = 6.dp.toPx(),
                center = Offset(cursorX, centerY)
            )
            drawCircle(
                color = onPrimaryColor,
                radius = 2.5.dp.toPx(),
                center = Offset(cursorX, centerY)
            )
        }
    }
}

/**
 * Interactive seekable waveform for playback without decorative looping animations.
 */
@Composable
fun PlaybackWaveform(
    amplitudes: List<Float>,
    currentPositionMs: Long,
    totalDurationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false
) {
    val progress = if (totalDurationMs > 0) {
        (currentPositionMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val safeAmps: List<Float> = remember(amplitudes) {
        if (amplitudes.isEmpty()) List(48) { 0.25f } else amplitudes
    }

    val barCount = 48
    val sampled: List<Float> = remember(safeAmps, barCount) { resampleAmplitudes(safeAmps, barCount) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val unplayedColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(totalDurationMs) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                    onSeek((frac * totalDurationMs).toLong())
                }
            }
            .pointerInput(totalDurationMs) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                    onSeek((frac * totalDurationMs).toLong())
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val centerY = height / 2f

            drawLine(
                color = onSurfaceVariantColor.copy(alpha = 0.2f),
                start = Offset(0f, centerY),
                end = Offset(width, centerY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            val barWidth = 4.5.dp.toPx()
            val availableSpace = width - (barCount * barWidth)
            val barGap = max(2f, availableSpace / (barCount - 1))
            val scrubX = (width * progress).coerceIn(0f, width)

            for (i in 0 until barCount) {
                val x = i * (barWidth + barGap)
                val amp = sampled[i].coerceIn(0.1f, 1.0f)
                val barHeight = max(8.dp.toPx(), amp * (height * 0.78f))
                val top = centerY - barHeight / 2f

                val isPlayed = (x + barWidth / 2f) <= scrubX
                val color = if (isPlayed) primaryColor else unplayedColor

                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }

            drawLine(
                color = onSurfaceColor,
                start = Offset(scrubX, 8.dp.toPx()),
                end = Offset(scrubX, height - 8.dp.toPx()),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = primaryColor,
                radius = if (isPlaying) 7.dp.toPx() else 6.dp.toPx(),
                center = Offset(scrubX, centerY)
            )
            drawCircle(
                color = onPrimaryColor,
                radius = 2.5.dp.toPx(),
                center = Offset(scrubX, centerY)
            )
        }
    }
}

/**
 * Compact rounded mini waveform preview for segmented recording list items (no looping animation).
 */
@Composable
fun MiniWaveformPreview(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    isPlaying: Boolean = false
) {
    val barCount = 26
    val safeAmps: List<Float> = remember(amplitudes) {
        if (amplitudes.isEmpty() || amplitudes.all { it <= 0.05f }) {
            List(barCount) { i ->
                val norm = i.toFloat() / barCount
                val wave1 = kotlin.math.sin(norm * Math.PI.toFloat() * 3.5f) * 0.32f
                val wave2 = kotlin.math.sin(norm * Math.PI.toFloat() * 7.5f) * 0.22f
                val dip = if (i in 7..10 || i in 19..21) 0.16f else 0.52f
                (dip + wave1 + wave2).coerceIn(0.12f, 0.95f)
            }
        } else {
            amplitudes
        }
    }
    val sampled: List<Float> = remember(safeAmps) { resampleAmplitudes(safeAmps, barCount) }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas
        val centerY = height / 2f

        drawLine(
            color = barColor.copy(alpha = if (isPlaying) 0.22f else 0.14f),
            start = Offset(0f, centerY),
            end = Offset(width, centerY),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )

        val barWidth = 3.2.dp.toPx()
        val minBarHeightPx = 5.dp.toPx()
        val barCornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val gap = (width - (barCount * barWidth)) / (barCount - 1).coerceAtLeast(1)

        for (i in 0 until barCount) {
            val x = i * (barWidth + gap)
            val amp = sampled[i].coerceIn(0.10f, 1f)
            val barHeight = max(minBarHeightPx, amp * (height * 0.85f))
            val top = centerY - barHeight / 2f
            val alpha = if (isPlaying) 0.95f else 0.55f

            drawRoundRect(
                color = barColor.copy(alpha = alpha),
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = barCornerRadius
            )
        }
    }
}

private fun resampleAmplitudes(source: List<Float>, targetCount: Int): List<Float> {
    if (source.isEmpty()) return List(targetCount) { 0.2f }
    if (source.size == targetCount) return source

    val result = ArrayList<Float>(targetCount)
    val step = source.size.toFloat() / targetCount.toFloat()

    for (i in 0 until targetCount) {
        val srcIndex = (i * step).toInt().coerceIn(0, source.lastIndex)
        result.add(source[srcIndex])
    }
    return result
}
