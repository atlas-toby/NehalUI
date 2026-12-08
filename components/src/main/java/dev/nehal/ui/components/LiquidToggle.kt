package dev.nehal.ui.components

import android.content.res.Configuration
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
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
import dev.nehal.ui.motion.TactilePhysics
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * AGSL metaball liquid thumb shader for Android 13+ (API 33+).
 *
 * Computes a smooth-minimum SDF union between the active pill thumb and a trailing
 * viscous anchor droplet so the thumb visually stretches like liquid mercury before
 * snapping cleanly across the track.
 */
private const val LIQUID_TOGGLE_AGSL = """
uniform float2 uRes;
uniform float uProgress;
uniform float uStretch;
uniform float uCornerRadius;
uniform float4 uTrackColor;
uniform float4 uThumbColor;
uniform float4 uRimColor;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float smin(float a, float b, float k) {
    float h = max(k - abs(a - b), 0.0) / max(k, 0.0001);
    return min(a, b) - h * h * k * 0.25;
}

half4 main(float2 fragCoord) {
    float2 halfSize = uRes * 0.5;
    float2 p = fragCoord - halfSize;

    float maxTrackR = min(halfSize.x, halfSize.y);
    float trackR = clamp(uCornerRadius, 2.0, maxTrackR);
    float dTrack = sdRoundRect(p, halfSize - float2(1.0), trackR);
    float trackAlpha = 1.0 - smoothstep(-0.75, 0.75, dTrack);

    if (trackAlpha <= 0.001) {
        return half4(0.0);
    }

    float padding = uRes.y * 0.125;
    float thumbHalfH = max(2.0, halfSize.y - padding);
    float thumbHalfW = thumbHalfH * (1.0 + uStretch * 0.34);
    float thumbR = min(trackR * 0.88, thumbHalfH);

    float travel = max(1.0, (halfSize.x - padding - thumbHalfH) * 2.0);
    float thumbCenterX = -travel * 0.5 + uProgress * travel;

    float dMain = sdRoundRect(p - float2(thumbCenterX, 0.0), float2(thumbHalfW, thumbHalfH), thumbR);

    // Subtle viscous trailing droplet while moving between endpoints.
    float midActivity = sin(clamp(uProgress, 0.0, 1.0) * 3.14159265);
    float anchorX = (uProgress < 0.5) ? (-travel * 0.5) : (travel * 0.5);
    float trailX = mix(thumbCenterX, anchorX, 0.42 * midActivity);
    float trailRadius = thumbHalfH * (0.48 + 0.22 * midActivity);
    float dTrail = length(p - float2(trailX, 0.0)) - trailRadius;

    float blendK = thumbHalfH * (0.28 + 0.52 * midActivity + 0.22 * uStretch);
    float dLiquid = (midActivity > 0.02 || uStretch > 0.02)
        ? smin(dMain, dTrail, blendK)
        : dMain;

    float thumbAlpha = 1.0 - smoothstep(-0.8, 0.8, dLiquid);

    // Crisp monochrome inner hairline border along the track.
    float rimMask = (1.0 - smoothstep(0.0, 1.4, abs(dTrack + 0.8))) * trackAlpha;
    float3 col = mix(uTrackColor.rgb, uRimColor.rgb, rimMask * uRimColor.a);

    // Subtle top specular highlight on the liquid thumb.
    float highlight = clamp((-(p.y) / max(thumbHalfH, 1.0)) * 0.10, 0.0, 0.10);
    float3 thumbCol = clamp(uThumbColor.rgb + float3(highlight), 0.0, 1.0);
    col = mix(col, thumbCol, thumbAlpha);

    return half4(half3(col), half(trackAlpha));
}
"""

/**
 * Color tokens for [LiquidToggle].
 */
@Immutable
data class LiquidToggleColors(
    val uncheckedTrack: Color,
    val checkedTrack: Color,
    val uncheckedThumb: Color,
    val checkedThumb: Color,
    val border: Color
)

