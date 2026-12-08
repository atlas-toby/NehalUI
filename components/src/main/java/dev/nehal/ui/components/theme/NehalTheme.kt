package dev.nehal.ui.components.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.ProvideNehalHapticProfile
import dev.nehal.ui.motion.MotionPersonality
import dev.nehal.ui.motion.MotionTokens
import dev.nehal.ui.motion.ProvideNehalMotionConfig

/**
 * Neutral high-contrast studio palette designed to keep physical motion front and center.
 */
@Immutable
data class NehalColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val track: Color,
    val trackActive: Color,
    val thumb: Color,
    val thumbActive: Color,
    val ink: Color,
    val inkMuted: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val codeBackground: Color,
    val codeInk: Color
) {
    companion object {
        /** Warm studio paper light palette matching Nehal's daylight canvas. */
        val StudioLight = NehalColors(
            isDark = false,
            canvas = Color(0xFFF4F1EA),
            surface = Color(0xFFFCFBF8),
            surfaceElevated = Color(0xFFEBE6DC),
            track = Color(0xFFDDD8CE),
            trackActive = Color(0xFF141316),
            thumb = Color(0xFFFCFBF8),
            thumbActive = Color(0xFFF4F1EA),
            ink = Color(0xFF111113),
            inkMuted = Color(0xFF5D5A54),
            hairline = Color(0xFFD2CCC0),
            accent = Color(0xFF111113),
            onAccent = Color(0xFFF4F1EA),
            codeBackground = Color(0xFF161519),
            codeInk = Color(0xFFECE9E1)
        )

        /** Deep obsidian dark palette matching Nehal's night canvas. */
        val StudioDark = NehalColors(
            isDark = true,
            canvas = Color(0xFF0C0B0D),
            surface = Color(0xFF161519),
            surfaceElevated = Color(0xFF212026),
            track = Color(0xFF27262D),
            trackActive = Color(0xFFF4F1EA),
            thumb = Color(0xFFD6D2C9),
            thumbActive = Color(0xFF0C0B0D),
            ink = Color(0xFFF4F1EA),
            inkMuted = Color(0xFFA09C94),
            hairline = Color(0xFF2C2B33),
            accent = Color(0xFFF4F1EA),
            onAccent = Color(0xFF0C0B0D),
            codeBackground = Color(0xFF111014),
            codeInk = Color(0xFFE6E3DB)
        )

        /**
         * Linearly interpolates between [StudioLight] and [StudioDark] for synchronized
         * shader-driven theme transitions.
         */
        fun lerpStudio(fraction: Float): NehalColors {
            val t = fraction.coerceIn(0f, 1f)
            return NehalColors(
                isDark = t >= 0.5f,
                canvas = lerp(StudioLight.canvas, StudioDark.canvas, t),
                surface = lerp(StudioLight.surface, StudioDark.surface, t),
                surfaceElevated = lerp(StudioLight.surfaceElevated, StudioDark.surfaceElevated, t),
                track = lerp(StudioLight.track, StudioDark.track, t),
                trackActive = lerp(StudioLight.trackActive, StudioDark.trackActive, t),
                thumb = lerp(StudioLight.thumb, StudioDark.thumb, t),
                thumbActive = lerp(StudioLight.thumbActive, StudioDark.thumbActive, t),
                ink = lerp(StudioLight.ink, StudioDark.ink, t),
                inkMuted = lerp(StudioLight.inkMuted, StudioDark.inkMuted, t),
                hairline = lerp(StudioLight.hairline, StudioDark.hairline, t),
                accent = lerp(StudioLight.accent, StudioDark.accent, t),
                onAccent = lerp(StudioLight.onAccent, StudioDark.onAccent, t),
                codeBackground = lerp(StudioLight.codeBackground, StudioDark.codeBackground, t),
                codeInk = lerp(StudioLight.codeInk, StudioDark.codeInk, t)
            )
        }
    }
}

val LocalNehalColors = compositionLocalOf { NehalColors.StudioLight }

private val NehalTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

/**
 * Root theme composable for NehalUI.
 *
 * Bridges NehalUI's monochrome studio palette into Material 3's [MaterialTheme]
 * while providing [MotionTokens] and [NehalHapticProfile] down the tree.
 */
@Composable
fun NehalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeProgress: Float = if (darkTheme) 1f else 0f,
    motionTokens: MotionTokens = MotionTokens.fromPersonality(MotionPersonality.Snappy),
    hapticProfile: NehalHapticProfile = NehalHapticProfile.Crisp,
    respectSystemReducedMotion: Boolean = true,
    content: @Composable () -> Unit
) {
    val nehalColors = NehalColors.lerpStudio(themeProgress)
    val materialScheme = if (nehalColors.isDark) {
        darkColorScheme(
            primary = nehalColors.accent,
            onPrimary = nehalColors.onAccent,
            background = nehalColors.canvas,
            onBackground = nehalColors.ink,
            surface = nehalColors.surface,
            onSurface = nehalColors.ink,
            surfaceVariant = nehalColors.surfaceElevated,
            onSurfaceVariant = nehalColors.inkMuted,
            outline = nehalColors.hairline
        )
    } else {
        lightColorScheme(
            primary = nehalColors.accent,
            onPrimary = nehalColors.onAccent,
            background = nehalColors.canvas,
            onBackground = nehalColors.ink,
            surface = nehalColors.surface,
            onSurface = nehalColors.ink,
            surfaceVariant = nehalColors.surfaceElevated,
            onSurfaceVariant = nehalColors.inkMuted,
            outline = nehalColors.hairline
        )
    }

    ProvideNehalMotionConfig(
        tokens = motionTokens,
        respectSystemReducedMotion = respectSystemReducedMotion
    ) {
        ProvideNehalHapticProfile(profile = hapticProfile) {
            CompositionLocalProvider(LocalNehalColors provides nehalColors) {
                MaterialTheme(
                    colorScheme = materialScheme,
                    typography = NehalTypography,
                    content = content
                )
            }
        }
    }
}

/**
 * Convenience accessor for the active [NehalColors].
 */
object NehalThemeDefaults {
    val colors: NehalColors
        @Composable get() = LocalNehalColors.current
}
