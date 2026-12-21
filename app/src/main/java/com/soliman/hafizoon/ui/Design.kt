package com.soliman.hafizoon.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.R

enum class Look { Classic, Modern, Dark, Glass }

data class Direction(
    val id: String,
    val name: String,
    val look: Look,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val radius: Dp,
    val dark: Boolean,
    val display: FontFamily,
    val body: FontFamily
)

val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
    Font(R.font.cairo_extrabold, FontWeight.ExtraBold)
)

val Amiri = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

/** A - مصحف: parchment, emerald and gold hairline, Amiri display type. */
val DirClassic = Direction(
    id = "a",
    name = "مصحف",
    look = Look.Classic,
    bg = Color(0xFFF3EBD8),
    surface = Color(0xFFFBF5E7),
    surfaceAlt = Color(0xFFEADFC6),
    ink = Color(0xFF1C2A22),
    muted = Color(0xFF7C6F55),
    primary = Color(0xFF0E3B2E),
    onPrimary = Color(0xFFF8F1DF),
    accent = Color(0xFFB08D3F),
    onAccent = Color(0xFF23301F),
    line = Color(0xFFDFD0AE),
    heroStart = Color(0xFF0E3B2E),
    heroEnd = Color(0xFF17553C),
    radius = 18.dp,
    dark = false,
    display = Amiri,
    body = Cairo
)

/** B - نور: clean white, one deep teal accent, oversized bold type, soft cards. */
val DirModern = Direction(
    id = "b",
    name = "نور",
    look = Look.Modern,
    bg = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFEDF1F4),
    ink = Color(0xFF101820),
    muted = Color(0xFF6C7A85),
    primary = Color(0xFF0F6E5C),
    onPrimary = Color(0xFFFFFFFF),
    accent = Color(0xFFF0A33B),
    onAccent = Color(0xFF2A1B06),
    line = Color(0xFFE7ECEF),
    heroStart = Color(0xFF0F6E5C),
    heroEnd = Color(0xFF12A085),
    radius = 28.dp,
    dark = false,
    display = Cairo,
    body = Cairo
)

/** C - ليل: near-black, warm gold, quiet glow, glass cards. */
val DirNight = Direction(
    id = "c",
    name = "ليل",
    look = Look.Dark,
    bg = Color(0xFF080D12),
    surface = Color(0xFF121B23),
    surfaceAlt = Color(0xFF1A2530),
    ink = Color(0xFFEAF1F6),
    muted = Color(0xFF8CA0AE),
    primary = Color(0xFFDDB25C),
    onPrimary = Color(0xFF1A1405),
    accent = Color(0xFF49D6A6),
    onAccent = Color(0xFF04231A),
    line = Color(0xFF23313D),
    heroStart = Color(0xFF12202B),
    heroEnd = Color(0xFF080D12),
    radius = 24.dp,
    dark = true,
    display = Cairo,
    body = Cairo
)

/** G - مصحف زجاجي: liquid glass over cream paper and emerald light. */
val DirGlassLight = Direction(
    id = "g",
    name = "مصحف زجاجي",
    look = Look.Glass,
    bg = Color(0xFFF4ECDA),
    surface = Color(0x33FFFFFF),
    surfaceAlt = Color(0x22FFFFFF),
    ink = Color(0xFF13211A),
    muted = Color(0xFF544A38),
    primary = Color(0xFF0E3B2E),
    onPrimary = Color(0xFFF9F3E4),
    accent = Color(0xFFB08D3F),
    onAccent = Color(0xFF221B08),
    line = Color(0x66FFFFFF),
    heroStart = Color(0xFF0E3B2E),
    heroEnd = Color(0xFF17553C),
    radius = 28.dp,
    dark = false,
    display = Amiri,
    body = Cairo
)

/** H - ليل زجاجي: the same glass over a dark room with gold light. */
val DirGlassDark = Direction(
    id = "h",
    name = "ليل زجاجي",
    look = Look.Glass,
    bg = Color(0xFF080C10),
    surface = Color(0x1FFFFFFF),
    surfaceAlt = Color(0x14FFFFFF),
    ink = Color(0xFFF1F6FA),
    muted = Color(0xFF9AAAB6),
    primary = Color(0xFFDDB25C),
    onPrimary = Color(0xFF171105),
    accent = Color(0xFF49D6A6),
    onAccent = Color(0xFF04231A),
    line = Color(0x33FFFFFF),
    heroStart = Color(0xFF101C25),
    heroEnd = Color(0xFF080C10),
    radius = 28.dp,
    dark = true,
    display = Cairo,
    body = Cairo
)

val DIRECTIONS = listOf(DirClassic, DirModern, DirNight, DirGlassLight, DirGlassDark)

val LocalDirection = staticCompositionLocalOf { DirClassic }

/** Colours for the screens that were written before the design system: same names, theme-aware. */
data class Pal(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val rose: Color
)

fun palOf(d: Direction): Pal = Pal(
    bg = d.bg,
    surface = d.surface,
    surfaceAlt = d.surfaceAlt,
    ink = d.ink,
    muted = d.muted,
    primary = d.primary,
    onPrimary = d.onPrimary,
    accent = d.accent,
    onAccent = d.onAccent,
    line = d.line,
    rose = Color(0xFFC0604C)
)

val LocalPal = staticCompositionLocalOf { palOf(DirClassic) }

fun directionById(id: String?): Direction =
    DIRECTIONS.firstOrNull { it.id == id } ?: DirClassic

@Composable
fun HafizoonTheme(direction: Direction = LocalDirection.current, content: @Composable () -> Unit) {
    val scheme = if (direction.dark) {
        darkColorScheme(
            primary = direction.primary,
            onPrimary = direction.onPrimary,
            secondary = direction.accent,
            onSecondary = direction.onAccent,
            background = direction.bg,
            onBackground = direction.ink,
            surface = direction.surface,
            onSurface = direction.ink,
            surfaceVariant = direction.surfaceAlt,
            onSurfaceVariant = direction.muted,
            outline = direction.line
        )
    } else {
        lightColorScheme(
            primary = direction.primary,
            onPrimary = direction.onPrimary,
            secondary = direction.accent,
            onSecondary = direction.onAccent,
            background = direction.bg,
            onBackground = direction.ink,
            surface = direction.surface,
            onSurface = direction.ink,
            surfaceVariant = direction.surfaceAlt,
            onSurfaceVariant = direction.muted,
            outline = direction.line
        )
    }
    val display = androidx.compose.ui.text.TextStyle.Default
    val base = Typography(
        displayLarge = TextStyle(
            fontFamily = direction.display,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 58.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = true),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
        ),
        displayMedium = TextStyle(
            fontFamily = direction.display,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 48.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = true),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
        ),
        headlineMedium = TextStyle(
            fontFamily = direction.display,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 38.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = true),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
        ),
        titleLarge = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
        titleSmall = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        labelMedium = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.Medium, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = direction.body, fontWeight = FontWeight.Medium, fontSize = 10.sp)
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalPal provides palOf(direction)) {
        MaterialTheme(colorScheme = scheme, typography = base) { content() }
    }
}