/**
 * Default values and styling helpers for [LiquidToggle].
 */
object LiquidToggleDefaults {
    val DefaultWidth: Dp = 68.dp
    val DefaultHeight: Dp = 38.dp
    val DefaultCornerRadius: Dp = 19.dp

    @Composable
    fun colors(
        uncheckedTrack: Color = NehalThemeDefaults.colors.track,
        checkedTrack: Color = NehalThemeDefaults.colors.trackActive,
        uncheckedThumb: Color = NehalThemeDefaults.colors.thumb,
        checkedThumb: Color = NehalThemeDefaults.colors.thumbActive,
        border: Color = NehalThemeDefaults.colors.hairline
    ): LiquidToggleColors = LiquidToggleColors(
        uncheckedTrack = uncheckedTrack,
        checkedTrack = checkedTrack,
        uncheckedThumb = uncheckedThumb,
        checkedThumb = checkedThumb,
        border = border
    )
}

/**
 * A physics-driven, tactile liquid toggle switch.
 *
 * Supports tap, press-and-hold stretch, continuous horizontal drag with rubber-band
 * resistance, and velocity-based fling to flip state. On Android 13+ (API 33+), uses an
 * AGSL RuntimeShader metaball bridge; older devices smoothly fall back to a Canvas bezier bridge.
 *
 * Example:
 * ```kotlin
 * var enabled by remember { mutableStateOf(false) }
 * LiquidToggle(
 *     checked = enabled,
 *     onCheckedChange = { enabled = it }
 * )
 * ```
 *
 * @param checked Current toggle state.
 * @param onCheckedChange Callback invoked whenever the committed toggle state changes.
 * @param modifier Modifier applied to the toggle bounds.
 * @param enabled Whether the toggle responds to gestures and accessibility clicks.
 * @param tokens Motion physics and timing tokens; defaults to [LocalNehalMotionConfig].
 * @param hapticProfile Built-in haptic intensity preset; defaults to [LocalNehalHapticProfile].
 * @param cornerRadius Corner radius of the outer track and inner thumb.
 * @param width Overall width of the toggle track.
 * @param height Overall height of the toggle track.
 * @param colors Monochrome or custom [LiquidToggleColors].
 */
