package dev.nehal.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.nehal.ui.components.theme.NehalTheme
import dev.nehal.ui.components.theme.NehalThemeDefaults
import dev.nehal.ui.haptics.HapticEvent
import dev.nehal.ui.haptics.LocalNehalHapticProfile
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.rememberNehalHaptics
import dev.nehal.ui.motion.LocalNehalMotionConfig
import dev.nehal.ui.motion.MotionTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Color tokens for [SlideToConfirm].
 */
@Immutable
data class SlideToConfirmColors(
    val track: Color,
    val wash: Color,
    val thumb: Color,
    val thumbIcon: Color,
    val promptText: Color,
    val confirmedText: Color,
    val border: Color
)

/**
 * Defaults for [SlideToConfirm].
 */
object SlideToConfirmDefaults {
    val DefaultWidth: Dp = 280.dp
    val DefaultHeight: Dp = 56.dp
    val DefaultCornerRadius: Dp = 28.dp

    @Composable
    fun colors(
        track: Color = NehalThemeDefaults.colors.accent,
        wash: Color = NehalThemeDefaults.colors.onAccent,
        thumb: Color = NehalThemeDefaults.colors.onAccent,
        thumbIcon: Color = NehalThemeDefaults.colors.accent,
        promptText: Color = NehalThemeDefaults.colors.onAccent.copy(alpha = 0.62f),
        confirmedText: Color = NehalThemeDefaults.colors.accent,
        border: Color = NehalThemeDefaults.colors.hairline
    ): SlideToConfirmColors = SlideToConfirmColors(
        track = track,
        wash = wash,
        thumb = thumb,
        thumbIcon = thumbIcon,
        promptText = promptText,
        confirmedText = confirmedText,
        border = border
    )
}

