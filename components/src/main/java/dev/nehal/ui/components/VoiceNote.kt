package dev.nehal.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.nehal.ui.components.theme.NehalTheme
import dev.nehal.ui.components.theme.NehalThemeDefaults
import dev.nehal.ui.haptics.HapticEvent
import dev.nehal.ui.haptics.LocalNehalHapticProfile
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.rememberNehalHaptics
import dev.nehal.ui.motion.LocalNehalMotionConfig
import dev.nehal.ui.motion.MotionTokens
import dev.nehal.ui.motion.tactilePress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Lifecycle phase of [VoiceNote].
 */
enum class VoiceNotePhase {
    Idle,
    Recording,
    Clip
}

/**
 * Color tokens for [VoiceNote].
 */
@Immutable
data class VoiceNoteColors(
    val container: Color,
    val content: Color,
    val contentMuted: Color,
    val border: Color,
    val recordAccent: Color,
    val playButtonBackground: Color,
    val playButtonIcon: Color
)

/**
 * Defaults for [VoiceNote].
 */
object VoiceNoteDefaults {
    val DefaultCornerRadius: Dp = 28.dp
    val DefaultHeight: Dp = 56.dp
    val IdleWidth: Dp = 216.dp
    val ActiveWidth: Dp = 304.dp

    @Composable
    fun colors(
        container: Color = NehalThemeDefaults.colors.accent,
        content: Color = NehalThemeDefaults.colors.onAccent,
        contentMuted: Color = NehalThemeDefaults.colors.onAccent.copy(alpha = 0.45f),
        border: Color = NehalThemeDefaults.colors.hairline,
        recordAccent: Color = Color(0xFFE5484D),
        playButtonBackground: Color = NehalThemeDefaults.colors.onAccent,
        playButtonIcon: Color = NehalThemeDefaults.colors.accent
    ): VoiceNoteColors = VoiceNoteColors(
        container = container,
        content = content,
        contentMuted = contentMuted,
        border = border,
        recordAccent = recordAccent,
        playButtonBackground = playButtonBackground,
        playButtonIcon = playButtonIcon
    )
}

/**
 * A tactile hold-to-record voice note pill with live shifting waveform bars,
 * slide-left-to-cancel physics, and an inline scrubbable playback clip state.
 *
 * - **Idle:** Press and hold the pill to start recording; the capsule springs open.
 * - **Recording:** Live waveform bars shift right-to-left while a timer ticks. Dragging left
 *   pulls the inner content and turns the recording dot into a cancel badge; releasing discards.
 * - **Clip:** Releasing in place locks the recorded waveform for inline play/pause scrubbing
 *   and one-tap discard.
 *
 * @param modifier Modifier applied to the root column (pill + slide-to-cancel hint).
 * @param barCount Number of vertical waveform bars rendered (typically 16..36).
 * @param sensitivity Multiplier (`0.2f..1.5f`) controlling simulated or supplied waveform amplitude.
 * @param amplitudeProvider Optional live normalized amplitude source (`0f..1f`) sampled while recording.
 * @param onRecordingComplete Invoked with recorded duration in milliseconds when a clip is captured.
 * @param onRecordingCancelled Invoked when the user slides left to cancel a recording.
 * @param onDiscard Invoked when the user discards a recorded clip.
 * @param tokens Motion physics and timing tokens.
 * @param hapticProfile Built-in haptic intensity preset.
 * @param cornerRadius Corner radius of the capsule container.
 * @param colors Studio monochrome or custom [VoiceNoteColors].
 */
