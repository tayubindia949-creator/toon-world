package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ToonWorldViewModel
import com.example.ui.navigation.ToonWorldApp
import com.example.ui.theme.ToonAccessibilityConfig
import com.example.ui.theme.ToonWorldTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val viewModel: ToonWorldViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val appLanguage = uiState.settings.appLanguage

            LaunchedEffect(appLanguage) {
                val locale = Locale.forLanguageTag(appLanguage.code)
                Locale.setDefault(locale)
            }

            ToonWorldTheme(
                appLanguage = appLanguage,
                accessibilityConfig = ToonAccessibilityConfig(
                    uiTextScale = uiState.settings.uiTextScale,
                    highContrastFocus = uiState.settings.highContrastFocus
                )
            ) {
                ToonWorldApp(
                    viewModel = viewModel,
                    uiState = uiState
                )
            }
        }
    }
}
