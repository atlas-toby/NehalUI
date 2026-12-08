package dev.nehal.ui.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Global runtime motion configuration provided down the Compose tree.
 *
 * @property tokens Active physics and timing tokens.
 * @property reducedMotion When true, components degrade springs and shaders to minimal transitions.
 */
@Immutable
data class NehalMotionConfig(
    val tokens: MotionTokens = MotionTokens.fromPersonality(MotionPersonality.Snappy),
    val reducedMotion: Boolean = false
)

/**
 * CompositionLocal holding the active [NehalMotionConfig].
 */
val LocalNehalMotionConfig = compositionLocalOf { NehalMotionConfig() }

/**
 * Reads Android's system `ANIMATOR_DURATION_SCALE` setting to determine whether the user
 * requested reduced motion / disabled system animations.
 */
fun isSystemReducedMotionEnabled(context: Context): Boolean = runCatching {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    scale <= 0.01f
}.getOrDefault(false)

/**
 * Remembers whether reduced motion is enabled on the current Android device.
 */
@Composable
fun rememberSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isSystemReducedMotionEnabled(context) }
}

/**
 * Provides [MotionTokens] and automatic system reduced-motion detection to NehalUI components.
 */
@Composable
fun ProvideNehalMotionConfig(
    tokens: MotionTokens = MotionTokens.fromPersonality(MotionPersonality.Snappy),
    respectSystemReducedMotion: Boolean = true,
    reducedMotionOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemReduced = if (respectSystemReducedMotion) rememberSystemReducedMotion() else false
    val resolvedReduced = reducedMotionOverride ?: systemReduced
    val config = remember(tokens, resolvedReduced) {
        NehalMotionConfig(tokens = tokens, reducedMotion = resolvedReduced)
    }
    CompositionLocalProvider(LocalNehalMotionConfig provides config, content = content)
}