@Composable
fun LiquidToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tokens: MotionTokens = LocalNehalMotionConfig.current.tokens,
    hapticProfile: NehalHapticProfile = LocalNehalHapticProfile.current,
    cornerRadius: Dp = LiquidToggleDefaults.DefaultCornerRadius,
    width: Dp = LiquidToggleDefaults.DefaultWidth,
    height: Dp = LiquidToggleDefaults.DefaultHeight,
    colors: LiquidToggleColors = LiquidToggleDefaults.colors()
) {
    val motionConfig = LocalNehalMotionConfig.current
    val reducedMotion = motionConfig.reducedMotion
    val haptics = rememberNehalHaptics(hapticProfile)
    val scope = rememberCoroutineScope()

    val latestChecked by rememberUpdatedState(checked)
    val latestOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val latestTokens by rememberUpdatedState(tokens)
    val latestReduced by rememberUpdatedState(reducedMotion)

    val progress = remember { Animatable(if (checked) 1f else 0f) }
    val stretch = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(checked, reducedMotion) {
        if (!isDragging) {
            val target = if (checked) 1f else 0f
            if (reducedMotion) {
                progress.snapTo(target)
                stretch.snapTo(0f)
            } else {
                progress.animateTo(
                    targetValue = target,
                    animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                )
            }
        }
    }

    val trackColor by animateColorAsState(
        targetValue = if (progress.value >= 0.5f) colors.checkedTrack else colors.uncheckedTrack,
        animationSpec = tokens.stateTween(reducedMotion = reducedMotion),
        label = "liquid_toggle_track_color"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (progress.value >= 0.5f) colors.checkedThumb else colors.uncheckedThumb,
        animationSpec = tokens.stateTween(reducedMotion = reducedMotion),
        label = "liquid_toggle_thumb_color"
    )

    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_TOGGLE_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val semanticsModifier = Modifier.semantics {
        role = Role.Switch
        toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
        onClick(label = if (checked) "Turn off" else "Turn on") {
            if (!enabled) return@onClick false
            val next = !latestChecked
            haptics.trigger(if (next) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
            latestOnCheckedChange(next)
            true
        }
    }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .then(semanticsModifier)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    haptics.trigger(HapticEvent.Press)
                    if (!latestReduced) {
                        scope.launch {
                            stretch.animateTo(
                                targetValue = 0.55f,
                                animationSpec = latestTokens.settleSpring(reducedMotion = false)
                            )
                        }
                    }

                    val paddingPx = size.height * 0.125f
                    val thumbDiameter = (size.height - paddingPx * 2f).coerceAtLeast(1f)
                    val travelPx = (size.width - paddingPx * 2f - thumbDiameter).coerceAtLeast(1f)

                    var totalDragX = 0f
                    var dragged = false
                    var lastSide = progress.value >= 0.5f
                    val startProgress = progress.value

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        val deltaX = change.positionChange().x
                        totalDragX += deltaX
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (!dragged && abs(totalDragX) > touchSlop) {
                            dragged = true
                            isDragging = true
                        }

                        if (dragged) {
                            change.consume()
                            val rawOffset = (startProgress - 0.5f) * travelPx + totalDragX
                            val bandedOffset = TactilePhysics.rubberBand(
                                offset = rawOffset,
                                limit = travelPx * 0.5f,
                                resistance = 0.45f
                            )
                            val nextProgress = ((bandedOffset / travelPx) + 0.5f).coerceIn(-0.12f, 1.12f)
                            val currentSide = nextProgress >= 0.5f
                            if (currentSide != lastSide) {
                                lastSide = currentSide
                                haptics.trigger(HapticEvent.Detent)
                            }
                            val speed = abs(velocityTracker.calculateVelocity().x)
                            val dynamicStretch = (0.45f + TactilePhysics.computeStretchFactor(speed, maxStretch = 0.55f))
                                .coerceIn(0f, 1f)

                            scope.launch {
                                progress.snapTo(nextProgress)
                                if (!latestReduced) {
                                    stretch.snapTo(dynamicStretch)
                                }
                            }
                        }
                    }

                    val releaseVelocityX = velocityTracker.calculateVelocity().x
                    val nextChecked = if (dragged) {
                        TactilePhysics.resolveFlingToggleTarget(
                            progress = progress.value,
                            velocityPxPerSec = releaseVelocityX
                        )
                    } else {
                        !latestChecked
                    }

                    isDragging = false
                    if (nextChecked != latestChecked) {
                        haptics.trigger(if (nextChecked) HapticEvent.ToggleOn else HapticEvent.ToggleOff)
                        latestOnCheckedChange(nextChecked)
                    } else {
                        haptics.trigger(HapticEvent.Snap)
                    }

                    scope.launch {
                        val target = if (nextChecked) 1f else 0f
                        if (latestReduced) {
                            progress.snapTo(target)
                            stretch.snapTo(0f)
                        } else {
                            launch {
                                progress.animateTo(
                                    targetValue = target,
                                    animationSpec = latestTokens.interactiveSpring(reducedMotion = false)
                                )
                            }
                            launch {
                                stretch.animateTo(
                                    targetValue = 0f,
                                    animationSpec = latestTokens.settleSpring(reducedMotion = false)
                                )
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val clampedProgress = progress.value.coerceIn(0f, 1f)
            val cornerPx = cornerRadius.toPx().coerceIn(2f, size.minDimension / 2f)
            val blendedTrack = lerp(colors.uncheckedTrack, colors.checkedTrack, clampedProgress)
            val finalTrack = lerp(trackColor, blendedTrack, 0.5f)
            val finalThumb = lerp(thumbColor, lerp(colors.uncheckedThumb, colors.checkedThumb, clampedProgress), 0.5f)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null && !reducedMotion) {
                agslShader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                agslShader.setFloatUniform("uProgress", progress.value)
                agslShader.setFloatUniform("uStretch", stretch.value)
                agslShader.setFloatUniform("uCornerRadius", cornerPx)
                agslShader.setFloatUniform("uTrackColor", finalTrack.red, finalTrack.green, finalTrack.blue, finalTrack.alpha)
                agslShader.setFloatUniform("uThumbColor", finalThumb.red, finalThumb.green, finalThumb.blue, finalThumb.alpha)
                agslShader.setFloatUniform("uRimColor", colors.border.red, colors.border.green, colors.border.blue, 0.85f)
                drawRect(brush = ShaderBrush(agslShader))
            } else {
                drawFallbackLiquidToggle(
                    progress = progress.value,
                    stretch = if (reducedMotion) 0f else stretch.value,
                    cornerPx = cornerPx,
                    trackColor = finalTrack,
                    thumbColor = finalThumb,
                    borderColor = colors.border
                )
            }
        }
    }
}

