package dev.nehal.ui.components

import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.abs

/**
 * Color tokens for [RollingCounter].
 */
@Immutable
data class RollingCounterColors(
    val container: Color,
    val buttonContainer: Color,
    val content: Color,
    val border: Color
)

/**
 * Defaults for [RollingCounter].
 */
object RollingCounterDefaults {
    val DefaultHeight: Dp = 56.dp
    val DefaultCornerRadius: Dp = 16.dp

    @Composable
    fun colors(
        container: Color = NehalThemeDefaults.colors.accent,
        buttonContainer: Color = NehalThemeDefaults.colors.onAccent.copy(alpha = 0.12f),
        content: Color = NehalThemeDefaults.colors.onAccent,
        border: Color = NehalThemeDefaults.colors.hairline
    ): RollingCounterColors = RollingCounterColors(
        container = container,
        buttonContainer = buttonContainer,
        content = content,
        border = border
    )
}

/**
 * A mechanical odometer rolling counter with spring-driven digit wheels, per-column cascade
 * stagger, hold-to-repeat stepper buttons, and vertical scrub gestures on the digits.
 *
 * Example:
 * ```kotlin
 * var count by remember { mutableIntStateOf(95) }
 * RollingCounter(
 *     value = count,
 *     onValueChange = { count = it }
 * )
 * ```
 *
 * @param value Current integer value clamped to [minValue]..[maxValue].
 * @param onValueChange Callback invoked whenever the value changes via tap, hold, or vertical drag.
 * @param modifier Modifier applied to the counter capsule.
 * @param minValue Inclusive lower bound.
 * @param maxValue Inclusive upper bound.
 * @param staggerMillis Per-digit cascade delay in milliseconds from rightmost to leftmost column.
 * @param enableMotionBlur When true on Android 12+, applies subtle vertical blur while digits spin.
 * @param tokens Motion physics and timing tokens.
 * @param hapticProfile Built-in haptic intensity preset.
 * @param cornerRadius Outer corner radius of the counter container.
 * @param colors Studio monochrome or custom [RollingCounterColors].
 */
@Composable
fun RollingCounter(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 0,
    maxValue: Int = 99999,
    staggerMillis: Int = 45,
    enableMotionBlur: Boolean = true,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = RollingCounterDefaults.DefaultCornerRadius,
    colors: RollingCounterColors = RollingCounterDefaults.colors()
) {
    val clampedValue = value.coerceIn(minValue, maxValue)
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)

    val latestValue by rememberUpdatedState(clampedValue)
    val latestOnChange by rememberUpdatedState(onValueChange)
    val digits = clampedValue.toString()

    val outerShape = RoundedCornerShape(cornerRadius)
    val innerCorner = (cornerRadius - 4.dp).coerceAtLeast(4.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .height(RollingCounterDefaults.DefaultHeight)
            .clip(outerShape)
            .background(colors.container)
            .border(1.dp, colors.border.copy(alpha = 0.35f), outerShape)
            .animateContentSize(animationSpec = tokens.settleSpring(reducedMotion = reducedMotion))
            .padding(horizontal = 5.dp, vertical = 5.dp)
    ) {
        StepperButton(
            isIncrement = false,
            enabled = clampedValue > minValue,
            cornerRadius = innerCorner,
            background = colors.buttonContainer,
            iconColor = colors.content,
            onStep = {
                val next = (latestValue - 1).coerceIn(minValue, maxValue)
                if (next != latestValue) {
                    haptics.trigger(HapticEvent.Tick)
                    latestOnChange(next)
                } else {
                    haptics.trigger(HapticEvent.Reject)
                }
            }
        )

        // Vertical drag-scrubbable odometer digit display
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 6.dp)
                .height(46.dp)
                .semantics {
                    contentDescription = "Counter value $clampedValue, drag vertically to adjust"
                }
                .pointerInput(minValue, maxValue) {
                    val pixelsPerStep = 18.dp.toPx().coerceAtLeast(12f)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var accumulatorY = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dy = change.positionChange().y
                            accumulatorY -= dy // dragging up increments
                            val steps = (accumulatorY / pixelsPerStep).toInt()
                            if (steps != 0) {
                                change.consume()
                                accumulatorY -= steps * pixelsPerStep
                                val next = (latestValue + steps).coerceIn(minValue, maxValue)
                                if (next != latestValue) {
                                    haptics.trigger(HapticEvent.Detent)
                                    latestOnChange(next)
                                }
                            }
                        }
                    }
                }
        ) {
            digits.forEachIndexed { idx, ch ->
                val digit = ch.digitToIntOrNull() ?: 0
                val reverseOrder = (digits.lastIndex - idx).coerceAtLeast(0)
                OdometerDigitColumn(
                    digit = digit,
                    delayMillis = if (reducedMotion) 0 else reverseOrder * staggerMillis.coerceIn(0, 120),
                    enableMotionBlur = enableMotionBlur && !reducedMotion,
                    textColor = colors.content,
                    tokens = tokens,
                    reducedMotion = reducedMotion
                )
            }
        }

        StepperButton(
            isIncrement = true,
            enabled = clampedValue < maxValue,
            cornerRadius = innerCorner,
            background = colors.buttonContainer,
            iconColor = colors.content,
            onStep = {
                val next = (latestValue + 1).coerceIn(minValue, maxValue)
                if (next != latestValue) {
                    haptics.trigger(HapticEvent.Tick)
                    latestOnChange(next)
                } else {
                    haptics.trigger(HapticEvent.Reject)
                }
            }
        )
    }
}

