package com.soliman.hafizoon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Plan
import com.soliman.hafizoon.data.Portion
import com.soliman.hafizoon.data.Quran

@Composable
fun PlanScreen(
    hafiz: Hafiz,
    quran: Quran,
    onBack: () -> Unit,
    onStartMemorize: (Portion) -> Unit
) {
    val pal = LocalPal.current
    val plan = hafiz.plan
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        HeaderBar(
            title = "خطة الحفظ",
            subtitle = if (plan == null) "حدّد وردك اليومي" else plan.title,
            onBack = onBack
        )
        if (plan == null) {
            PlanSetup(hafiz, quran)
        } else {
            PlanOverview(hafiz, quran, plan, onStartMemorize)
        }
    }
}

@Composable
private fun PlanSetup(hafiz: Hafiz, quran: Quran) {
    val pal = LocalPal.current
    var kind by remember { mutableStateOf("surah") }
    var surah by remember { mutableStateOf(1) }
    var from by remember { mutableStateOf(1) }
    var to by remember { mutableStateOf(quran.surah(1).ayahs.size) }
    var juz by remember { mutableStateOf(30) }
    var perDay by remember { mutableStateOf(5) }
    var showSurahPicker by remember { mutableStateOf(false) }
    var showJuzPicker by remember { mutableStateOf(false) }

    val ayahCount = quran.surah(surah).ayahs.size

    val (startSurah, startAyah, endSurah, endAyah) = if (kind == "juz") {
        val j = quran.juzs[juz - 1]
        listOf(j.startSurah, j.startAyah, j.endSurah, j.endAyah)
    } else {
        listOf(surah, from, surah, to)
    }

    val previewPortions = remember(kind, surah, from, to, perDay, juz) {
        buildPreview(quran, hafiz, kind, surah, from, to, juz, perDay)
    }

    val title = when (kind) {
        "surah" -> "سورة ${quran.surah(surah).name}"
        "juz" -> "الجزء $juz"
        else -> quran.rangeText(surah, from, to)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
    ) {
        SectionTitle("نوع الخطة")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("سورة كاملة", kind == "surah") { kind = "surah" }
            ChoiceChip("جزء", kind == "juz") { kind = "juz" }
            ChoiceChip("آيات محددة", kind == "range") { kind = "range" }
        }

        if (kind == "juz") {
            SectionTitle("اختر الجزء")
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("الجزء $juz", style = MaterialTheme.typography.titleMedium, color = pal.ink)
                        Text(
                            "من ${quran.surah(quran.juzs[juz - 1].startSurah).name} ${quran.juzs[juz - 1].startAyah} إلى ${quran.surah(quran.juzs[juz - 1].endSurah).name} ${quran.juzs[juz - 1].endAyah}",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.muted
                        )
                    }
                    Surface(
                        color = pal.primary,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { showJuzPicker = true }
                    ) {
                        Text(
                            "تغيير",
                            color = pal.bg,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        } else {
            SectionTitle("السورة")
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            quran.surah(surah).name,
                            style = MaterialTheme.typography.titleMedium,
                            color = pal.ink
                        )
                        Text(
                            "$ayahCount آية",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.muted
                        )
                    }
                    Surface(
                        color = pal.primary,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { showSurahPicker = true }
                    ) {
                        Text(
                            "تغيير",
                            color = pal.bg,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (kind == "range") {
            SectionTitle("نطاق الآيات")
            SoftCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("من الآية", style = MaterialTheme.typography.bodyMedium, color = pal.ink)
                        Spacer(Modifier.weight(1f))
                        Stepper(from, 1, to) { from = it }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("إلى الآية", style = MaterialTheme.typography.bodyMedium, color = pal.ink)
                        Spacer(Modifier.weight(1f))
                        Stepper(to, from, ayahCount) { to = it }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${to - from + 1} آية في النطاق",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                }
            }
        }

        SectionTitle("كم آية في اليوم؟")
        SoftCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("الورد اليومي", style = MaterialTheme.typography.bodyMedium, color = pal.ink)
                    Spacer(Modifier.weight(1f))
                    Stepper(perDay, 1, 40) { perDay = it }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 10, 20).forEach { n ->
                        ChoiceChip("$n", perDay == n) { perDay = n }
                    }
                }
            }
        }

        SectionTitle("معاينة الخطة")
        SoftCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = pal.ink)
                        Text(
                            "${previewPortions.map { it.date }.distinct().size} يوم • يبدأ اليوم وينتهي ${Dates.pretty(previewPortions.lastOrNull()?.date ?: Dates.today())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.muted
                        )
                    }
                    Ring(
                        progress = 0f,
                        size = 46.dp,
                        stroke = 5.dp,
                        color = pal.accent.copy(alpha = 0.22f),
                        track = pal.surfaceAlt
                    ) {
                        Text("${previewPortions.sumOf { it.to - it.from + 1 }}", color = pal.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                previewPortions.take(4).forEach { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            Dates.pretty(p.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.muted,
                            modifier = Modifier.width(64.dp)
                        )
                        Text(
                            quran.rangeText(p.surah, p.from, p.to),
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${p.to - p.from + 1} آية",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.muted
                        )
                    }
                }
                if (previewPortions.size > 4) {
                    Text(
                        "و${previewPortions.size - 4} مقطع آخر…",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Surface(
            color = pal.primary,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    hafiz.startPlan(
                        quran = quran,
                        kind = kind,
                        title = title,
                        surah = startSurah,
                        from = startAyah,
                        to = endAyah,
                        perDay = perDay,
                        startDate = Dates.today()
                    )
                }
        ) {
            Text(
                "ابدأ الخطة",
                color = pal.bg,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showSurahPicker) {
        SurahPickerDialog(
            quran = quran,
            onDismiss = { showSurahPicker = false },
            onPick = { n ->
                surah = n
                from = 1
                to = quran.surah(n).ayahs.size
            }
        )
    }
    if (showJuzPicker) {
        JuzPickerDialog(quran, onDismiss = { showJuzPicker = false }, onPick = { juz = it })
    }
}

private fun buildPreview(
    quran: Quran,
    hafiz: Hafiz,
    kind: String,
    surah: Int,
    from: Int,
    to: Int,
    juz: Int,
    perDay: Int
): List<Portion> {
    if (kind == "juz") {
        val j = quran.juzs[juz - 1]
        return multiSurahPortions(quran, hafiz, j.startSurah, j.startAyah, j.endSurah, j.endAyah, perDay)
    }
    return hafiz.buildPortions(quran, surah, from, to, perDay, Dates.today())
}

private fun multiSurahPortions(
    quran: Quran,
    hafiz: Hafiz,
    startSurah: Int,
    startAyah: Int,
    endSurah: Int,
    endAyah: Int,
    perDay: Int
): List<Portion> {
    val startIndex = quran.indexOf(startSurah, startAyah)
    val endIndex = quran.indexOf(endSurah, endAyah)
    if (endIndex < startIndex) return emptyList()
    val out = ArrayList<Portion>()
    var cursor = startIndex
    var day = 0
    while (cursor <= endIndex) {
        val chunkEnd = minOf(cursor + perDay - 1, endIndex)
        val date = Dates.add(Dates.today(), day)
        var pieceStart = cursor
        while (pieceStart <= chunkEnd) {
            val (s, a) = quran.locate(pieceStart)
            val surahEnd = quran.indexOf(s, quran.surah(s).ayahs.size)
            val pieceEnd = minOf(chunkEnd, surahEnd)
            val (_, aEnd) = quran.locate(pieceEnd)
            out.add(Portion("pv" + pieceStart + "_" + day, s, a, aEnd, date))
            pieceStart = pieceEnd + 1
        }
        cursor = chunkEnd + 1
        day++
    }
    return out
}

@Composable
private fun PlanOverview(
    hafiz: Hafiz,
    quran: Quran,
    plan: Plan,
    onStartMemorize: (Portion) -> Unit
) {
    val pal = LocalPal.current
    var confirmNew by remember { mutableStateOf(false) }
    val today = Dates.today()
    val progress = if (plan.totalAyahs == 0) 0f else plan.doneAyahs.toFloat() / plan.totalAyahs

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
    ) {
        item {
            Spacer(Modifier.height(14.dp))
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(plan.title, style = MaterialTheme.typography.titleLarge, color = pal.ink)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "${plan.days} يوم • ${plan.totalAyahs} آية • ${plan.perDay} آية/يوم",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.muted
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill("تم ${plan.doneAyahs} آية")
                            if (plan.lateCount > 0) Pill("متأخر ${plan.lateCount}", bg = Color(0xFFF6DED6), fg = pal.rose)
                        }
                    }
                    Ring(progress = progress, size = 72.dp, stroke = 8.dp, color = pal.accent, track = pal.surfaceAlt) {
                        Text(
                            "${(progress * 100).toInt()}%",
                            color = pal.primary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val next = hafiz.nextPortions().firstOrNull()
                if (next != null) {
                    Surface(
                        color = pal.primary,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onStartMemorize(next) }
                    ) {
                        Text(
                            "ورد اليوم",
                            color = pal.bg,
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    }
                }
                Surface(
                    color = pal.surfaceAlt,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { confirmNew = true }
                ) {
                    Text(
                        "خطة جديدة",
                        color = pal.primary,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    )
                }
            }
            SectionTitle("مقاطع الخطة")
        }

        items(plan.portions) { p ->
            val isToday = p.date == today
            val late = !p.done && p.date < today
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            p.done -> Color(0x140C3B2E)
                            isToday -> pal.accent.copy(alpha = 0.22f)
                            else -> Color.White
                        }
                    )
                    .clickable { if (!p.done) onStartMemorize(p) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (p.done) pal.primary else pal.surfaceAlt),
                    contentAlignment = Alignment.Center
                ) {
                    if (p.done) {
                        Icon(
                            Ico.Check,
                            contentDescription = null,
                            tint = pal.bg,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            "${p.to - p.from + 1}",
                            color = pal.primary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        quran.rangeText(p.surah, p.from, p.to),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (p.done) pal.muted else pal.ink
                    )
                    Text(
                        "${Dates.pretty(p.date)} • ${Dates.weekday(p.date)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted
                    )
                }
                when {
                    p.done -> Pill("تم", bg = pal.accent.copy(alpha = 0.22f), fg = pal.primary)
                    late -> Pill("متأخر", bg = Color(0xFFF6DED6), fg = pal.rose)
                    isToday -> Pill("اليوم")
                    else -> Text("—", color = pal.muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item { Spacer(Modifier.height(30.dp)) }
    }

    if (confirmNew) {
        AlertDialog(
            onDismissRequest = { confirmNew = false },
            title = { Text("خطة جديدة؟", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "سيتم أرشفة الخطة الحالية، وتقدمك في المراجعة يبقى كما هو.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmNew = false
                    hafiz.archivePlan()
                }) { Text("نعم، ابدأ من جديد", color = pal.primary) }
            },
            dismissButton = {
                TextButton(onClick = { confirmNew = false }) { Text("إلغاء", color = pal.muted) }
            },
            containerColor = pal.bg
        )
    }
}

