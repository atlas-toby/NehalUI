package dev.nehal.ui.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import kotlin.math.pow

/**
 * Curated easing curves used across NehalUI state transitions and shader reveals.
 */
object NehalEasings {

    /**
     * Signature asymmetric wave easing inspired by organic ink/mist reveals.
     * Builds tension slowly through the first 25% of the curve, then sweeps cleanly
     * into place with a smooth high-order deceleration tail.
     */
    val SnapWave: Easing = Easing { fraction ->
        val x = fraction.coerceIn(0f, 1f)
        if (x < 0.25f) {
            val u = x / 0.25f
            0.16f * u * u * u
        } else {
            val u = (x - 0.25f) / 0.75f
            0.16f + 0.84f * (1f - (1f - u).pow(4.2f))
        }
    }

    /** Fast launch with an extended, calm landing. Ideal for panel and surface transitions. */
    val EmphasizedOut: Easing = CubicBezierEasing(0.05f, 0.70f, 0.10f, 1.00f)

    /** Balanced ease-out curve for micro-interactions and color interpolations. */
    val TactileSettle: Easing = CubicBezierEasing(0.22f, 1.00f, 0.36f, 1.00f)

    /** Sharp exit curve for dismissing overlays or swapping outgoing glyphs. */
    val CrispIn: Easing = CubicBezierEasing(0.40f, 0.00f, 1.00f, 1.00f)
}
