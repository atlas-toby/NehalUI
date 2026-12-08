package dev.nehal.ui.components.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import dev.nehal.ui.motion.LocalNehalMotionConfig
import dev.nehal.ui.motion.MotionPersonality
import dev.nehal.ui.motion.MotionTokens
import dev.nehal.ui.motion.NehalEasings
import dev.nehal.ui.motion.rememberSystemReducedMotion
import dev.nehal.ui.haptics.NehalHapticProfile
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/**
 * AGSL port of the domain-warped FBM misty-ink theme transition shader.
 *
 * Uses 4-octave rotated fractional Brownian motion, a 9-tap soft wavefront blur,
 * a subtle smoke rim along the active transition boundary, and micro-dithering to
 * prevent 8-bit color banding.
 */
private const val MIST_THEME_TRANSITION_AGSL = """
uniform float2 uRes;
uniform float2 uOrigin;
uniform float uTime;
uniform float uProgress;
uniform float3 uDayCol;
uniform float3 uNightCol;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float amp = 0.52;
    float2x2 rot = float2x2(0.80, -0.60, 0.60, 0.80);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.02 + float2(13.4, 7.8);
        amp *= 0.5;
    }
    return v;
}

float transitionMaskAt(float2 uv, float aspect, float prog) {
    float2 delta = (uv - uOrigin) * float2(aspect, 1.0);
    float dist = length(delta);

    float2 warp = float2(
        fbm(uv * 2.4 + float2(uTime * 0.08, -uTime * 0.06)),
        fbm(uv * 2.4 + float2(4.7 - uTime * 0.07, 1.9 + uTime * 0.06))
    );
    float cloud = fbm(uv * 3.3 + warp * 1.3);

    float maxDist = length(float2(aspect, 1.0)) + 0.52;
    float front = prog * (maxDist + 0.42) - 0.22;
    float softEdge = 0.34;

    return clamp(1.0 - smoothstep(front - softEdge, front + softEdge, dist + (cloud - 0.5) * 0.46), 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float2 safeRes = max(uRes, float2(1.0, 1.0));
    float2 uv = fragCoord / safeRes;
    float aspect = safeRes.x / safeRes.y;

    float blurSpread = 0.02 + sin(uProgress * 3.14159265) * 0.045;
    float2 offX = float2(blurSpread / max(1.0, aspect), 0.0);
    float2 offY = float2(0.0, blurSpread);

    float mask = transitionMaskAt(uv, aspect, uProgress) * 0.28;
    mask += transitionMaskAt(uv + offX, aspect, uProgress) * 0.12;
    mask += transitionMaskAt(uv - offX, aspect, uProgress) * 0.12;
    mask += transitionMaskAt(uv + offY, aspect, uProgress) * 0.12;
    mask += transitionMaskAt(uv - offY, aspect, uProgress) * 0.12;
    mask += transitionMaskAt(uv + offX + offY, aspect, uProgress) * 0.06;
    mask += transitionMaskAt(uv - offX + offY, aspect, uProgress) * 0.06;
    mask += transitionMaskAt(uv + offX - offY, aspect, uProgress) * 0.06;
    mask += transitionMaskAt(uv - offX - offY, aspect, uProgress) * 0.06;

    mask *= smoothstep(0.0, 0.03, uProgress);
    if (uProgress > 0.996) {
        mask = 1.0;
    }

    float rimMist = mask * (1.0 - mask) * 4.0;
    float3 col = mix(uDayCol, uNightCol, mask);
    float3 smokeMid = mix(float3(0.42, 0.40, 0.38), float3(0.18, 0.17, 0.19), mask);
    col = mix(col, smokeMid, rimMist * 0.24);

    float dither = (hash(fragCoord + fract(uTime)) - 0.5) * 0.006;
    return half4(half3(clamp(col + dither, 0.0, 1.0)), 1.0);
}
"""

/**
 * State holder for the misty-ink [NehalThemeTransitionContainer].
 */
@Stable
class NehalThemeTransitionState(
    initialDark: Boolean
) {
    /** Whether the target theme is dark. */
    var isDark by mutableStateOf(initialDark)
        private set

    /** Normalized screen origin `(0..1, 0..1)` from which the theme mist radiates. */
    var origin by mutableStateOf(Offset(0.88f, 0.06f))
        private set

    /** Current animated progress (`0f` = light, `1f` = dark). */
    internal val progressAnimatable = Animatable(if (initialDark) 1f else 0f)

    /** Live shader progress in `0f..1f`. */
    val progress: Float
        get() = progressAnimatable.value

    /** True while a theme sweep is actively running. */
    var isAnimating by mutableStateOf(false)
        private set

    /** Triggers a theme toggle radiating from [normalizedOrigin]. */
    fun toggle(normalizedOrigin: Offset = origin) {
        setDark(!isDark, normalizedOrigin)
    }

    /** Transitions explicitly to [dark] radiating from [normalizedOrigin]. */
    fun setDark(dark: Boolean, normalizedOrigin: Offset = origin) {
        origin = Offset(
            normalizedOrigin.x.coerceIn(0f, 1f),
            normalizedOrigin.y.coerceIn(0f, 1f)
        )
        isDark = dark
    }

    internal fun markAnimating(active: Boolean) {
        isAnimating = active
    }
}

/**
 * Remembers a [NehalThemeTransitionState] initialized to [initialDark].
 */
@Composable
fun rememberNehalThemeTransitionState(
    initialDark: Boolean = false
): NehalThemeTransitionState = remember { NehalThemeTransitionState(initialDark) }