@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val pal = LocalPal.current
    Surface(
        color = if (selected) pal.primary else Color.White,
        shape = RoundedCornerShape(50),
        modifier = Modifier
            .border(1.dp, if (selected) pal.primary else pal.line, RoundedCornerShape(50))
            .clickable { onClick() }
    ) {
    val pal = LocalPal.current
        Text(
            label,
            color = if (selected) pal.bg else pal.ink,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun JuzPickerDialog(quran: Quran, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val pal = LocalPal.current
    Dialog(onDismissRequest = onDismiss) {
    val pal = LocalPal.current
        Surface(shape = RoundedCornerShape(24.dp), color = pal.bg) {
    val pal = LocalPal.current
            Column(Modifier.padding(16.dp)) {
    val pal = LocalPal.current
                Row(verticalAlignment = Alignment.CenterVertically) {
    val pal = LocalPal.current
                    Text(
                        "اختر الجزء",
                        style = MaterialTheme.typography.titleMedium,
                        color = pal.ink,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Ico.Close, contentDescription = "إغلاق", tint = pal.muted)
                    }
                }
                LazyColumn(Modifier.height(380.dp)) {
                    items((1..30).toList()) { n ->
                        val j = quran.juzs[n - 1]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onPick(n)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(pal.surfaceAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$n", style = MaterialTheme.typography.labelSmall, color = pal.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("الجزء $n", style = MaterialTheme.typography.bodyLarge, color = pal.ink)
                                Text(
                                    "${quran.surah(j.startSurah).name} ${j.startAyah} - ${quran.surah(j.endSurah).name} ${j.endAyah}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = pal.muted
                                )
                            }
                            Icon(Ico.ChevronLeft, contentDescription = null, tint = pal.muted)
                        }
                    }
                }
            }
        }
    }
}
