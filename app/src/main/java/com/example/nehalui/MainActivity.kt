package com.example.nehalui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.nehalui.bench.NehalShowcaseScreen
import dev.nehal.ui.components.theme.NehalThemeTransitionContainer
import dev.nehal.ui.components.theme.rememberNehalThemeTransitionState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            val themeState = rememberNehalThemeTransitionState(initialDark = systemDark)
            val view = LocalView.current

            SideEffect {
                val window = this.window
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !themeState.isDark
                controller.isAppearanceLightNavigationBars = !themeState.isDark
            }

            NehalThemeTransitionContainer(state = themeState) {
                NehalShowcaseScreen(
                    isDark = themeState.isDark,
                    onToggleTheme = { origin -> themeState.toggle(origin) }
                )
            }
        }
    }
}
