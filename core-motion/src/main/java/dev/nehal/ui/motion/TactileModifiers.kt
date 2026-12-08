package dev.nehal.ui.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

/**
 * Low-level Layer 1 modifier that applies spring-driven tactile compression on press.
 * Automatically honors [LocalNehalMotionConfig] and system reduced-motion settings.
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    tokens: MotionTokens? = null,
    onPressChanged: ((Boolean) -> Unit)? = null
): Modifier = composed {
    val config = LocalNehalMotionConfig.current
    val resolvedTokens = tokens ?: config.tokens
    var pressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !config.reducedMotion) resolvedTokens.pressScale else 1f,
        animationSpec = resolvedTokens.settleSpring(reducedMotion = config.reducedMotion),
        label = "nehal_tactile_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChanged?.invoke(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChanged?.invoke(false)
                }
            }
        }
}

/**
 * Low-level Layer 1 modifier that gently pulls a surface toward the user's touch point
 * with rubber-banded displacement and snaps it back elastically on release.
 */
fun Modifier.magneticPull(
    enabled: Boolean = true,
    maxOffsetPx: Float = 16f,
    tokens: MotionTokens? = null
): Modifier = composed {
    val config = LocalNehalMotionConfig.current
    val resolvedTokens = tokens ?: config.tokens
    val scope = rememberCoroutineScope()
    val translation = remember { Animatable(Offset.Zero, Offset.VectorConverter) }

    this
        .graphicsLayer {
            translationX = translation.value.x
            translationY = translation.value.y
        }
        .pointerInput(enabled, maxOffsetPx, config.reducedMotion, resolvedTokens) {
            if (!enabled || config.reducedMotion) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val initialDelta = (down.position - center) * resolvedTokens.magneticPullFactor
                    val clampedInitial = Offset(
                        TactilePhysics.rubberBand(initialDelta.x, maxOffsetPx),
                        TactilePhysics.rubberBand(initialDelta.y, maxOffsetPx)
                    )
                    scope.launch {
                        translation.animateTo(
                            targetValue = clampedInitial,
                            animationSpec = resolvedTokens.settleSpring(reducedMotion = false)
                        )
                    }

                    var activePointer = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == activePointer } ?: break
                        if (!change.pressed) break
                        val delta = (change.position - center) * resolvedTokens.magneticPullFactor
                        val target = Offset(
                            TactilePhysics.rubberBand(delta.x, maxOffsetPx),
                            TactilePhysics.rubberBand(delta.y, maxOffsetPx)
                        )
                        scope.launch { translation.snapTo(target) }
                    }

                    scope.launch {
                        translation.animateTo(
                            targetValue = Offset.Zero,
                            animationSpec = resolvedTokens.interactiveSpring(reducedMotion = false)
                        )
                    }
                }
            }
        }
}
