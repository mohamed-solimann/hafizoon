package com.soliman.hafizoon.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.SrsStore
import com.soliman.hafizoon.data.Surah

/**
 * احفظ زيادة: memorise a surah range outside today's wird. Whatever is added here enters the
 * scheduling engine as new items, so it comes back for review on its own schedule.
 */
@Composable
fun ExtraMemorizeScreen(
    hafiz: Hafiz,
    quran: Quran,
    srs: SrsStore,
    onBack: () -> Unit,
    onOpenWird: () -> Unit
) {
    val d = LocalDirection.current
    val today = Dates.today()

    var surah by remember { mutableStateOf(quran.surah(1)) }
    var from by remember { mutableStateOf(1) }
    var to by remember { mutableStateOf(minOf(7, quran.surah(1).ayahs.size)) }
    var picking by remember { mutableStateOf(false) }
    var added by remember { mutableStateOf<Int?>(null) }

    fun pickSurah(s: Surah) {
        surah = s
        from = 1
        to = minOf(7, s.ayahs.size)
        picking = false
        added = null
    }

    GlassBackground(d) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (d.dark) d.surface.copy(alpha = 0.4f) else d.surface)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Ico.ChevronLeft,
                        contentDescription = "رجوع",
                        tint = d.ink,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer(rotationZ = 180f)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("احفظ زيادة", style = MaterialTheme.typography.titleLarge, color = d.ink)
                    Text(
                        "بره ورد اليوم — وهتدخل الجدولة لوحدها",
                        style = MaterialTheme.typography.bodySmall,
                        color = d.muted
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 26.dp) {
                Column(Modifier.padding(16.dp)) {
                    Text("السورة", style = MaterialTheme.typography.bodySmall, color = d.muted)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(d.ink.copy(alpha = 0.04f))
                            .clickable { picking = !picking }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            surah.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = d.ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${surah.ayahs.size} آية", style = MaterialTheme.typography.bodySmall, color = d.muted)
                    }

                    if (picking) {
                        Spacer(Modifier.height(8.dp))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .verticalScroll(rememberScrollState())
                        ) {
                            quran.surahs.forEach { s ->
                                val on = s.n == surah.n
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { pickSurah(s) }
                                        .background(if (on) d.primary.copy(alpha = 0.12f) else d.surface.copy(alpha = 0.4f))
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${s.n}", style = MaterialTheme.typography.labelMedium, color = d.muted)
                                    Spacer(Modifier.width(10.dp))
                                    Text(s.name, style = MaterialTheme.typography.titleSmall, color = d.ink, modifier = Modifier.weight(1f))
                                    Text("${s.ayahs.size}", style = MaterialTheme.typography.bodySmall, color = d.muted)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Stepper(
                            label = "من الآية",
                            value = from,
                            modifier = Modifier.weight(1f),
                            onChange = {
                                from = it.coerceIn(1, surah.ayahs.size)
                                if (to < from) to = from
                                added = null
                            }
                        )
                        Stepper(
                            label = "إلى الآية",
                            value = to,
                            modifier = Modifier.weight(1f),
                            onChange = {
                                to = it.coerceIn(from, surah.ayahs.size)
                                added = null
                            }
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        "${to - from + 1} آية من ${surah.name} — هتدخل الجدولة وتظهر في ورد المراجعة على مواعيدها.",
                        style = MaterialTheme.typography.bodySmall,
                        color = d.muted
                    )
                    Spacer(Modifier.height(14.dp))
                    GlassButton(
                        d,
                        strong = true,
                        label = "احفظها ودخلها الجدولة",
                        onClick = {
                            srs.ensure(surah.n, from, to, today)
                            hafiz.addSet("حفظ إضافي • ${surah.name} $from-$to", surah.n, from, to)
                            hafiz.sets.lastOrNull()?.let { hafiz.markSetMemorized(it.id) }
                            added = to - from + 1
                        }
                    )
                }
            }

            if (added != null) {
                Spacer(Modifier.height(12.dp))
                GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 24.dp) {
                    Column(Modifier.padding(16.dp)) {
                        Text("تم — $added آية دخلت الجدولة", style = MaterialTheme.typography.titleSmall, color = d.ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "هتلاقيها في ورد المراجعة من النهاردة، وبعدها على مواعيدها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = d.muted
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                GlassButton(d, strong = true, label = "افتح ورد المراجعة", onClick = onOpenWird)
                            }
                            Box(Modifier.weight(1f)) {
                                GlassButton(d, label = "أضف غيرها", onClick = { added = null })
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    val d = LocalDirection.current
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = d.muted)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(d.ink.copy(alpha = 0.04f))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onChange(value - 1) },
                contentAlignment = Alignment.Center
            ) { Text("−", color = d.ink, style = MaterialTheme.typography.titleMedium) }
            Text("$value", color = d.ink, style = MaterialTheme.typography.titleMedium)
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onChange(value + 1) },
                contentAlignment = Alignment.Center
            ) { Text("+", color = d.ink, style = MaterialTheme.typography.titleMedium) }
        }
    }
}
