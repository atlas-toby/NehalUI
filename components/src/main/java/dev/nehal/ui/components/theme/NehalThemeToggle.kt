package dev.nehal.ui.components.theme

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.nehal.ui.haptics.HapticEvent
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.LocalNehalHapticProfile
import dev.nehal.ui.haptics.rememberNehalHaptics
import dev.nehal.ui.motion.LocalNehalMotionConfig
import dev.nehal.ui.motion.NehalEasings
import dev.nehal.ui.motion.magneticPull
import dev.nehal.ui.motion.tactilePress
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile sun/moon theme switch button that reports its normalized root coordinates
 * so [NehalThemeTransitionContainer] can radiate its misty-ink sweep directly from the button.
 */
@Composable
fun NehalThemeToggle(
    isDark: Boolean,
    onToggle: (normalizedOrigin: Offset) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current
) {
    val colors = NehalThemeDefaults.colors
    val motionConfig = LocalNehalMotionConfig.current
    val haptics = rememberNehalHaptics(hapticProfile)
    val rootView = LocalView.current
    var normalizedCenter by remember { mutableStateOf(Offset(0.88f, 0.06f)) }

    val transition by animateFloatAsState(
        targetValue = if (isDark) 1f else 0f,
        animationSpec = motionConfig.tokens.stateTween(
            reducedMotion = motionConfig.reducedMotion,
            durationOverrideMillis = 480,
            easingOverride = NehalEasings.EmphasizedOut
        ),
        label = "nehal_theme_toggle_icon"
    )

    val sunAlpha = (1f - transition * 1.4f).coerceIn(0f, 1f)
    val moonAlpha = ((transition - 0.25f) * 1.35f).coerceIn(0f, 1f)
    val sunBlurDp = ((1f - sunAlpha) * 6f).dp
    val moonBlurDp = ((1f - moonAlpha) * 6f).dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val w = rootView.width.coerceAtLeast(1).toFloat()
                val h = rootView.height.coerceAtLeast(1).toFloat()
                val cx = (pos.x + coords.size.width / 2f) / w
                val cy = (pos.y + coords.size.height / 2f) / h
                normalizedCenter = Offset(cx.coerceIn(0f, 1f), cy.coerceIn(0f, 1f))
            }
            .magneticPull(maxOffsetPx = 10f)
            .tactilePress()
            .size(size)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, colors.hairline, CircleShape)
            .semantics {
                contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme"
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.trigger(if (isDark) HapticEvent.ToggleOff else HapticEvent.ToggleOn)
                    onToggle(normalizedCenter)
                }
            )
    ) {
        val sunModifier = Modifier
            .size(20.dp)
            .graphicsLayer {
                alpha = sunAlpha
                scaleX = 0.66f + 0.34f * sunAlpha
                scaleY = 0.66f + 0.34f * sunAlpha
                rotationZ = (1f - sunAlpha) * 24f
            }
            .let { base ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !motionConfig.reducedMotion && sunBlurDp > 0.2.dp) {
                    base.blur(sunBlurDp)
                } else {
                    base
                }
            }

        SunGlyph(color = colors.ink, modifier = sunModifier)

        val moonModifier = Modifier
            .size(20.dp)
            .graphicsLayer {
                alpha = moonAlpha
                scaleX = 0.62f + 0.38f * moonAlpha
                scaleY = 0.62f + 0.38f * moonAlpha
                rotationZ = -(1f - moonAlpha) * 24f
            }
            .let { base ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !motionConfig.reducedMotion && moonBlurDp > 0.2.dp) {
                    base.blur(moonBlurDp)
                } else {
                    base
                }
            }

        MoonGlyph(color = colors.ink, modifier = moonModifier)
    }
}

@Composable
private fun SunGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val coreRadius = size.minDimension * 0.22f
        val rayInner = size.minDimension * 0.34f
        val rayOuter = size.minDimension * 0.46f
        val strokeW = size.minDimension * 0.085f

        drawCircle(color = color, radius = coreRadius, center = Offset(cx, cy))
        for (i in 0 until 8) {
            val angle = i * (PI.toFloat() / 4f)
            val dx = cos(angle)
            val dy = sin(angle)
            drawLine(
                color = color,
                start = Offset(cx + dx * rayInner, cy + dy * rayInner),
                end = Offset(cx + dx * rayOuter, cy + dy * rayOuter),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun MoonGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.14f)
            cubicTo(
                w * 0.26f, h * 0.18f,
                w * 0.14f, h * 0.50f,
                w * 0.30f, h * 0.74f
            )
            cubicTo(
                w * 0.44f, h * 0.92f,
                w * 0.74f, h * 0.88f,
                w * 0.86f, h * 0.68f
            )
            cubicTo(
                w * 0.62f, h * 0.72f,
                w * 0.44f, h * 0.48f,
                w * 0.56f, h * 0.14f
            )
            close()
        }
        drawPath(path = path, color = color)
        drawPath(path = path, color = color, style = Stroke(width = w * 0.04f))
    }
}
