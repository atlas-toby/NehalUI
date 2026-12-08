package dev.nehal.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.nehal.ui.components.theme.NehalTheme
import org.junit.Rule
import org.junit.Test

class NehalComponentsUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun liquidToggleFlipsStateOnClick() {
        var checked by mutableStateOf(false)

        composeRule.setContent {
            NehalTheme(respectSystemReducedMotion = false) {
                LiquidToggle(
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("liquid_toggle")
                )
            }
        }

        composeRule.onNodeWithTag("liquid_toggle").assertIsOff()
        composeRule.onNodeWithTag("liquid_toggle").performClick()
        composeRule.onNodeWithTag("liquid_toggle").assertIsOn()
    }

    @Test
    fun magneticSegmentPickerSelectsTappedTab() {
        var selected by mutableIntStateOf(0)

        composeRule.setContent {
            NehalTheme(respectSystemReducedMotion = false) {
                MagneticSegmentPicker(
                    items = listOf("Draft", "Motion", "Ship"),
                    selectedIndex = selected,
                    onSelectedIndexChange = { selected = it }
                )
            }
        }

        composeRule.onNodeWithText("Draft").assertIsSelected()
        composeRule.onNodeWithText("Ship").performClick()
        composeRule.onNodeWithText("Ship").assertIsSelected()
    }
}
