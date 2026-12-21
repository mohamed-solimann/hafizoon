package com.soliman.hafizoon.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color

/**
 * Compatibility layer kept for the screens written before the glass system landed.
 * Everything here now goes through the LiquidGlass design system in LiquidGlass.kt.
 */

@Composable
fun GlassBackground(d: Direction, content: @Composable BoxScope.() -> Unit) {
    // the ambient field is painted once at the app root; nested callers just pass through
    if (LocalBackdropImage.current != null) {
        Box(Modifier.fillMaxSize()) { content() }
    } else {
        LiquidBackdrop(d) { content() }
    }
}

@Composable
fun GlassCard(
    d: Direction,
    modifier: Modifier = Modifier,
    radius: Dp = 26.dp,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassCard(d, modifier, corner = radius, tint = tint) { content() }
}

@Composable
fun GlassButton(
    d: Direction,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    onClick: () -> Unit,
    label: String,
    textColor: Color? = null
) {
    LiquidGlassButton(
        d = d,
        label = label,
        modifier = modifier,
        strong = strong,
        textColor = textColor,
        onClick = onClick
    )
}
