package com.soliman.hafizoon.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Portion
import com.soliman.hafizoon.data.Quran

private val archShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val r = w * 0.62f
    moveTo(0f, h)
    lineTo(0f, r)
    cubicTo(0f, r * 0.35f, w * 0.22f, 0f, w / 2f, 0f)
    cubicTo(w * 0.78f, 0f, w, r * 0.35f, w, r)
    lineTo(w, h)
    close()
}

@Composable
fun HomeV2(
    hafiz: Hafiz,
    quran: Quran,
    onStartMemorize: (Portion) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSets: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val d = LocalDirection.current
    val today = Dates.today()
    val todayPortions = hafiz.portionsOn(today)
    val pending = todayPortions.filter { !it.done }
    val late = hafiz.plan?.portions?.filter { !it.done && it.date < today } ?: emptyList()
    val due = hafiz.dueReviews()
    val target = (if (late.isNotEmpty()) late else pending).firstOrNull()
    val memorized = hafiz.memorizedAyahs()
    val total = quran.totalAyahs()

    Box(Modifier.fillMaxSize().background(d.bg)) {
        if (d.look == Look.Modern) {
            Canvas(Modifier.fillMaxWidth().height(420.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(d.heroEnd.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.05f),
                        radius = size.width * 0.9f
                    ),
                    radius = size.width * 0.9f,
                    center = Offset(size.width * 0.85f, size.height * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(d.accent.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.35f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.1f, size.height * 0.35f)
                )
            }
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 700.dp
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            when (d.look) {
                Look.Classic -> HeroClassic(d, hafiz, quran, today, todayPortions, target, onOpenSettings, onOpenPlan, compact, onStartMemorize.let { f -> { target?.let(f) } })
                Look.Modern -> HeroModern(d, hafiz, quran, today, todayPortions, target, onOpenSettings, onOpenPlan, compact, onStartMemorize.let { f -> { target?.let(f) } })
                Look.Dark -> HeroDark(d, hafiz, quran, today, todayPortions, target, onOpenSettings, onOpenPlan, compact, onStartMemorize.let { f -> { target?.let(f) } })
                Look.Glass -> HeroDark(d, hafiz, quran, today, todayPortions, target, onOpenSettings, onOpenPlan, compact, onStartMemorize.let { f -> { target?.let(f) } })
            }

            Column(Modifier.padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile(d, "${hafiz.streak()}", "يوم متصل", Modifier.weight(1f))
                    Tile(d, "$memorized", "آية محفوظة", Modifier.weight(1f))
                    Tile(d, "${due.size}", "مراجعة اليوم", Modifier.weight(1f))
                }

                Head(d, "المراجعة", "عرض الكل", onOpenReview)
                Panel(d) {
                    Column {
                        ReviewLine(d, "مراجعة قريبة", "آخر ما حفظته هذا الأسبوع", due.count { !it.far }, d.primary)
                        Spacer(Modifier.height(12.dp))
                        ReviewLine(d, "مراجعة بعيدة", "القديم الذي يحتاج تثبيتًا", due.count { it.far }, d.accent)
                        Spacer(Modifier.height(16.dp))
                        BigButton(
                            d,
                            text = if (due.isEmpty()) "لا مراجعات اليوم" else "ابدأ المراجعة • ${due.size}",
                            enabled = due.isNotEmpty(),
                            onClick = onOpenReview
                        )
                    }
                }

                Head(d, "آياتي", "إضافة", onOpenSets)
                Panel(d) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(d.radius * 0.6f))
                                .background(if (d.look == Look.Dark) d.surfaceAlt else d.surfaceAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("۞", color = d.primary, fontSize = 20.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "آيات محددة تحفظها بنفسك",
                                style = MaterialTheme.typography.titleSmall,
                                color = d.ink
                            )
                            Text(
                                if (hafiz.sets.isEmpty()) "لم تُضف آيات بعد"
                                else "${hafiz.sets.size} مجموعة • ${hafiz.sets.count { it.memorized }} محفوظة",
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                        }
                        Icon(Ico.ChevronLeft, contentDescription = null, tint = d.muted)
                    }
                }

                Head(d, "تقدمك", "الإحصائيات", onOpenStats)
                Panel(d) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$memorized", style = MaterialTheme.typography.headlineMedium, color = d.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("من $total آية", style = MaterialTheme.typography.bodyMedium, color = d.muted)
                            Spacer(Modifier.weight(1f))
                            Text(
                                "${memorized * 100 / total}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = d.accent
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (d.look == Look.Dark) d.surfaceAlt else d.surfaceAlt)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth(memorized.toFloat() / total)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(d.primary, d.accent)))
                            )
                        }
                    }
                }
                Spacer(Modifier.height(44.dp))
            }
        }
        }
    }
}