@Composable
fun VoiceNote(
    modifier: Modifier = Modifier,
    barCount: Int = 28,
    sensitivity: Float = 0.72f,
    amplitudeProvider: (() -> Float)? = null,
    onRecordingComplete: (durationMillis: Long) -> Unit = {},
    onRecordingCancelled: () -> Unit = {},
    onDiscard: () -> Unit = {},
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = VoiceNoteDefaults.DefaultCornerRadius,
    colors: VoiceNoteColors = VoiceNoteDefaults.colors()
) {
    val safeBarCount = barCount.coerceIn(12, 48)
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var phase by remember { mutableStateOf(VoiceNotePhase.Idle) }
    var elapsedMillis by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var cancelReady by remember { mutableStateOf(false) }

    val pullOffsetPx = remember { Animatable(0f) }
    val maxPullPx = with(density) { 48.dp.toPx() }
    val cancelThresholdPx = with(density) { 36.dp.toPx() }

    val waveformBars = remember(safeBarCount) {
        mutableStateListOf<Float>().apply {
            repeat(safeBarCount) { add(0.14f) }
        }
    }

    // Live recording ticker & shifting waveform samples
    LaunchedEffect(phase, sensitivity) {
        if (phase != VoiceNotePhase.Recording) return@LaunchedEffect
        var tick = 0
        while (phase == VoiceNotePhase.Recording) {
            delay(75L)
            elapsedMillis += 75
            tick++
            val sample = amplitudeProvider?.invoke()?.coerceIn(0.08f, 1f) ?: run {
                val waveA = abs(sin(tick * 0.42f)) * 0.62f
                val waveB = abs(sin(tick * 1.13f + 0.8f)) * 0.38f
                ((waveA + waveB) * sensitivity.coerceIn(0.2f, 1.5f)).coerceIn(0.12f, 1f)
            }
            if (waveformBars.isNotEmpty()) {
                waveformBars.removeAt(0)
                waveformBars.add(sample)
            }
        }
    }

    // Clip playback loop
    LaunchedEffect(phase, isPlaying, elapsedMillis) {
        if (phase != VoiceNotePhase.Clip || !isPlaying) return@LaunchedEffect
        val totalMs = elapsedMillis.coerceAtLeast(1000)
        val stepMs = 32L
        while (phase == VoiceNotePhase.Clip && isPlaying) {
            delay(stepMs)
            playbackProgress += stepMs.toFloat() / totalMs.toFloat()
            if (playbackProgress >= 1f) {
                playbackProgress = 0f
                isPlaying = false
                haptics.trigger(HapticEvent.Tick)
            }
        }
    }

    val pillWidth by animateDpAsState(
        targetValue = if (phase == VoiceNotePhase.Idle) VoiceNoteDefaults.IdleWidth else VoiceNoteDefaults.ActiveWidth,
        animationSpec = tokens.interactiveSpring(reducedMotion = reducedMotion),
        label = "voice_note_width"
    )

    val pullFraction = (abs(pullOffsetPx.value) / maxPullPx).coerceIn(0f, 1f)
    val hintColor by animateColorAsState(
        targetValue = if (cancelReady) colors.recordAccent else NehalThemeDefaults.colors.inkMuted,
        animationSpec = tokens.stateTween(reducedMotion = reducedMotion),
        label = "voice_note_hint_color"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(pillWidth)
                .height(VoiceNoteDefaults.DefaultHeight)
                .clip(shape)
                .background(colors.container)
                .border(1.dp, colors.border.copy(alpha = 0.35f), shape)
                .semantics {
                    role = Role.Button
                    contentDescription = when (phase) {
                        VoiceNotePhase.Idle -> "Hold to record voice note"
                        VoiceNotePhase.Recording -> "Recording voice note, slide left to cancel"
                        VoiceNotePhase.Clip -> "Recorded voice note clip"
                    }
                }
                .pointerInput(phase) {
                    if (phase == VoiceNotePhase.Clip) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Start recording immediately on press-down
                        phase = VoiceNotePhase.Recording
                        elapsedMillis = 0
                        playbackProgress = 0f
                        isPlaying = false
                        cancelReady = false
                        for (i in waveformBars.indices) waveformBars[i] = 0.14f
                        haptics.trigger(HapticEvent.Press)

                        var dragX = 0f
                        var cancelledBySlide = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val dx = change.positionChange().x
                            dragX = (dragX + dx).coerceIn(-maxPullPx * 1.4f, 0f)
                            val clampedPull = dragX.coerceIn(-maxPullPx, 0f)
                            scope.launch { pullOffsetPx.snapTo(clampedPull) }

                            val nowCancelReady = abs(clampedPull) >= cancelThresholdPx
                            if (nowCancelReady != cancelReady) {
                                cancelReady = nowCancelReady
                                haptics.trigger(if (nowCancelReady) HapticEvent.Reject else HapticEvent.Tick)
                            }
                            cancelledBySlide = nowCancelReady
                        }

                        scope.launch {
                            pullOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = tokens.settleSpring(reducedMotion = reducedMotion)
                            )
                        }

                        if (cancelledBySlide) {
                            phase = VoiceNotePhase.Idle
                            cancelReady = false
                            haptics.trigger(HapticEvent.ToggleOff)
                            onRecordingCancelled()
                        } else {
                            val finalDuration = elapsedMillis.coerceAtLeast(1000)
                            elapsedMillis = finalDuration
                            phase = VoiceNotePhase.Clip
                            cancelReady = false
                            haptics.trigger(HapticEvent.Confirm)
                            onRecordingComplete(finalDuration.toLong())
                        }
                    }
                }
        ) {
            when (phase) {
                VoiceNotePhase.Idle -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    ) {
                        MicGlyph(color = colors.content, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Hold to record",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.content
                        )
                    }
                }

                VoiceNotePhase.Recording -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                            .graphicsLayer {
                                translationX = if (reducedMotion) 0f else pullOffsetPx.value * 0.45f
                            }
                    ) {
                        // Red recording dot morphing into cancel badge
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (cancelReady) 24.dp else 10.dp)
                                .clip(CircleShape)
                                .background(colors.recordAccent)
                        ) {
                            if (cancelReady) {
                                CloseGlyph(color = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }

                        Text(
                            text = formatDurationSeconds(elapsedMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.content
                        )

                        WaveformCanvas(
                            bars = waveformBars,
                            progress = 1f,
                            activeColor = colors.content.copy(alpha = 1f - pullFraction * 0.55f),
                            inactiveColor = colors.contentMuted,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        )
                    }
                }

                VoiceNotePhase.Clip -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp)
                    ) {
                        // Circular Play/Pause button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .tactilePress()
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.playButtonBackground)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button
                                ) {
                                    isPlaying = !isPlaying
                                    haptics.trigger(if (isPlaying) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                                }
                        ) {
                            PlayPauseGlyph(
                                isPlaying = isPlaying,
                                color = colors.playButtonIcon,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Scrubbable waveform
                        WaveformCanvas(
                            bars = waveformBars,
                            progress = playbackProgress,
                            activeColor = colors.content,
                            inactiveColor = colors.contentMuted,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 15.dp)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        playbackProgress = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        haptics.trigger(HapticEvent.Tick)
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                            change.consume()
                                            playbackProgress = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        }
                                    }
                                }
                        )

                        Text(
                            text = formatDurationSeconds(elapsedMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.content
                        )

                        // Discard button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .tactilePress()
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.content.copy(alpha = 0.14f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button
                                ) {
                                    isPlaying = false
                                    playbackProgress = 0f
                                    phase = VoiceNotePhase.Idle
                                    haptics.trigger(HapticEvent.ToggleOff)
                                    onDiscard()
                                }
                        ) {
                            CloseGlyph(color = colors.content, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = phase == VoiceNotePhase.Recording,
            enter = fadeIn(tokens.stateTween(reducedMotion = reducedMotion)),
            exit = fadeOut(tokens.stateTween(reducedMotion = reducedMotion))
        ) {
            Text(
                text = if (cancelReady) "Release to cancel" else "< Slide to cancel",
                style = MaterialTheme.typography.labelSmall,
                color = hintColor
            )
        }
    }
}

