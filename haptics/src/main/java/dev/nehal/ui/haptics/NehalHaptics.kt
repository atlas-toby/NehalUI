package dev.nehal.ui.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Intensity presets for built-in tactile haptic feedback across NehalUI controls.
 */
enum class NehalHapticProfile {
    /** Light clock-tick feedback suitable for frequent micro-interactions. */
    Subtle,

    /** Balanced mechanical click and toggle semantics. Default profile. */
    Crisp,

    /** Pronounced physical thump for high-emphasis commits and snaps. */
    Heavy,

    /** Disables all NehalUI haptic impulses. */
    Off
}

/**
 * Semantic interaction moments emitted by NehalUI components.
 */
enum class HapticEvent {
    /** Initial touch-down on a tactile control. */
    Press,

    /** Lightweight mechanical tick during scrubbing or hover transitions. */
    Tick,

    /** Crossing a discrete boundary such as a toggle midpoint or segment edge. */
    Detent,

    /** Binary switch transitioned into the ON state. */
    ToggleOn,

    /** Binary switch transitioned into the OFF state. */
    ToggleOff,

    /** Spring-snapped selection commit. */
    Snap,

    /** Positive action completion (e.g. code copied to clipboard). */
    Confirm,

    /** Boundary limit or rejected gesture feedback. */
    Reject
}

/**
 * CompositionLocal providing the default [NehalHapticProfile] for NehalUI components.
 */
val LocalNehalHapticProfile = compositionLocalOf { NehalHapticProfile.Crisp }

/**
 * Provides a default [NehalHapticProfile] to the composition subtree.
 */
@Composable
fun ProvideNehalHapticProfile(
    profile: NehalHapticProfile,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalNehalHapticProfile provides profile, content = content)
}

/**
 * Permission-free Android haptic dispatcher backed by [View.performHapticFeedback].
 *
 * Uses modern Android 11/14 semantic constants (`TOGGLE_ON`, `SEGMENT_TICK`, `CONFIRM`, `REJECT`)
 * where supported and falls back gracefully down to API 24.
 */
@Stable
class NehalHapticEngine(
    private val view: View,
    val profile: NehalHapticProfile
) {
    /**
     * Triggers the appropriate Android haptic constant for [event] under the active [profile].
     */
    fun trigger(event: HapticEvent) {
        if (profile == NehalHapticProfile.Off) return
        val constant = resolveConstant(event, profile)
        view.performHapticFeedback(constant)
    }

    internal companion object {
        fun resolveConstant(
            event: HapticEvent,
            profile: NehalHapticProfile,
            sdkInt: Int = Build.VERSION.SDK_INT
        ): Int {
            if (profile == NehalHapticProfile.Subtle) {
                return when (event) {
                    HapticEvent.Detent, HapticEvent.Tick ->
                        if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                        } else {
                            HapticFeedbackConstants.CLOCK_TICK
                        }
                    HapticEvent.Reject ->
                        if (sdkInt >= Build.VERSION_CODES.R) {
                            HapticFeedbackConstants.REJECT
                        } else {
                            HapticFeedbackConstants.LONG_PRESS
                        }
                    else -> HapticFeedbackConstants.CLOCK_TICK
                }
            }

            if (profile == NehalHapticProfile.Heavy) {
                return when (event) {
                    HapticEvent.Press, HapticEvent.Tick -> HapticFeedbackConstants.VIRTUAL_KEY
                    HapticEvent.Detent ->
                        if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            HapticFeedbackConstants.SEGMENT_TICK
                        } else {
                            HapticFeedbackConstants.CONTEXT_CLICK
                        }
                    HapticEvent.Confirm, HapticEvent.Snap, HapticEvent.ToggleOn ->
                        if (sdkInt >= Build.VERSION_CODES.R) {
                            HapticFeedbackConstants.CONFIRM
                        } else {
                            HapticFeedbackConstants.LONG_PRESS
                        }
                    HapticEvent.Reject ->
                        if (sdkInt >= Build.VERSION_CODES.R) {
                            HapticFeedbackConstants.REJECT
                        } else {
                            HapticFeedbackConstants.LONG_PRESS
                        }
                    HapticEvent.ToggleOff -> HapticFeedbackConstants.LONG_PRESS
                }
            }

            // Crisp (default)
            return when (event) {
                HapticEvent.Press -> HapticFeedbackConstants.CLOCK_TICK
                HapticEvent.Tick -> HapticFeedbackConstants.CLOCK_TICK
                HapticEvent.Detent ->
                    if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        HapticFeedbackConstants.SEGMENT_TICK
                    } else {
                        HapticFeedbackConstants.CLOCK_TICK
                    }
                HapticEvent.ToggleOn ->
                    if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        HapticFeedbackConstants.TOGGLE_ON
                    } else {
                        HapticFeedbackConstants.CONTEXT_CLICK
                    }
                HapticEvent.ToggleOff ->
                    if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        HapticFeedbackConstants.TOGGLE_OFF
                    } else {
                        HapticFeedbackConstants.CLOCK_TICK
                    }
                HapticEvent.Snap ->
                    if (sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        HapticFeedbackConstants.SEGMENT_TICK
                    } else {
                        HapticFeedbackConstants.CONTEXT_CLICK
                    }
                HapticEvent.Confirm ->
                    if (sdkInt >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.CONTEXT_CLICK
                    }
                HapticEvent.Reject ->
                    if (sdkInt >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.REJECT
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
            }
        }
    }
}

/**
 * Remembers a [NehalHapticEngine] bound to the current Compose [LocalView].
 */
@Composable
fun rememberNehalHaptics(
    profile: NehalHapticProfile = LocalNehalHapticProfile.current
): NehalHapticEngine {
    val view = LocalView.current
    return remember(view, profile) { NehalHapticEngine(view = view, profile = profile) }
}
