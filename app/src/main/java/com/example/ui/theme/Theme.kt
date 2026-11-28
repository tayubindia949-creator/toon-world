package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalToonStrings
import com.example.i18n.ToonLocalization
import com.example.model.AppLanguage

private val ToonWorldDarkColorScheme = darkColorScheme(
    primary = LuminousCyan,
    onPrimary = OnCyan,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = EnchantedGold,
    onSecondary = OnGold,
    secondaryContainer = DeepGoldContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = CoralSpark,
    onTertiary = TextPrimary,
    tertiaryContainer = DeepCoralContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = CoralSpark,
    onError = ObsidianCanvas
)

val ToonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class ToonAccessibilityConfig(
    val uiTextScale: Float = 1.0f,
    val highContrastFocus: Boolean = false
)

val LocalToonAccessibility = staticCompositionLocalOf { ToonAccessibilityConfig() }

@Composable
fun ToonWorldTheme(
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    accessibilityConfig: ToonAccessibilityConfig = ToonAccessibilityConfig(),
    content: @Composable () -> Unit
) {
    val typography = buildToonTypography(accessibilityConfig.uiTextScale)
    val strings = ToonLocalization.forLanguage(appLanguage)
    val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalToonAccessibility provides accessibilityConfig,
        LocalToonStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = ToonWorldDarkColorScheme,
            typography = typography,
            shapes = ToonShapes,
            content = content
        )
    }
}
