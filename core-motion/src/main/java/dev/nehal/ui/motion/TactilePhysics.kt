package dev.nehal.ui.motion

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Pure Kotlin physics utilities powering tactile drag, rubber-banding, squash/stretch,
 * and velocity-based fling projection across NehalUI.
 */
object TactilePhysics {

    /**
     * Applies asymptotic rubber-band resistance when [offset] exceeds [limit].
     *
     * Inside `[-limit, limit]`, [offset] passes through unchanged. Beyond [limit],
     * excess displacement decays smoothly so controls feel physically tethered.
     */
    fun rubberBand(offset: Float, limit: Float, resistance: Float = 0.55f): Float {
        if (limit <= 0f) return 0f
        val magnitude = abs(offset)
        if (magnitude <= limit) return offset
        val overscroll = magnitude - limit
        val damped = (1f - (1f / ((overscroll * resistance / limit) + 1f))) * limit
        return sign(offset) * (limit + damped)
    }

    /**
     * Resolves the committed boolean state of a binary control (such as a toggle)
     * from its current normalized [progress] (`0f..1f`) and release [velocityPxPerSec].
     */
    fun resolveFlingToggleTarget(
        progress: Float,
        velocityPxPerSec: Float,
        velocityThresholdPxPerSec: Float = 420f
    ): Boolean {
        if (velocityPxPerSec > velocityThresholdPxPerSec) return true
        if (velocityPxPerSec < -velocityThresholdPxPerSec) return false
        return progress >= 0.5f
    }

    /**
     * Projects a segmented control's release index using both its normalized position
     * and horizontal release velocity.
     */
    fun resolveSegmentIndex(
        positionFraction: Float,
        velocityPxPerSec: Float,
        itemCount: Int,
        velocityBiasFactor: Float = 0.00022f
    ): Int {
        if (itemCount <= 1) return 0
        val maxIndex = itemCount - 1
        val rawIndex = positionFraction.coerceIn(0f, 1f) * maxIndex
        val projected = rawIndex + (velocityPxPerSec * velocityBiasFactor)
        return projected.roundToInt().coerceIn(0, maxIndex)
    }

    /**
     * Maps instantaneous pointer velocity to a bounded squash-and-stretch factor (`0f..maxStretch`).
     */
    fun computeStretchFactor(
        velocityPxPerSec: Float,
        maxStretch: Float = 0.24f,
        velocityReference: Float = 2200f
    ): Float {
        if (velocityReference <= 0f || maxStretch <= 0f) return 0f
        val normalized = (abs(velocityPxPerSec) / velocityReference).coerceIn(0f, 1f)
        // Quadratic ease-out so gentle drags feel alive without clipping harshly.
        val eased = 1f - (1f - normalized) * (1f - normalized)
        return eased * maxStretch
    }
}
