package com.example.nehalui.bench

import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.motion.MotionTokens
import java.util.Locale

enum class ShowcaseComponent(val title: String) {
    LiquidToggle("LiquidToggle"),
    MagneticSegmentPicker("SegmentPicker"),
    VoiceNote("VoiceNote"),
    RollingCounter("RollingCounter"),
    LabelInput("LabelInput"),
    SlideToConfirm("SlideToConfirm"),
    MorphSearchBar("Search"),
    GooeyCreateMenu("CreateMenu")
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
        val tokensBlock = """
            |    tokens = MotionTokens(
            |        springDampingRatio = $damping,
            |        springStiffness = $stiffness,
            |        stateDurationMillis = $duration
            |    )
        """.trimMargin()

        return when (component) {
            ShowcaseComponent.LiquidToggle -> """
                |var checked by remember { mutableStateOf(true) }
                |
                |LiquidToggle(
                |    checked = checked,
                |    onCheckedChange = { checked = it },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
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
                |$tokensBlock
                |)
            """.trimMargin()

            ShowcaseComponent.VoiceNote -> """
                |VoiceNote(
                |    barCount = 28,
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
                |)
            """.trimMargin()

            ShowcaseComponent.RollingCounter -> """
                |var count by remember { mutableIntStateOf(95) }
                |
                |RollingCounter(
                |    value = count,
                |    onValueChange = { count = it },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
                |)
            """.trimMargin()

            ShowcaseComponent.LabelInput -> """
                |var email by remember { mutableStateOf("") }
                |
                |LabelInput(
                |    value = email,
                |    onValueChange = { email = it },
                |    label = "Email",
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
                |)
            """.trimMargin()

            ShowcaseComponent.SlideToConfirm -> """
                |SlideToConfirm(
                |    promptText = "Slide to confirm",
                |    confirmedText = "Confirmed",
                |    onConfirm = { /* handle action */ },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
                |)
            """.trimMargin()

            ShowcaseComponent.MorphSearchBar -> """
                |var query by remember { mutableStateOf("") }
                |var expanded by remember { mutableStateOf(false) }
                |
                |MorphSearchBar(
                |    query = query,
                |    onQueryChange = { query = it },
                |    expanded = expanded,
                |    onExpandedChange = { expanded = it },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
                |)
            """.trimMargin()

            ShowcaseComponent.GooeyCreateMenu -> """
                |var expanded by remember { mutableStateOf(false) }
                |
                |GooeyCreateMenu(
                |    expanded = expanded,
                |    onExpandedChange = { expanded = it },
                |    onItemSelected = { item -> /* create item */ },
                |    cornerRadius = $cornerRadiusDp.dp,
                |    hapticProfile = $haptic,
                |$tokensBlock
                |)
            """.trimMargin()
        }
    }
}