/**
 * Full-bleed theme transition host wrapping [NehalTheme].
 *
 * On Android 13+ (API 33+), renders a domain-warped AGSL RuntimeShader misty ink wave
 * expanding from the tapped toggle origin using [NehalEasings.SnapWave].
 * On Android 7–12 (API 24–32), falls back gracefully to a layered radial mist reveal.
 * Automatically switches instantaneously when system reduced motion is enabled.
 */
@Composable
fun NehalThemeTransitionContainer(
    state: NehalThemeTransitionState,
    modifier: Modifier = Modifier,
    motionTokens: MotionTokens = MotionTokens.fromPersonality(MotionPersonality.Snappy),
    hapticProfile: NehalHapticProfile = NehalHapticProfile.Crisp,
    respectSystemReducedMotion: Boolean = true,
    dayColor: Color = NehalColors.StudioLight.canvas,
    nightColor: Color = NehalColors.StudioDark.canvas,
    content: @Composable () -> Unit
) {
    val systemReduced = if (respectSystemReducedMotion) rememberSystemReducedMotion() else false
    var shaderTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.isDark, systemReduced, motionTokens.themeTransitionDurationMillis) {
        val target = if (state.isDark) 1f else 0f
        if (state.progressAnimatable.value == target) {
            state.markAnimating(false)
            return@LaunchedEffect
        }
        if (systemReduced) {
            state.progressAnimatable.snapTo(target)
            state.markAnimating(false)
            return@LaunchedEffect
        }
        state.markAnimating(true)
        try {
            state.progressAnimatable.animateTo(
                targetValue = target,
                animationSpec = tween(
                    durationMillis = motionTokens.themeTransitionDurationMillis,
                    easing = NehalEasings.SnapWave
                )
            )
        } finally {
            state.markAnimating(false)
        }
    }

    // Advance organic cloud drift only while the transition is actively animating (zero idle GPU work).
    LaunchedEffect(state.isAnimating, systemReduced) {
        if (!state.isAnimating || systemReduced) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (state.isAnimating) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    shaderTime += dt
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    NehalTheme(
        darkTheme = state.isDark,
        themeProgress = state.progress,
        motionTokens = motionTokens,
        hapticProfile = hapticProfile,
        respectSystemReducedMotion = respectSystemReducedMotion
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            MistThemeBackdrop(
                progress = state.progress,
                origin = state.origin,
                shaderTime = shaderTime,
                dayColor = dayColor,
                nightColor = nightColor,
                modifier = Modifier.fillMaxSize()
            )
            content()
        }
    }
}

@Composable
private fun MistThemeBackdrop(
    progress: Float,
    origin: Offset,
    shaderTime: Float,
    dayColor: Color,
    nightColor: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalNehalMotionConfig.current.reducedMotion
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !reducedMotion) {
        AgslMistBackdrop(
            progress = progress,
            origin = origin,
            shaderTime = shaderTime,
            dayColor = dayColor,
            nightColor = nightColor,
            modifier = modifier
        )
    } else {
        FallbackMistBackdrop(
            progress = progress,
            origin = origin,
            dayColor = dayColor,
            nightColor = nightColor,
            modifier = modifier
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslMistBackdrop(
    progress: Float,
    origin: Offset,
    shaderTime: Float,
    dayColor: Color,
    nightColor: Color,
    modifier: Modifier = Modifier
) {
    val runtimeShader = remember {
        runCatching { RuntimeShader(MIST_THEME_TRANSITION_AGSL) }.getOrNull()
    }
    if (runtimeShader == null) {
        FallbackMistBackdrop(
            progress = progress,
            origin = origin,
            dayColor = dayColor,
            nightColor = nightColor,
            modifier = modifier
        )
        return
    }
    Canvas(modifier = modifier) {
        if (progress <= 0.001f) {
            drawRect(color = dayColor)
            return@Canvas
        }
        if (progress >= 0.999f) {
            drawRect(color = nightColor)
            return@Canvas
        }
        runtimeShader.setFloatUniform("uRes", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        runtimeShader.setFloatUniform("uOrigin", origin.x, origin.y)
        runtimeShader.setFloatUniform("uTime", shaderTime)
        runtimeShader.setFloatUniform("uProgress", progress)
        runtimeShader.setFloatUniform("uDayCol", dayColor.red, dayColor.green, dayColor.blue)
        runtimeShader.setFloatUniform("uNightCol", nightColor.red, nightColor.green, nightColor.blue)
        drawRect(brush = ShaderBrush(runtimeShader))
    }
}

@Composable
private fun FallbackMistBackdrop(
    progress: Float,
    origin: Offset,
    dayColor: Color,
    nightColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (progress <= 0.001f) {
            drawRect(color = dayColor)
            return@Canvas
        }
        if (progress >= 0.999f) {
            drawRect(color = nightColor)
            return@Canvas
        }
        drawRect(color = dayColor)
        val center = Offset(size.width * origin.x, size.height * origin.y)
        val maxRadius = hypot(size.width, size.height) * 1.25f
        val radius = (maxRadius * progress).coerceAtLeast(1f)
        val mistAlpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f) * 0.28f
        val smokeRim = lerp(Color(0xFF6B6661), Color(0xFF2E2C30), progress).copy(alpha = mistAlpha)

        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to nightColor,
                    0.68f to nightColor,
                    0.86f to smokeRim,
                    1.0f to Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}
