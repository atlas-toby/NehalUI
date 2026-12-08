package dev.nehal.ui.haptics

import android.os.Build
import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class NehalHapticsTest {

    @Test
    fun crispProfileUsesModernToggleConstantsOnApi34() {
        val onConst = NehalHapticEngine.resolveConstant(
            event = HapticEvent.ToggleOn,
            profile = NehalHapticProfile.Crisp,
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        )
        val offConst = NehalHapticEngine.resolveConstant(
            event = HapticEvent.ToggleOff,
            profile = NehalHapticProfile.Crisp,
            sdkInt = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        )
        assertEquals(HapticFeedbackConstants.TOGGLE_ON, onConst)
        assertEquals(HapticFeedbackConstants.TOGGLE_OFF, offConst)
    }

    @Test
    fun crispProfileFallsBackCleanlyOnApi24() {
        val onConst = NehalHapticEngine.resolveConstant(
            event = HapticEvent.ToggleOn,
            profile = NehalHapticProfile.Crisp,
            sdkInt = Build.VERSION_CODES.N
        )
        val detentConst = NehalHapticEngine.resolveConstant(
            event = HapticEvent.Detent,
            profile = NehalHapticProfile.Crisp,
            sdkInt = Build.VERSION_CODES.N
        )
        assertEquals(HapticFeedbackConstants.CONTEXT_CLICK, onConst)
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, detentConst)
    }
}