@Composable
private fun OdometerDigitColumn(
    digit: Int,
    delayMillis: Int,
    enableMotionBlur: Boolean,
    textColor: Color,
    tokens: MotionTokens,
    reducedMotion: Boolean
) {
    val cellHeight = 46.dp
    val density = LocalDensity.current
    val cellHeightPx = with(density) { cellHeight.toPx() }
    val animatedDigit = remember { Animatable(digit.toFloat()) }

    LaunchedEffect(digit, reducedMotion, tokens) {
        if (reducedMotion) {
            animatedDigit.snapTo(digit.toFloat())
        } else {
            if (delayMillis > 0) delay(delayMillis.toLong())
            animatedDigit.animateTo(
                targetValue = digit.toFloat(),
                animationSpec = tokens.interactiveSpring(reducedMotion = false)
            )
        }
    }

    val blurDp = if (enableMotionBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val distance = abs(animatedDigit.value - digit.toFloat()).coerceIn(0f, 1.5f)
        (distance * 1.1f).dp
    } else {
        0.dp
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .width(17.dp)
            .height(cellHeight)
            .clipToBounds()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .graphicsLayer {
                    translationY = -animatedDigit.value * cellHeightPx
                }
                .let { base ->
                    if (blurDp > 0.15.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        base.blur(radiusX = 0.dp, radiusY = blurDp)
                    } else {
                        base
                    }
                }
        ) {
            for (n in 0..9) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.height(cellHeight)
                ) {
                    Text(
                        text = n.toString(),
                        color = textColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        lineHeight = 26.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperButton(
    isIncrement: Boolean,
    enabled: Boolean,
    cornerRadius: Dp,
    background: Color,
    iconColor: Color,
    onStep: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val latestOnStep by rememberUpdatedState(onStep)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .tactilePress(enabled = enabled)
            .size(width = 40.dp, height = 46.dp)
            .clip(shape)
            .background(background)
            .semantics {
                role = Role.Button
                contentDescription = if (isIncrement) "Increment counter" else "Decrement counter"
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    latestOnStep()
                    val repeatJob = scope.launch {
                        delay(360L)
                        while (true) {
                            latestOnStep()
                            delay(85L)
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                        }
                    } finally {
                        repeatJob.cancel()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val stroke = 2.2.dp.toPx()
            val inset = size.width * 0.14f
            val midY = size.height / 2f
            val midX = size.width / 2f
            val alpha = if (enabled) 1f else 0.35f
            drawLine(
                color = iconColor.copy(alpha = alpha),
                start = Offset(inset, midY),
                end = Offset(size.width - inset, midY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            if (isIncrement) {
                drawLine(
                    color = iconColor.copy(alpha = alpha),
                    start = Offset(midX, inset),
                    end = Offset(midX, size.height - inset),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Preview(name = "RollingCounter Light", showBackground = true)
@Preview(name = "RollingCounter Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "RollingCounter Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun RollingCounterPreview() {
    NehalTheme {
        Box(modifier = Modifier.padding(24.dp)) {
            RollingCounter(value = 95, onValueChange = {})
        }
    }
}
