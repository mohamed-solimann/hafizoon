package com.soliman.hafizoon.ui

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Liquid glass design system.
 *
 * One cached, low-resolution ambient field (soft colour blobs) is rendered once per theme and
 * screen size, then sampled under every glass surface. Nothing is blurred per frame: the backdrop
 * bitmap is built at 1/10 scale and upscaled with filtering, which is the blur. Surfaces only draw
 * a clipped slice of that bitmap, a tint film, a 1dp specular rim and an inner luminance.
 */

/** Corner, rim, tint and motion tokens for the glass system. */
data class LiquidGlassTokens(
    val cornerCard: Dp = 24.dp,
    val cornerLarge: Dp = 28.dp,
    val cornerSheet: Dp = 28.dp,
    val cornerPill: Dp = 50.dp,
    val rim: Dp = 1.dp,
    val tintLight: Float = 0.26f,
    val tintDark: Float = 0.14f,
    val tintLightHighContrast: Float = 0.78f,
    val tintDarkHighContrast: Float = 0.46f,
    val specular: Float = 0.85f,
    val shadowLight: Dp = 16.dp,
    val shadowDark: Dp = 20.dp
)

/** Accessibility switches the user can set in settings. */
data class GlassA11y(val highContrast: Boolean = false, val reducedMotion: Boolean = false)

val LocalGlass = staticCompositionLocalOf { LiquidGlassTokens() }
val LocalA11y = staticCompositionLocalOf { GlassA11y() }
val LocalBackdropImage = staticCompositionLocalOf<ImageBitmap?> { null }

/** Material colours + the glass tokens + the accessibility switches in one place. */
@Composable
fun LiquidGlassTheme(
    direction: Direction,
    highContrast: Boolean = false,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    HafizoonTheme(direction) {
        CompositionLocalProvider(
            LocalGlass provides LiquidGlassTokens(),
            LocalA11y provides GlassA11y(highContrast, reducedMotion)
        ) {
            content()
        }
    }
}

/** Spring used for every liquid move; snaps when the user asks for reduced motion. */
@Composable
fun liquidSpring(): androidx.compose.animation.core.AnimationSpec<Float> {
    val a11y = LocalA11y.current
    return if (a11y.reducedMotion) androidx.compose.animation.core.snap()
    else spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
}

/** Press feedback: the surface dips slightly under the finger. */
@Composable
fun Modifier.liquidPress(interactionSource: MutableInteractionSource, depth: Float = 0.965f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val a11y = LocalA11y.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !a11y.reducedMotion) depth else 1f,
        animationSpec = liquidSpring(),
        label = "press"
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/* ------------------------------------------------------------------ backdrop */

private fun blob(
    canvas: android.graphics.Canvas,
    paint: Paint,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Int,
    alpha: Float
) {
    paint.shader = RadialGradient(
        cx, cy, radius,
        intArrayOf(
            (color and 0x00FFFFFF) or ((alpha * 255).toInt() shl 24),
            color and 0x00FFFFFF
        ),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawCircle(cx, cy, radius, paint)
}

/** Builds the soft ambient field once: base wash + three colour blobs, then upscaled (blurred). */
fun buildBackdropBitmap(widthPx: Int, heightPx: Int, d: Direction): ImageBitmap {
    val w = (widthPx / 10).coerceAtLeast(36)
    val h = (heightPx / 10).coerceAtLeast(64)
    val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(small)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    val baseColors = if (d.dark) {
        intArrayOf(0xFF0A1116.toInt(), 0xFF070B0E.toInt(), 0xFF0C1116.toInt())
    } else {
        intArrayOf(0xFFFBF3E2.toInt(), 0xFFF2E6CE.toInt(), 0xFFE9DABB.toInt())
    }
    p.shader = LinearGradient(
        0f, 0f, w * 0.35f, h.toFloat(),
        baseColors, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
    )
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)

    val emerald = d.primary.toArgb()
    val gold = d.accent.toArgb()
    val teal = if (d.dark) 0xFF1E7A63.toInt() else 0xFF2E8C6E.toInt()

    blob(c, p, w * 0.88f, h * 0.04f, w * 0.88f, emerald, if (d.dark) 0.62f else 0.46f)
    blob(c, p, w * 0.06f, h * 0.46f, w * 0.84f, gold, if (d.dark) 0.40f else 0.38f)
    blob(c, p, w * 0.62f, h * 0.92f, w * 0.78f, teal, if (d.dark) 0.46f else 0.30f)

    val big = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    val up = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    android.graphics.Canvas(big).drawBitmap(
        small, null,
        android.graphics.Rect(0, 0, widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1)),
        up
    )
    small.recycle()
    return big.asImageBitmap()
}