@Composable
private fun WaveformCanvas(
    bars: List<Float>,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (bars.isEmpty()) return@Canvas
        val count = bars.size
        val slotW = size.width / count
        val barW = (slotW * 0.54f).coerceIn(2f, 6f)
        val centerY = size.height / 2f

        for (i in 0 until count) {
            val fraction = (i + 0.5f) / count
            val barH = (size.height * bars[i].coerceIn(0.12f, 1f)).coerceAtLeast(4f)
            val x = i * slotW + (slotW - barW) / 2f
            val color = if (fraction <= progress) activeColor else inactiveColor
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
private fun MicGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.34f, h * 0.10f),
            size = Size(w * 0.32f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.24f),
            size = Size(w * 0.60f, h * 0.50f),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.74f),
            end = Offset(w * 0.50f, h * 0.90f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun PlayPauseGlyph(isPlaying: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isPlaying) {
            val barW = w * 0.24f
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.20f, h * 0.16f),
                size = Size(barW, h * 0.68f),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.56f, h * 0.16f),
                size = Size(barW, h * 0.68f),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        } else {
            val path = Path().apply {
                moveTo(w * 0.28f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.50f)
                lineTo(w * 0.28f, h * 0.84f)
                close()
            }
            drawPath(path = path, color = color)
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = w * 0.08f, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
private fun CloseGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.15f
        val inset = size.minDimension * 0.20f
        drawLine(
            color = color,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

private fun formatDurationSeconds(millis: Int): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}

@Preview(name = "VoiceNote Light", showBackground = true)
@Preview(name = "VoiceNote Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "VoiceNote Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun VoiceNotePreview() {
    NehalTheme {
        Box(modifier = Modifier.padding(24.dp)) {
            VoiceNote()
        }
    }
}