@Composable
private fun HeroClassic(
    d: Direction, hafiz: Hafiz, quran: Quran, today: String,
    todayPortions: List<Portion>, target: Portion?, onSettings: () -> Unit, onPlan: () -> Unit, compact: Boolean, onStart: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .statusBarsPadding()
            .padding(top = 14.dp)
            .clip(archShape)
            .background(Brush.verticalGradient(listOf(d.heroStart, d.heroEnd)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val path = androidx.compose.ui.graphics.Path().apply {
                val w = size.width
                val h = size.height
                val r = w * 0.62f
                moveTo(10f, h - 10f)
                lineTo(10f, r)
                cubicTo(10f, r * 0.35f, w * 0.22f, 10f, w / 2f, 10f)
                cubicTo(w * 0.78f, 10f, w - 10f, r * 0.35f, w - 10f, r)
                lineTo(w - 10f, h - 10f)
            }
            drawPath(path, color = d.accent.copy(alpha = 0.55f), style = Stroke(width = 3f))
            drawLine(
                color = d.accent.copy(alpha = 0.25f),
                start = Offset(size.width * 0.25f, size.height * 0.13f),
                end = Offset(size.width * 0.75f, size.height * 0.13f),
                strokeWidth = 2f
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = if (compact) 22.dp else 34.dp, bottom = if (compact) 18.dp else 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("۞", color = d.accent, fontSize = 18.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "حافظون",
                style = MaterialTheme.typography.displayLarge,
                color = d.onPrimary,
                fontSize = if (compact) 34.sp else 42.sp
            )
            Text(
                "${Dates.weekday(today)} ${Dates.pretty(today)}",
                style = MaterialTheme.typography.bodySmall,
                color = d.onPrimary.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(if (compact) 12.dp else 18.dp))
            TodayBlock(d, quran, todayPortions, target, onStart)
        }
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .size(34.dp)
                .clip(CircleShape)
                .clickable { onSettings() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Ico.Settings, contentDescription = "الإعدادات", tint = d.onPrimary.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HeroModern(
    d: Direction, hafiz: Hafiz, quran: Quran, today: String,
    todayPortions: List<Portion>, target: Portion?, onSettings: () -> Unit, onPlan: () -> Unit, compact: Boolean, onStart: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .statusBarsPadding()
            .padding(top = if (compact) 12.dp else 22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "حافظون",
                    style = MaterialTheme.typography.displayLarge,
                    color = d.ink,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "${Dates.weekday(today)} ${Dates.pretty(today)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = d.muted
                )
            }
            Box(
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(d.surface)
                    .clickable { onSettings() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Ico.Settings, contentDescription = "الإعدادات", tint = d.ink, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(Modifier.height(if (compact) 12.dp else 18.dp))
        Surface(
            shape = RoundedCornerShape(d.radius),
            color = d.primary,
            modifier = Modifier
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(d.radius), ambientColor = d.primary, spotColor = d.primary)
        ) {
            Column(Modifier.padding(20.dp)) {
                TodayBlock(d, quran, todayPortions, target, onStart, onDark = true)
            }
        }
    }
}

@Composable
private fun HeroDark(
    d: Direction, hafiz: Hafiz, quran: Quran, today: String,
    todayPortions: List<Portion>, target: Portion?, onSettings: () -> Unit, onPlan: () -> Unit, compact: Boolean, onStart: () -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(d.heroStart, d.bg)))
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(d.primary.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.1f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.2f, size.height * 0.1f)
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .statusBarsPadding()
                .padding(top = if (compact) 12.dp else 22.dp, bottom = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "حافظون",
                        style = MaterialTheme.typography.displayLarge,
                        color = d.ink,
                        fontSize = 36.sp
                    )
                    Text(
                        "${Dates.weekday(today)} ${Dates.pretty(today)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = d.muted
                    )
                }
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(d.surface)
                        .border(1.dp, d.line, CircleShape)
                        .clickable { onSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Ico.Settings, contentDescription = "الإعدادات", tint = d.ink, modifier = Modifier.size(19.dp))
                }
            }
            Spacer(Modifier.height(if (compact) 12.dp else 18.dp))
            Surface(
                shape = RoundedCornerShape(d.radius),
                color = d.surface.copy(alpha = 0.92f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, d.line, RoundedCornerShape(d.radius))
            ) {
                Column(Modifier.padding(18.dp)) {
                    TodayBlock(d, quran, todayPortions, target, onStart)
                }
            }
        }
    }
}