private fun DrawScope.drawFallbackLiquidToggle(
    progress: Float,
    stretch: Float,
    cornerPx: Float,
    trackColor: Color,
    thumbColor: Color,
    borderColor: Color
) {
    val trackCorner = CornerRadius(cornerPx, cornerPx)
    drawRoundRect(
        color = trackColor,
        cornerRadius = trackCorner
    )
    drawRoundRect(
        color = borderColor.copy(alpha = 0.85f),
        cornerRadius = trackCorner,
        style = Stroke(width = 1.dp.toPx())
    )

    val padding = size.height * 0.125f
    val thumbH = (size.height - padding * 2f).coerceAtLeast(4f)
    val thumbW = thumbH * (1f + stretch * 0.34f)
    val travel = (size.width - padding * 2f - thumbH).coerceAtLeast(1f)
    val centerX = padding + thumbH / 2f + progress * travel
    val centerY = size.height / 2f

    // Subtle bezier liquid neck on API 24-32 while crossing mid-track.
    val clamped = progress.coerceIn(0f, 1f)
    val midActivity = kotlin.math.sin(clamped * kotlin.math.PI.toFloat())
    if (midActivity > 0.08f) {
        val anchorX = if (clamped < 0.5f) (padding + thumbH / 2f) else (size.width - padding - thumbH / 2f)
        val neckHalfH = thumbH * (0.16f + 0.14f * midActivity)
        val path = Path().apply {
            moveTo(anchorX, centerY - neckHalfH * 0.5f)
            quadraticTo((anchorX + centerX) / 2f, centerY, centerX, centerY - thumbH * 0.36f)
            lineTo(centerX, centerY + thumbH * 0.36f)
            quadraticTo((anchorX + centerX) / 2f, centerY, anchorX, centerY + neckHalfH * 0.5f)
            close()
        }
        drawPath(path = path, color = thumbColor.copy(alpha = 0.72f * midActivity))
    }

    val thumbCornerPx = (cornerPx * 0.88f).coerceAtMost(thumbH / 2f)
    drawRoundRect(
        color = thumbColor,
        topLeft = Offset(centerX - thumbW / 2f, centerY - thumbH / 2f),
        size = Size(thumbW, thumbH),
        cornerRadius = CornerRadius(thumbCornerPx, thumbCornerPx)
    )
}

@Preview(name = "LiquidToggle Light", showBackground = true)
@Preview(name = "LiquidToggle Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Preview(name = "LiquidToggle Large Font", fontScale = 1.4f, showBackground = true)
@Composable
private fun LiquidTogglePreview() {
    NehalTheme {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LiquidToggle(checked = false, onCheckedChange = {})
            LiquidToggle(checked = true, onCheckedChange = {})
        }
    }
}
