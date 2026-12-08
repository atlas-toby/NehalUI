package com.example.nehalui.bench

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.nehal.ui.components.LiquidToggle
import dev.nehal.ui.components.MagneticSegmentPicker
import dev.nehal.ui.components.theme.NehalThemeDefaults
import dev.nehal.ui.components.theme.NehalThemeToggle
import dev.nehal.ui.haptics.HapticEvent
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.haptics.rememberNehalHaptics
import dev.nehal.ui.motion.MotionPersonality
import dev.nehal.ui.motion.MotionTokens
import dev.nehal.ui.motion.tactilePress
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive NehalUI Showcase & "The Bench" playground screen.
 *
 * Allows live gesture testing, real-time spring physics tuning, haptic profile switching,
 * misty-ink theme shader toggling, and instant Kotlin code export.
 */
@Composable
fun NehalShowcaseScreen(
    isDark: Boolean,
    onToggleTheme: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NehalThemeDefaults.colors
    val context = LocalContext.current

    var activeComponentIndex by remember { mutableIntStateOf(0) }
    val activeComponent = ShowcaseComponent.entries[activeComponentIndex]

    // Interactive component demo states
    var toggleChecked by remember { mutableStateOf(true) }
    var demoSegmentIndex by remember { mutableIntStateOf(1) }

    // Live Bench parameters
    var activePersonality by remember { mutableStateOf(MotionPersonality.Snappy) }
    var dampingRatio by remember { mutableFloatStateOf(MotionTokens.fromPersonality(MotionPersonality.Snappy).springDampingRatio) }
    var stiffness by remember { mutableFloatStateOf(MotionTokens.fromPersonality(MotionPersonality.Snappy).springStiffness) }
    var stateDuration by remember { mutableFloatStateOf(MotionTokens.fromPersonality(MotionPersonality.Snappy).stateDurationMillis.toFloat()) }
    var cornerRadius by remember { mutableFloatStateOf(18f) }
    var hapticProfile by remember { mutableStateOf(NehalHapticProfile.Crisp) }

    var copiedBanner by remember { mutableStateOf(false) }
    val haptics = rememberNehalHaptics(hapticProfile)

    LaunchedEffect(copiedBanner) {
        if (copiedBanner) {
            delay(1600)
            copiedBanner = false
        }
    }

    val liveTokens = remember(dampingRatio, stiffness, stateDuration) {
        MotionTokens(
            springDampingRatio = dampingRatio,
            springStiffness = stiffness,
            stateDurationMillis = stateDuration.roundToInt()
        )
    }

    val generatedCode = remember(activeComponent, liveTokens, cornerRadius, hapticProfile) {
        BenchCodeGenerator.generate(
            component = activeComponent,
            tokens = liveTokens,
            cornerRadiusDp = cornerRadius.roundToInt(),
            hapticProfile = hapticProfile
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Studio header with AGSL misty-ink theme toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "NehalUI",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                Text(
                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "v0.1.0 // AGSL SHADER READY"
                    } else {
                        "v0.1.0 // CANVAS FALLBACK"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }

            NehalThemeToggle(
                isDark = isDark,
                onToggle = onToggleTheme,
                hapticProfile = hapticProfile
            )
        }

        // Component catalog selector (dogfooding MagneticSegmentPicker)
        MagneticSegmentPicker(
            items = ShowcaseComponent.entries.map { it.title },
            selectedIndex = activeComponentIndex,
            onSelectedIndexChange = { activeComponentIndex = it },
            hapticProfile = hapticProfile
        )

        // Interactive Stage
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.hairline, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE STAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
                Text(
                    text = when (activeComponent) {
                        ShowcaseComponent.LiquidToggle -> if (toggleChecked) "STATE: ON" else "STATE: OFF"
                        ShowcaseComponent.MagneticSegmentPicker -> "INDEX: $demoSegmentIndex"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.ink
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.canvas.copy(alpha = 0.65f))
                    .border(1.dp, colors.hairline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                when (activeComponent) {
                    ShowcaseComponent.LiquidToggle -> {
                        LiquidToggle(
                            checked = toggleChecked,
                            onCheckedChange = { toggleChecked = it },
                            tokens = liveTokens,
                            hapticProfile = hapticProfile,
                            cornerRadius = cornerRadius.roundToInt().dp,
                            width = 88.dp,
                            height = 48.dp
                        )
                    }

                    ShowcaseComponent.MagneticSegmentPicker -> {
                        MagneticSegmentPicker(
                            items = listOf("Draft", "Motion", "Ship"),
                            selectedIndex = demoSegmentIndex,
                            onSelectedIndexChange = { demoSegmentIndex = it },
                            tokens = liveTokens,
                            hapticProfile = hapticProfile,
                            cornerRadius = cornerRadius.roundToInt().dp
                        )
                    }
                }
            }

            Text(
                text = when (activeComponent) {
                    ShowcaseComponent.LiquidToggle ->
                        "Tap, press and hold to stretch, drag past edges for rubber-banding, or flick to fling."
                    ShowcaseComponent.MagneticSegmentPicker ->
                        "Tap any tab or scrub continuously across segments to feel magnetic stretch and detents."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted
            )
        }

        // The Bench: Live Physics & Geometry Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.hairline, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "THE BENCH",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )

            // Motion personality quick presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MotionPersonality.entries.forEach { personality ->
                    val selected = activePersonality == personality
                    StudioChip(
                        label = personality.name,
                        selected = selected,
                        onClick = {
                            activePersonality = personality
                            val preset = MotionTokens.fromPersonality(personality)
                            dampingRatio = preset.springDampingRatio
                            stiffness = preset.springStiffness
                            stateDuration = preset.stateDurationMillis.toFloat()
                            haptics.trigger(HapticEvent.Snap)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            BenchSliderRow(
                label = "Damping Ratio",
                valueText = String.format(Locale.US, "%.2f", dampingRatio),
                value = dampingRatio,
                valueRange = 0.30f..1.00f,
                onValueChange = { dampingRatio = it }
            )

            BenchSliderRow(
                label = "Stiffness",
                valueText = "${stiffness.roundToInt()}",
                value = stiffness,
                valueRange = 150f..1200f,
                onValueChange = { stiffness = it }
            )

            BenchSliderRow(
                label = "State Duration",
                valueText = "${stateDuration.roundToInt()} ms",
                value = stateDuration,
                valueRange = 80f..600f,
                onValueChange = { stateDuration = it }
            )

            BenchSliderRow(
                label = "Corner Radius",
                valueText = "${cornerRadius.roundToInt()} dp",
                value = cornerRadius,
                valueRange = 4f..24f,
                onValueChange = { cornerRadius = it }
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "HAPTIC PROFILE",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NehalHapticProfile.entries.forEach { profile ->
                    StudioChip(
                        label = profile.name,
                        selected = hapticProfile == profile,
                        onClick = {
                            hapticProfile = profile
                            if (profile != NehalHapticProfile.Off) {
                                haptics.trigger(HapticEvent.Tick)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live Kotlin Code Output Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.codeBackground)
                .border(1.dp, colors.hairline, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "KOTLIN // LIVE SNIPPET",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.codeInk.copy(alpha = 0.65f)
                )

                Box(
                    modifier = Modifier
                        .tactilePress()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.codeInk)
                        .clickable {
                            copyToClipboard(context, "NehalUI ${activeComponent.title}", generatedCode)
                            haptics.trigger(HapticEvent.Confirm)
                            copiedBanner = true
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (copiedBanner) "COPIED" else "COPY CODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.codeBackground
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                Text(
                    text = generatedCode,
                    color = colors.codeInk,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StudioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NehalThemeDefaults.colors
    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .tactilePress()
            .clip(shape)
            .background(if (selected) colors.accent else colors.surfaceElevated)
            .border(1.dp, if (selected) colors.accent else colors.hairline, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.onAccent else colors.ink
        )
    }
}

@Composable
private fun BenchSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = NehalThemeDefaults.colors
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkMuted
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.track
            )
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}