@Composable
private fun TodayBlock(
    d: Direction,
    quran: Quran,
    todayPortions: List<Portion>,
    target: Portion?,
    onStart: () -> Unit,
    onDark: Boolean = false
) {
    val plan = true
    val fg = if (onDark) Color.White else if (d.look == Look.Classic) d.onPrimary else d.ink
    val sub = fg.copy(alpha = 0.68f)
    val done = todayPortions.filter { it.done }.sumOf { it.to - it.from + 1 }
    val all = todayPortions.sumOf { it.to - it.from + 1 }
    val progress = if (all == 0) 0f else done.toFloat() / all

    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "ورد اليوم",
                style = MaterialTheme.typography.bodySmall,
                color = sub
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (target == null) "لا ورد متبقٍ اليوم"
                else quran.rangeText(target.surah, target.from, target.to),
                style = MaterialTheme.typography.titleLarge,
                color = fg
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (target == null) "أتممت وردك، بارك الله فيك"
                else "${target.to - target.from + 1} آية • ${target.date.let { if (it == com.soliman.hafizoon.data.Dates.today()) "اليوم" else "متأخر" }}",
                style = MaterialTheme.typography.bodySmall,
                color = sub
            )
        }
        Ring(
            progress = progress,
            size = 62.dp,
            stroke = 6.dp,
            color = if (onDark) Color.White else if (d.look == Look.Classic) d.accent else d.accent,
            track = fg.copy(alpha = 0.18f)
        ) {
            Text(
                "${(progress * 100).toInt()}%",
                color = fg,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
    Spacer(Modifier.height(16.dp))
    Surface(
        color = if (onDark) Color.White else if (d.look == Look.Classic) d.accent else d.primary,
        shape = RoundedCornerShape(50),
        modifier = Modifier.clickable { onStart() }
    ) {
        Text(
            if (target == null) "الخطة" else "ابدأ الحفظ",
            style = MaterialTheme.typography.labelLarge,
            color = if (onDark) d.primary else if (d.look == Look.Classic) d.onAccent else d.onPrimary,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun Tile(d: Direction, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .then(if (d.look == Look.Modern) Modifier.shadow(6.dp, RoundedCornerShape(d.radius * 0.7f))
            else Modifier.border(1.dp, d.line, RoundedCornerShape(d.radius * 0.7f))),
        shape = RoundedCornerShape(d.radius * 0.7f),
        color = d.surface
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = d.primary, fontSize = 22.sp)
            Text(label, style = MaterialTheme.typography.bodySmall, color = d.muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun Head(d: Direction, title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = d.ink, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelMedium,
                color = d.accent,
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

@Composable
private fun Panel(d: Direction, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (d.look == Look.Modern) Modifier.shadow(8.dp, RoundedCornerShape(d.radius))
            else Modifier.border(1.dp, d.line, RoundedCornerShape(d.radius))),
        shape = RoundedCornerShape(d.radius),
        color = d.surface
    ) {
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun ReviewLine(d: Direction, title: String, subtitle: String, count: Int, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(tint)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = d.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = d.muted)
        }
        Surface(color = tint.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
            Text(
                "$count",
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun BigButton(d: Direction, text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (enabled) d.primary else d.surfaceAlt,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() }
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) d.onPrimary else d.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 13.dp)
        )
    }
}
