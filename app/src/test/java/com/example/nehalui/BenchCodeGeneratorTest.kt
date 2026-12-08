package com.example.nehalui

import com.example.nehalui.bench.BenchCodeGenerator
import com.example.nehalui.bench.ShowcaseComponent
import dev.nehal.ui.haptics.NehalHapticProfile
import dev.nehal.ui.motion.MotionTokens
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchCodeGeneratorTest {

    @Test
    fun generatesLiquidToggleSnippetWithExactParameters() {
        val code = BenchCodeGenerator.generate(
            component = ShowcaseComponent.LiquidToggle,
            tokens = MotionTokens(
                springDampingRatio = 0.52f,
                springStiffness = 410f,
                stateDurationMillis = 280
            ),
            cornerRadiusDp = 16,
            hapticProfile = NehalHapticProfile.Heavy
        )

        assertTrue(code.contains("LiquidToggle("))
        assertTrue(code.contains("cornerRadius = 16.dp"))
        assertTrue(code.contains("NehalHapticProfile.Heavy"))
        assertTrue(code.contains("springDampingRatio = 0.52f"))
        assertTrue(code.contains("springStiffness = 410f"))
        assertTrue(code.contains("stateDurationMillis = 280"))
    }

    @Test
    fun generatesSnippetsForAllShowcaseComponents() {
        val tokens = MotionTokens()
        ShowcaseComponent.entries.forEach { component ->
            val code = BenchCodeGenerator.generate(
                component = component,
                tokens = tokens,
                cornerRadiusDp = 20,
                hapticProfile = NehalHapticProfile.Crisp
            )
            assertTrue("Missing cornerRadius in ${component.name}", code.contains("cornerRadius = 20.dp"))
            assertTrue("Missing hapticProfile in ${component.name}", code.contains("NehalHapticProfile.Crisp"))
        }
    }
}
