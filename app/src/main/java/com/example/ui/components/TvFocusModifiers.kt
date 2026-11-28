package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HighContrastFocus
import com.example.ui.theme.LocalToonAccessibility
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.OutlineSubtle

fun Modifier.toonFocusableCard(
    shape: Shape = RoundedCornerShape(18.dp),
    defaultBorderColor: Color = OutlineSubtle,
    focusScale: Float = 1.035f,
    onClick: () -> Unit
): Modifier = composed {
    val accessibility = LocalToonAccessibility.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusScale else 1.0f,
        animationSpec = spring(),
        label = "tv_focus_scale"
    )
    val borderColor = if (isFocused) {
        if (accessibility.highContrastFocus) HighContrastFocus else LuminousCyan
    } else {
        defaultBorderColor
    }
    val borderWidth: Dp = if (isFocused) {
        if (accessibility.highContrastFocus) 3.dp else 2.dp
    } else {
        1.dp
    }

    this
        .minimumInteractiveComponentSize()
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .border(BorderStroke(borderWidth, borderColor), shape)
        .onFocusChanged { isFocused = it.isFocused }
        .focusable()
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = androidx.compose.material3.ripple(),
            onClick = onClick
        )
}
