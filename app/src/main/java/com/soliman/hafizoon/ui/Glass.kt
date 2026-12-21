package com.soliman.hafizoon.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign

/** The soft backdrop every glass surface refracts: two colour fields and a faint pattern. */
data class GlassBackdrop(
    val base: List<Color>,
    val glowA: Color,
    val glowB: Color,
    val pattern: Color,
    val dark: Boolean
)

val LocalBackdrop = staticCompositionLocalOf {
    GlassBackdrop(
        base = listOf(Color(0xFFF6EEDC), Color(0xFFEFE3C8)),
        glowA = Color(0xFF1B6B4F),
        glowB = Color(0xFFC8A24A),
        pattern = Color(0x0F0C3B2E),
        dark = false
    )
}

@Composable
fun GlassBackground(d: Direction, content: @Composable BoxScope.() -> Unit) {
    val bd = if (d.dark) GlassBackdrop(
        base = listOf(Color(0xFF0B1116), Color(0xFF060A0E)),
        glowA = Color(0xFF1E7A63),
        glowB = Color(0xFFDDB25C),
        pattern = Color(0x0FFFFFFF),
        dark = true
    ) else GlassBackdrop(
        base = listOf(Color(0xFFF7F0DE), Color(0xFFEFE2C6)),
        glowA = Color(0xFF1E6B50),
        glowB = Color(0xFFCBA455),
        pattern = Color(0x0F0C3B2E),
        dark = false
    )
    CompositionLocalProvider(LocalBackdrop provides bd) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(bd.base))) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(bd.glowA.copy(alpha = if (bd.dark) 0.55f else 0.42f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.12f),
                        radius = size.width * 0.95f
                    ),
                    radius = size.width * 0.95f,
                    center = Offset(size.width * 0.85f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(bd.glowB.copy(alpha = if (bd.dark) 0.40f else 0.38f), Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 0.55f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.05f, size.height * 0.55f)
                )
                // faint lattice: circles and diagonals, the detail the glass refracts
                val step = size.width / 5.2f
                var gy = -step
                while (gy < size.height + step) {
                    var gx = -step
                    while (gx < size.width + step) {
                        drawCircle(
                            color = bd.pattern,
                            radius = step * 0.42f,
                            center = Offset(gx, gy),
                            style = Stroke(width = 1f)
                        )
                        gx += step
                    }
                    gy += step
                }
                var dy = -size.height
                while (dy < size.height * 2) {
                    drawLine(
                        color = bd.pattern,
                        start = Offset(0f, dy),
                        end = Offset(size.width, dy + size.width * 0.55f),
                        strokeWidth = 1f
                    )
                    dy += step * 1.6f
                }
            }
            content()
        }
    }
}

/**
 * A glass card: a real blurred copy of the backdrop under a translucent film,
 * a hairline rim that catches the light at the top, and a soft drop shadow.
 */
@Composable
fun GlassCard(
    d: Direction,
    modifier: Modifier = Modifier,
    radius: Dp = 26.dp,
    tint: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val bd = LocalBackdrop.current
    val shape = RoundedCornerShape(radius)
    val film = if (d.dark) {
        Brush.verticalGradient(listOf(Color(0x1FFFFFFF), Color(0x0AFFFFFF)))
    } else {
        Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x2EFFFFFF)))
    }
    val rim = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = if (d.dark) 0.40f else 0.85f),
            Color.White.copy(alpha = if (d.dark) 0.05f else 0.15f)
        )
    )
    Box(
        modifier
            .shadow(
                elevation = if (d.dark) 22.dp else 18.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (d.dark) 0.55f else 0.16f),
                spotColor = Color.Black.copy(alpha = if (d.dark) 0.65f else 0.22f)
            )
            .clip(shape)
    ) {
        Box(Modifier.matchParentSize().background(film))
        if (tint != null) {
            Box(Modifier.matchParentSize().background(tint))
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (d.dark) 0.05f else 0.10f),
                            Color.Transparent,
                            Color.White.copy(alpha = if (d.dark) 0.02f else 0.06f)
                        )
                    )
                )
        )
        Box(
            Modifier
                .matchParentSize()
                .border(1.dp, rim, shape)
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.9f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = if (d.dark) 0.45f else 0.85f), Color.Transparent)
                    )
                )
        )
        content()
    }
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
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(shape)
            .background(
                if (strong) {
                    Brush.verticalGradient(
                        listOf(d.primary.copy(alpha = 0.98f), d.primary.copy(alpha = 0.86f))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (d.dark) 0.22f else 0.62f),
                            Color.White.copy(alpha = if (d.dark) 0.08f else 0.30f)
                        )
                    )
                }
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (d.dark) 0.45f else 0.9f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                shape
            )
            .clickable { onClick() }
    ) {
        androidx.compose.material3.Text(
            label,
            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
            color = textColor ?: if (strong) d.onPrimary else d.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp)
        )
    }
}

