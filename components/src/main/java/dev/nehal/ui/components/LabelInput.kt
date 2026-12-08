package dev.nehal.ui.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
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

/**
 * Color tokens for [LabelInput].
 */
@Immutable
data class LabelInputColors(
    val borderUnfocused: Color,
    val borderFocused: Color,
    val text: Color,
    val labelUnfocused: Color,
    val labelFocused: Color,
    val cursor: Color,
    val icon: Color
)

/**
 * Defaults for [LabelInput].
 */
object LabelInputDefaults {
    val DefaultWidth: Dp = 280.dp
    val DefaultHeight: Dp = 54.dp
    val DefaultCornerRadius: Dp = 20.dp

    @Composable
    fun colors(
        borderUnfocused: Color = NehalThemeDefaults.colors.hairline,
        borderFocused: Color = NehalThemeDefaults.colors.ink,
        text: Color = NehalThemeDefaults.colors.ink,
        labelUnfocused: Color = NehalThemeDefaults.colors.inkMuted,
        labelFocused: Color = NehalThemeDefaults.colors.ink,
        cursor: Color = NehalThemeDefaults.colors.ink,
        icon: Color = NehalThemeDefaults.colors.inkMuted
    ): LabelInputColors = LabelInputColors(
        borderUnfocused = borderUnfocused,
        borderFocused = borderFocused,
        text = text,
        labelUnfocused = labelUnfocused,
        labelFocused = labelFocused,
        cursor = cursor,
        icon = icon
    )
}

/**
 * An outlined text field whose label characters wave individually into a dynamically cut
 * top-border gap on focus or non-empty value, with optional password reveal toggle.
 *
 * Example:
 * ```kotlin
 * var email by remember { mutableStateOf("") }
 * LabelInput(
 *     value = email,
 *     onValueChange = { email = it },
 *     label = "Email"
 * )
 * ```
 *
 * @param value Current text value.
 * @param onValueChange Callback invoked as the user edits text.
 * @param label Floating field label whose characters animate in a wave.
 * @param modifier Modifier applied to the outer field container.
 * @param isPassword When true, masks input text and shows a reveal/hide eye button.
 * @param enabled Whether the field accepts focus and input.
 * @param singleLine Whether the input is restricted to a single line.
 * @param tokens Motion physics and timing tokens.
 * @param hapticProfile Built-in haptic intensity preset.
 * @param cornerRadius Corner radius of the outlined ring.
 * @param colors Studio monochrome or custom [LabelInputColors].
 */