/**
 * The ambient field behind everything. Rendered once per theme and size, cached, and handed to
 * every glass surface through [LocalBackdropImage].
 */
@Composable
fun LiquidBackdrop(
    d: Direction,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val wPx = with(density) { cfg.screenWidthDp.dp.roundToPx() }.coerceAtLeast(320)
    val hPx = with(density) { cfg.screenHeightDp.dp.roundToPx() }.coerceAtLeast(480)
    val image = remember(wPx, hPx, d.dark, d.primary, d.accent) {
        buildBackdropBitmap(wPx, hPx, d)
    }
    CompositionLocalProvider(LocalBackdropImage provides image) {
        Box(modifier.fillMaxSize()) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
            // the faint lattice the glass refracts, drawn crisp over the soft field
            Canvas(Modifier.fillMaxSize()) {
                val pattern = if (d.dark) Color.White.copy(alpha = 0.045f) else Color(0xFF0C3B2E).copy(alpha = 0.05f)
                val step = size.width / 5.2f
                var gy = -step
                while (gy < size.height + step) {
                    var gx = -step
                    while (gx < size.width + step) {
                        drawCircle(pattern, radius = step * 0.42f, center = Offset(gx, gy), style = Stroke(width = 1f))
                        gx += step
                    }
                    gy += step
                }
                var dy = -size.height
                while (dy < size.height * 2) {
                    drawLine(pattern, Offset(0f, dy), Offset(size.width, dy + size.width * 0.55f), strokeWidth = 1f)
                    dy += step * 1.6f
                }
            }
            content()
        }
    }
}

/* ------------------------------------------------------------------ surfaces */

/**
 * A translucent glass card: a clipped slice of the ambient field, a tint film sized for legible
 * text, a 1dp specular rim, a delicate inner luminance and a soft shadow.
 */
@Composable
fun LiquidGlassCard(
    d: Direction,
    modifier: Modifier = Modifier,
    corner: Dp = LocalGlass.current.cornerCard,
    tint: Color? = null,
    onSurface: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlass.current
    val a11y = LocalA11y.current
    val shape = RoundedCornerShape(corner)
    val backdrop = LocalBackdropImage.current
    var pos by remember { mutableStateOf(Offset.Zero) }

    val filmAlpha = when {
        a11y.highContrast && d.dark -> glass.tintDarkHighContrast
        a11y.highContrast -> glass.tintLightHighContrast
        d.dark -> glass.tintDark
        else -> glass.tintLight
    }

    Box(
        modifier
            .onGloballyPositioned { pos = it.positionInRoot() }
            .shadow(
                elevation = if (d.dark) glass.shadowDark else glass.shadowLight,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (d.dark) 0.5f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (d.dark) 0.6f else 0.20f)
            )
            .clip(shape)
    ) {
        if (onSurface && backdrop != null) {
            Canvas(Modifier.matchParentSize()) {
                drawImage(backdrop, topLeft = Offset(-pos.x, -pos.y))
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    if (d.dark) Color(0xFF0A1116).copy(alpha = filmAlpha)
                    else Color.White.copy(alpha = filmAlpha)
                )
        )
        if (tint != null) {
            Box(Modifier.matchParentSize().background(tint))
        }
        // inner luminance: light pooling in from the top-left edge
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (d.dark) 0.08f else 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(0f, 0f),
                        radius = 900f
                    )
                )
        )
        // 1dp specular rim
        Box(
            Modifier
                .matchParentSize()
                .border(
                    glass.rim,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (d.dark) 0.42f else glass.specular),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape
                )
        )
        // edge light catch along the top
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.92f)
                .height(glass.rim)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (d.dark) 0.42f else 0.9f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