/**
 * A high-friction tactile slide-to-confirm capsule with a trailing wash pill,
 * progressive prompt fade, threshold takeover, and a full-width leftward-sweeping
 * confirmation pill before auto-resetting.
 *
 * Example:
 * ```kotlin
 * SlideToConfirm(
 *     promptText = "Slide to confirm",
 *     confirmedText = "Confirmed",
 *     onConfirm = { /* commit action */ }
 * )
 * ```
 *
 * @param onConfirm Callback invoked when the user slides past the confirmation threshold.
 * @param modifier Modifier applied to the capsule track.
 * @param promptText Muted prompt centered inside the track.
 * @param confirmedText Label displayed inside the expanded confirmation pill.
 * @param enabled Whether dragging and confirmation are active.
 * @param autoResetDelayMillis Duration to hold the confirmed pill before resetting to idle.
 * @param confirmThresholdFraction Fraction of travel (`0.55f..0.95f`) required to commit.
 * @param tokens Motion physics and timing tokens.
 * @param hapticProfile Built-in haptic intensity preset.
 * @param cornerRadius Outer corner radius of the capsule.
 * @param width Overall width of the slide track.
 * @param height Overall height of the slide track.
 * @param colors Studio monochrome or custom [SlideToConfirmColors].
 */
@Composable
fun SlideToConfirm(
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    promptText: String = "Slide to confirm",
    confirmedText: String = "Confirmed",
    enabled: Boolean = true,
    autoResetDelayMillis: Long = 1600L,
    confirmThresholdFraction: Float = 0.72f,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = SlideToConfirmDefaults.DefaultCornerRadius,
    width: Dp = SlideToConfirmDefaults.DefaultWidth,
    height: Dp = SlideToConfirmDefaults.DefaultHeight,
    colors: SlideToConfirmColors = SlideToConfirmDefaults.colors()
) {
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val latestOnConfirm by rememberUpdatedState(onConfirm)
    val latestTokens by rememberUpdatedState(tokens)
    val latestReduced by rememberUpdatedState(reducedMotion)

    // Normalized drag progress 0f..1f
    val slideProgress = remember { Animatable(0f) }
    // Confirmation takeover pill expansion 0f..1f
    val confirmExpand = remember { Animatable(0f) }
    val pressScale = remember { Animatable(1f) }
    var isConfirmed by remember { mutableStateOf(false) }

    val insetDp = 4.dp
    val thumbSizeDp = (height - insetDp * 2).coerceAtLeast(32.dp)
    val outerShape = RoundedCornerShape(cornerRadius)
    val innerCornerDp = (cornerRadius - insetDp).coerceAtLeast(4.dp)
    val innerShape = RoundedCornerShape(innerCornerDp)

    fun triggerConfirmSequence() {
        if (isConfirmed) return
        isConfirmed = true
        haptics.trigger(HapticEvent.Confirm)
        latestOnConfirm()
        scope.launch {
            if (latestReduced) {
                slideProgress.snapTo(1f)
                confirmExpand.snapTo(1f)
            } else {
                slideProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = latestTokens.settleSpring(reducedMotion = false)
                )
                confirmExpand.animateTo(
                    targetValue = 1f,
                    animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                )
            }
            if (autoResetDelayMillis > 0L) {
                delay(autoResetDelayMillis)
                if (latestReduced) {
                    confirmExpand.snapTo(0f)
                    slideProgress.snapTo(0f)
                } else {
                    confirmExpand.animateTo(
                        targetValue = 0f,
                        animationSpec = latestTokens.stateTween(reducedMotion = false)
                    )
                    slideProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                    )
                }
                isConfirmed = false
                haptics.trigger(HapticEvent.Snap)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(outerShape)
            .background(colors.track)
            .border(1.dp, colors.border.copy(alpha = 0.35f), outerShape)
            .semantics {
                role = Role.Button
                contentDescription = if (isConfirmed) confirmedText else promptText
                onClick(label = promptText) {
                    if (!enabled || isConfirmed) return@onClick false
                    triggerConfirmSequence()
                    true
                }
            }
            .padding(insetDp)
    ) {
        val innerWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val thumbSizePx = with(density) { thumbSizeDp.toPx() }.coerceAtLeast(1f)
        val maxTravelPx = (innerWidthPx - thumbSizePx).coerceAtLeast(1f)

        val p = slideProgress.value.coerceIn(0f, 1f)
        val expand = confirmExpand.value.coerceIn(0f, 1f)
        val promptAlpha = (1f - p * 1.85f).coerceIn(0f, 1f) * (1f - expand)
        val arrowAlpha = (1f - ((p - 0.55f) / 0.35f).coerceIn(0f, 1f)) * (1f - expand)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(enabled, maxTravelPx, isConfirmed) {
                    if (!enabled || isConfirmed) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Allow starting drag anywhere on the thumb or first 35% of track
                        if (down.position.x > thumbSizePx * 1.45f) return@awaitEachGesture

                        haptics.trigger(HapticEvent.Press)
                        if (!latestReduced) {
                            scope.launch {
                                pressScale.animateTo(
                                    targetValue = 1.03f,
                                    animationSpec = latestTokens.settleSpring(reducedMotion = false)
                                )
                            }
                        }

                        var currentPx = slideProgress.value * maxTravelPx
                        var crossedThreshold = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dx = change.positionChange().x
                            change.consume()
                            currentPx = (currentPx + dx).coerceIn(0f, maxTravelPx)
                            val nextProgress = currentPx / maxTravelPx
                            val nowCrossed = nextProgress >= confirmThresholdFraction
                            if (nowCrossed != crossedThreshold) {
                                crossedThreshold = nowCrossed
                                haptics.trigger(HapticEvent.Detent)
                            }
                            scope.launch { slideProgress.snapTo(nextProgress) }
                        }

                        if (!latestReduced) {
                            scope.launch {
                                pressScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = latestTokens.settleSpring(reducedMotion = false)
                                )
                            }
                        }

                        if (slideProgress.value >= confirmThresholdFraction) {
                            triggerConfirmSequence()
                        } else {
                            haptics.trigger(HapticEvent.Snap)
                            scope.launch {
                                if (latestReduced) {
                                    slideProgress.snapTo(0f)
                                } else {
                                    slideProgress.animateTo(
                                        targetValue = 0f,
                                        animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                                    )
                                }
                            }
                        }
                    }
                }
        ) {
            // Centered prompt text fading out early as thumb advances
            Text(
                text = promptText,
                style = MaterialTheme.typography.titleMedium,
                color = colors.promptText,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = 24.dp)
                    .graphicsLayer { alpha = promptAlpha }
            )

            // Trailing wash pill anchored left, stretching behind thumb
            val washWidthDp = with(density) { (thumbSizePx + p * maxTravelPx).toDp() }
            Box(
                modifier = Modifier
                    .width(washWidthDp)
                    .height(thumbSizeDp)
                    .clip(innerShape)
                    .background(colors.wash.copy(alpha = (0.18f + 0.82f * expand).coerceIn(0f, 1f)))
            )

            // Active grip thumb -> sweeps leftward into full-width confirmed pill
            val gripWidthPx = thumbSizePx + (innerWidthPx - thumbSizePx) * expand
            val gripOffsetX = (p * maxTravelPx) * (1f - expand)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(gripOffsetX.roundToInt(), 0) }
                    .width(with(density) { gripWidthPx.toDp() })
                    .height(thumbSizeDp)
                    .graphicsLayer {
                        val s = if (reducedMotion) 1f else pressScale.value
                        scaleX = s
                        scaleY = s
                    }
                    .clip(innerShape)
                    .background(colors.thumb)
            ) {
                if (expand < 0.35f) {
                    ArrowRightGlyph(
                        color = colors.thumbIcon,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { alpha = arrowAlpha }
                    )
                }

                if (expand > 0.25f) {
                    val doneAlpha = ((expand - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.graphicsLayer { alpha = doneAlpha }
                    ) {
                        CheckGlyph(
                            color = colors.confirmedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = confirmedText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.confirmedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArrowRightGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.2.dp.toPx()
        drawLine(
            color = color,
            start = Offset(w * 0.18f, h * 0.50f),
            end = Offset(w * 0.80f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val chevron = Path().apply {
            moveTo(w * 0.54f, h * 0.24f)
            lineTo(w * 0.80f, h * 0.50f)
            lineTo(w * 0.54f, h * 0.76f)
        }
        drawPath(
            path = chevron,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun CheckGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 2.3.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.18f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.76f)
            lineTo(w * 0.84f, h * 0.26f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Preview(name = "SlideToConfirm Light", showBackground = true)
@Preview(name = "SlideToConfirm Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "SlideToConfirm Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun SlideToConfirmPreview() {
    NehalTheme {
        Box(modifier = Modifier.padding(24.dp)) {
            SlideToConfirm(onConfirm = {})
        }
    }
}