@Composable
fun LabelInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = LabelInputDefaults.DefaultCornerRadius,
    colors: LabelInputColors = LabelInputDefaults.colors()
) {
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)
    val density = LocalDensity.current

    var isFocused by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var measuredLabelWidthPx by remember { mutableFloatStateOf(0f) }

    val isLifted = isFocused || value.isNotEmpty()

    val gapProgress by animateFloatAsState(
        targetValue = if (isLifted) 1f else 0f,
        animationSpec = tokens.stateTween(reducedMotion = reducedMotion),
        label = "label_input_gap"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) colors.borderFocused else colors.borderUnfocused,
        animationSpec = tokens.stateTween(reducedMotion = reducedMotion),
        label = "label_input_border_color"
    )

    val labelColor by animateColorAsState(
        targetValue = if (isFocused) colors.labelFocused else colors.labelUnfocused,
        animationSpec = tokens.stateTween(reducedMotion = reducedMotion),
        label = "label_input_label_color"
    )

    val startPaddingDp = 20.dp
    val endPaddingDp = if (isPassword) 48.dp else 20.dp
    val liftTranslationPx = with(density) { (-26).dp.toPx() }
    val labelStartPx = with(density) { startPaddingDp.toPx() }
    val gapPadPx = with(density) { 6.dp.toPx() }

    Box(
        modifier = modifier
            .width(LabelInputDefaults.DefaultWidth)
            .height(LabelInputDefaults.DefaultHeight + 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(LabelInputDefaults.DefaultHeight),
            contentAlignment = Alignment.CenterStart
        ) {
            // Custom Canvas outline with bidirectional top-edge cutout gap
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 1.5.dp.toPx()
                val halfStroke = strokeW / 2f
                val r = cornerRadius.toPx().coerceIn(4f, (size.height - strokeW) / 2f)

                val left = halfStroke
                val top = halfStroke
                val right = size.width - halfStroke
                val bottom = size.height - halfStroke

                val scaledLabelWidth = (measuredLabelWidthPx * 0.84f).coerceAtLeast(16f)
                val gapCenterX = labelStartPx + scaledLabelWidth * 0.5f
                val halfGap = ((scaledLabelWidth * 0.5f) + gapPadPx) * gapProgress
                val gapStartX = (gapCenterX - halfGap).coerceIn(left + r, right - r)
                val gapEndX = (gapCenterX + halfGap).coerceIn(gapStartX, right - r)

                val path = Path().apply {
                    // Start at right end of top gap, trace clockwise around the rounded rect to left end of top gap
                    moveTo(gapEndX, top)
                    lineTo(right - r, top)
                    arcTo(
                        rect = Rect(right - 2f * r, top, right, top + 2f * r),
                        startAngleDegrees = -90f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false
                    )
                    lineTo(right, bottom - r)
                    arcTo(
                        rect = Rect(right - 2f * r, bottom - 2f * r, right, bottom),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false
                    )
                    lineTo(left + r, bottom)
                    arcTo(
                        rect = Rect(left, bottom - 2f * r, left + 2f * r, bottom),
                        startAngleDegrees = 90f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false
                    )
                    lineTo(left, top + r)
                    arcTo(
                        rect = Rect(left, top, left + 2f * r, top + 2f * r),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false
                    )
                    lineTo(gapStartX, top)
                }

                drawPath(
                    path = path,
                    color = borderColor,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Per-character wave-animated floating label
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(start = startPaddingDp)
                    .onSizeChanged { measuredLabelWidthPx = it.width.toFloat() }
            ) {
                label.forEachIndexed { index, ch ->
                    WaveLabelChar(
                        char = ch,
                        index = index,
                        isLifted = isLifted,
                        liftTranslationPx = liftTranslationPx,
                        color = labelColor,
                        tokens = tokens,
                        reducedMotion = reducedMotion
                    )
                }
            }

            // Actual text input
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                textStyle = TextStyle(
                    color = colors.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(colors.cursor),
                visualTransformation = if (isPassword && !passwordVisible) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Email
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = startPaddingDp, end = endPaddingDp)
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused != isFocused) {
                            isFocused = focusState.isFocused
                            if (focusState.isFocused) {
                                haptics.trigger(HapticEvent.Tick)
                            }
                        }
                    }
            )

            // Optional password visibility toggle
            if (isPassword) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .tactilePress(enabled = enabled)
                        .size(34.dp)
                        .semantics {
                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            enabled = enabled
                        ) {
                            passwordVisible = !passwordVisible
                            haptics.trigger(if (passwordVisible) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                        }
                ) {
                    EyeGlyph(
                        revealed = passwordVisible,
                        color = colors.icon,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveLabelChar(
    char: Char,
    index: Int,
    isLifted: Boolean,
    liftTranslationPx: Float,
    color: Color,
    tokens: MotionTokens,
    reducedMotion: Boolean
) {
    val progress = remember { Animatable(if (isLifted) 1f else 0f) }

    LaunchedEffect(isLifted, reducedMotion, tokens) {
        val target = if (isLifted) 1f else 0f
        if (reducedMotion) {
            progress.snapTo(target)
        } else {
            delay((index * 22L).coerceAtMost(180L))
            progress.animateTo(
                targetValue = target,
                animationSpec = tokens.interactiveSpring(reducedMotion = false)
            )
        }
    }

    val p = progress.value
    Text(
        text = char.toString(),
        color = color,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.graphicsLayer {
            translationY = liftTranslationPx * p
            val scale = 1f - 0.16f * p
            scaleX = scale
            scaleY = scale
        }
    )
}

@Composable
private fun EyeGlyph(
    revealed: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.7.dp.toPx()

        val eyePath = Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.10f, w * 0.92f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.90f, w * 0.08f, h * 0.50f)
            close()
        }
        drawPath(path = eyePath, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawCircle(color = color, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.50f))

        if (!revealed) {
            drawLine(
                color = color,
                start = Offset(w * 0.18f, h * 0.18f),
                end = Offset(w * 0.82f, h * 0.82f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Preview(name = "LabelInput Light", showBackground = true)
@Preview(name = "LabelInput Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "LabelInput Large Font", fontScale = 1.35f, showBackground = true)
@Composable
private fun LabelInputPreview() {
    NehalTheme {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LabelInput(value = "", onValueChange = {}, label = "Email")
            LabelInput(value = "nehal@studio.dev", onValueChange = {}, label = "Email")
            LabelInput(value = "secret123", onValueChange = {}, label = "Password", isPassword = true)
        }
    }
}