/** Pill button. Solid emerald/gold when strong, glass when not. */
@Composable
fun LiquidGlassButton(
    d: Direction,
    label: String,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    textColor: Color? = null,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    val glass = LocalGlass.current
    Box(
        modifier
            .liquidPress(source)
            .shadow(
                elevation = if (strong) 10.dp else 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.32f)
            )
            .clip(shape)
            .background(
                if (strong) {
                    Brush.verticalGradient(listOf(d.primary, d.primary.copy(alpha = 0.88f)))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (d.dark) 0.20f else 0.60f),
                            Color.White.copy(alpha = if (d.dark) 0.06f else 0.26f)
                        )
                    )
                }
            )
            .border(
                glass.rim,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (d.dark) 0.45f else 0.9f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape
            )
            .clickable(interactionSource = source, indication = null) { onClick() }
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor ?: if (strong) d.onPrimary else d.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp)
        )
    }
}

/**
 * Floating pill navigation with a morphing active indicator that springs between items.
 */
/** One tab in the floating bar. */
data class LiquidNavItem(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

/**
 * Floating pill navigation. The active indicator is a soft capsule that wraps the icon and its
 * label together: it measures each tab and springs to the selected one, so it centres on the tab
 * in both text directions.
 */
@Composable
fun LiquidFloatingNavBar(
    d: Direction,
    items: List<LiquidNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val density = LocalDensity.current
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        lineHeight = 16.sp,
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true)
    )
    val iconSize = 18.dp
    val sidePad = 16.dp
    val spec = liquidSpring()

    val capsuleWidths = items.map { item ->
        val textW = measurer.measure(androidx.compose.ui.text.AnnotatedString(item.label), labelStyle).size.width.toFloat()
        val content = maxOf(textW, with(density) { iconSize.toPx() })
        content + with(density) { (sidePad * 2).toPx() }
    }
    val pos by animateFloatAsState(targetValue = selectedIndex.toFloat(), animationSpec = spec, label = "navPos")
    val targetW = capsuleWidths.getOrElse(selectedIndex) { 0f }
    val animW by animateFloatAsState(targetValue = targetW, animationSpec = spec, label = "navW")

    LiquidGlassCard(
        d,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 10.dp)
            .navigationBarsPadding(),
        corner = LocalGlass.current.cornerLarge,
        tint = if (d.dark) Color.Black.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.22f)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.matchParentSize()) {
                if (items.isEmpty() || animW <= 0f) return@Canvas
                val slot = size.width / items.size
                val capsuleH = 46.dp.toPx()
                val center = if (rtl) size.width - (pos + 0.5f) * slot else (pos + 0.5f) * slot
                val left = center - animW / 2f
                val top = (size.height - capsuleH) / 2f
                val radius = androidx.compose.ui.geometry.CornerRadius(capsuleH / 2f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (d.dark) 0.28f else 0.10f),
                    topLeft = Offset(left, top + 2.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(animW, capsuleH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = if (d.dark) 0.22f else 0.92f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(animW, capsuleH),
                    cornerRadius = radius
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = if (d.dark) 0.34f else 0.95f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(animW, capsuleH),
                    cornerRadius = radius,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { i, item ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        NavSlot(d, item, i == selectedIndex) { onSelect(i) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavSlot(d: Direction, item: LiquidNavItem, selected: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .liquidPress(source, 0.94f)
            .clip(RoundedCornerShape(50))
            .clickable(interactionSource = source, indication = null) { onClick() }
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 6.dp)
    ) {
        androidx.compose.material3.Icon(
            item.icon,
            contentDescription = item.label,
            tint = if (selected) d.ink else d.muted.copy(alpha = 0.92f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            item.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 16.sp,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = true)
            ),
            color = if (selected) d.ink else d.muted.copy(alpha = 0.92f)
        )
    }
}

/** Glass bottom sheet: scrim, spring slide, glass panel with a grabber. */
@Composable
fun LiquidBottomSheet(
    d: Direction,
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val a11y = LocalA11y.current
    Box(Modifier.fillMaxSize()) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (d.dark) 0.45f else 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )
    }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = if (a11y.reducedMotion) androidx.compose.animation.core.snap()
            else spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
            initialOffsetY = { it }
        ),
        exit = slideOutVertically(targetOffsetY = { it })
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            LiquidGlassCard(
                d,
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                corner = LocalGlass.current.cornerSheet
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(d.ink.copy(alpha = 0.18f))
                    )
                    Spacer(Modifier.height(14.dp))
                    content()
                }
            }
        }
    }
}
}
