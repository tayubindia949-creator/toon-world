package com.example.ui.components

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ToonLayoutClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

data class AdaptiveMetrics(
    val layoutClass: ToonLayoutClass,
    val isTelevision: Boolean,
    val horizontalPadding: Dp,
    val verticalSectionSpacing: Dp,
    val gridColumns: Int
)

@Composable
fun rememberIsTelevision(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
}

fun computeAdaptiveMetrics(maxWidth: Dp, isTelevision: Boolean): AdaptiveMetrics {
    val layoutClass = when {
        isTelevision || maxWidth >= 840.dp -> ToonLayoutClass.EXPANDED
        maxWidth >= 600.dp -> ToonLayoutClass.MEDIUM
        else -> ToonLayoutClass.COMPACT
    }
    val horizontalPadding = when {
        isTelevision -> 48.dp // Fire TV / Android TV overscan-safe margin
        layoutClass == ToonLayoutClass.EXPANDED -> 32.dp
        layoutClass == ToonLayoutClass.MEDIUM -> 24.dp
        else -> 16.dp
    }
    val gridColumns = when {
        maxWidth >= 1100.dp -> 4
        maxWidth >= 780.dp -> 3
        maxWidth >= 520.dp -> 2
        else -> 1
    }
    return AdaptiveMetrics(
        layoutClass = layoutClass,
        isTelevision = isTelevision,
        horizontalPadding = horizontalPadding,
        verticalSectionSpacing = if (isTelevision) 28.dp else 22.dp,
        gridColumns = gridColumns
    )
}
