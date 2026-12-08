package com.example.nehalui.bench

import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.motion.MotionTokens
import java.util.Locale

enum class ShowcaseComponent(val title: String) {
    LiquidToggle("LiquidToggle"),
    MagneticSegmentPicker("SegmentPicker")
}

/**
 * Generates copy-pasteable Kotlin/Compose code matching the live Bench parameters.
 */
object BenchCodeGenerator {

    fun generate(
        component: ShowcaseComponent,
        tokens: MotionTokens,
        cornerRadiusDp: Int,
        hapticProfile: NehalHapticProfile
    ): String {
        val damping = String.format(Locale.US, "%.2ff", tokens.springDampingRatio)
        val stiffness = String.format(Locale.US, "%.0ff", tokens.springStiffness)
        val duration = tokens.stateDurationMillis
        val haptic = "NehalHapticProfile.${hapticProfile.name}"

        return when (component) {
            ShowcaseComponent.LiquidToggle -> """
                |var checked by remember { mutableStateOf(true) }
                |
                |LiquidToggle(
                |    checked = checked,
                |    onCheckedChange = { checked = it },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |    tokens = MotionTokens(
                |        springDampingRatio = $damping,
                |        springStiffness = $stiffness,
                |        stateDurationMillis = $duration
                |    )
                |)
            """.trimMargin()

            ShowcaseComponent.MagneticSegmentPicker -> """
                |var selected by remember { mutableIntStateOf(0) }
                |
                |MagneticSegmentPicker(
                |    items = listOf("Draft", "Motion", "Ship"),
                |    selectedIndex = selected,
                |    onSelectedIndexChange = { selected = it },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |    tokens = MotionTokens(
                |        springDampingRatio = $damping,
                |        springStiffness = $stiffness,
                |        stateDurationMillis = $duration
                |    )
                |)
            """.trimMargin()
        }
    }
}
