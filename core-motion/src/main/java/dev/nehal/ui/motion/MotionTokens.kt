package dev.nehal.ui.motion

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

/**
 * High-level motion personalities that define the physical feel of NehalUI components.
 */
enum class MotionPersonality {
    /** Fast response with tight, controlled overshoot. Default studio feel. */
    Snappy,

    /** Bouncy, energetic spring response with wider tactile feedback. */
    Playful,

    /** Gentle, unhurried settling suited for editorial and calm surfaces. */
    Calm,

    /** High stiffness and near-zero bounce for precision instrument controls. */
    Crisp
}

/**
 * Shared physics and timing tokens for NehalUI's hybrid motion engine.
 *
 * Interactive gestures (drag, fling, press, magnetic pull) consume [springDampingRatio]
 * and [springStiffness], while discrete state transitions consume [stateDurationMillis]
 * and [stateEasing].
 *
 * @property springDampingRatio Spring damping ratio used for interactive physics (typically 0.35f..1.0f).
 * @property springStiffness Spring stiffness used for interactive physics (typically 150f..1200f).
 * @property stateDurationMillis Duration in milliseconds for discrete state/color transitions.
 * @property themeTransitionDurationMillis Duration in milliseconds for full-screen theme shader sweeps.
 * @property pressScale Target scale factor while a tactile control is pressed.
 * @property magneticPullFactor Fraction of pointer offset translated into magnetic follow.
 * @property stateEasing Easing curve for token-driven state transitions.
 */
@Immutable
data class MotionTokens(
    val springDampingRatio: Float = 0.68f,
    val springStiffness: Float = 620f,
    val stateDurationMillis: Int = 220,
    val themeTransitionDurationMillis: Int = 800,
    val pressScale: Float = 0.95f,
    val magneticPullFactor: Float = 0.26f,
    val stateEasing: Easing = NehalEasings.TactileSettle
) {
    /**
     * Builds a [SpringSpec] for gesture-driven animations (thumb snap, magnetic release, drag settle).
     */
    fun <T> interactiveSpring(
        reducedMotion: Boolean = false,
        visibilityThreshold: T? = null
    ): SpringSpec<T> {
        if (reducedMotion) {
            return spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessHigh,
                visibilityThreshold = visibilityThreshold
            )
        }
        return spring(
            dampingRatio = springDampingRatio.coerceIn(0.25f, 1.0f),
            stiffness = springStiffness.coerceIn(80f, 2000f),
            visibilityThreshold = visibilityThreshold
        )
    }

    /**
     * Builds a critically-damped [SpringSpec] for micro-presses and secondary layout settles.
     */
    fun <T> settleSpring(
        reducedMotion: Boolean = false,
        visibilityThreshold: T? = null
    ): SpringSpec<T> {
        val damping = if (reducedMotion) Spring.DampingRatioNoBouncy else (springDampingRatio + 0.14f).coerceIn(0.65f, 1.0f)
        val stiffness = if (reducedMotion) Spring.StiffnessHigh else (springStiffness * 1.15f).coerceIn(120f, 2200f)
        return spring(
            dampingRatio = damping,
            stiffness = stiffness,
            visibilityThreshold = visibilityThreshold
        )
    }

    /**
     * Builds a [TweenSpec] for discrete color, alpha, or state transitions.
     */
    fun <T> stateTween(
        reducedMotion: Boolean = false,
        durationOverrideMillis: Int? = null,
        easingOverride: Easing? = null
    ): TweenSpec<T> {
        val duration = if (reducedMotion) 0 else (durationOverrideMillis ?: stateDurationMillis).coerceAtLeast(0)
        return tween(
            durationMillis = duration,
            easing = easingOverride ?: stateEasing
        )
    }

    companion object {
        /**
         * Returns the curated [MotionTokens] preset for the given [MotionPersonality].
         */
        fun fromPersonality(personality: MotionPersonality): MotionTokens = when (personality) {
            MotionPersonality.Snappy -> MotionTokens(
                springDampingRatio = 0.68f,
                springStiffness = 620f,
                stateDurationMillis = 220,
                themeTransitionDurationMillis = 800,
                pressScale = 0.95f,
                magneticPullFactor = 0.26f,
                stateEasing = NehalEasings.TactileSettle
            )

            MotionPersonality.Playful -> MotionTokens(
                springDampingRatio = 0.48f,
                springStiffness = 380f,
                stateDurationMillis = 320,
                themeTransitionDurationMillis = 880,
                pressScale = 0.92f,
                magneticPullFactor = 0.36f,
                stateEasing = NehalEasings.EmphasizedOut
            )

            MotionPersonality.Calm -> MotionTokens(
                springDampingRatio = 0.86f,
                springStiffness = 260f,
                stateDurationMillis = 380,
                themeTransitionDurationMillis = 960,
                pressScale = 0.97f,
                magneticPullFactor = 0.18f,
                stateEasing = NehalEasings.EmphasizedOut
            )

            MotionPersonality.Crisp -> MotionTokens(
                springDampingRatio = 0.92f,
                springStiffness = 850f,
                stateDurationMillis = 160,
                themeTransitionDurationMillis = 640,
                pressScale = 0.96f,
                magneticPullFactor = 0.14f,
                stateEasing = NehalEasings.TactileSettle
            )
        }
    }
}
