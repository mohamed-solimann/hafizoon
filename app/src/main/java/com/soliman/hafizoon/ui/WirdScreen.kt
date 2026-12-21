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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.data.AyahState
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.SrsStore
import com.soliman.hafizoon.data.Wird

/** Seeds the engine from what he has already learned, so the word is never empty on day one. */
private fun seed(srs: SrsStore, hafiz: Hafiz, today: String) {
    hafiz.plan?.portions?.filter { it.done }?.forEach { srs.ensure(it.surah, it.from, it.to, today) }
    hafiz.sets.filter { it.memorized }.forEach { srs.ensure(it.surah, it.from, it.to, today) }
    hafiz.reviews.forEach { srs.ensure(it.surah, it.from, it.to, today) }
}

@Composable
fun WirdScreen(
    hafiz: Hafiz,
    quran: Quran,
    srs: SrsStore,
    onBack: () -> Unit
) {
    val d = LocalDirection.current
    val today = Dates.today()

    var wird by remember { mutableStateOf<Wird?>(null) }
    var index by remember { mutableStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var fixed by remember { mutableStateOf(0) }
    var missed by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(today) {
        seed(srs, hafiz, today)
        wird = srs.todayWord(20, today)
    }

    val w = wird
    val picks = w?.picks ?: emptyList()
    val current: AyahState? = picks.getOrNull(index)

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
                    Icon(Ico.ChevronLeft, contentDescription = "رجوع", tint = d.ink, modifier = Modifier.size(18.dp).graphicsLayer(rotationZ = 180f))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("ورد المراجعة", style = MaterialTheme.typography.titleLarge, color = d.ink)
                    Text(
                        when {
                            w == null -> "جاري التجهيز"
                            picks.isEmpty() -> "لا شيء مستحق اليوم"
                            w.debtAyahs > 0 -> "${w.dueCount} آية مستحقة • دَين ${w.debtAyahs} من ${w.debtDays} يوم"
                            else -> "${w.dueCount} آية مستحقة اليوم"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = d.muted
                    )
                }
                if (picks.isNotEmpty() && !done) {
                    Text(
                        "${(index + 1).coerceAtMost(picks.size)} / ${picks.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = d.ink
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            when {
                w == null -> Unit

                picks.isEmpty() -> GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 28.dp) {
                    Column(Modifier.padding(20.dp)) {
                        Text("مفيش ورد مستحق النهاردة", style = MaterialTheme.typography.titleMedium, color = d.ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (srs.all().isEmpty())
                                "أول ما تخلّص حفظ أول ورد، الآيات هتدخل هنا وتتراجع لوحدها."
                            else "كل آياتك في مكانها. ارجع بكرة وهتلاقي الورد الجديد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = d.muted
                        )
                    }
                }

                done -> GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 28.dp) {
                    Column(Modifier.padding(20.dp)) {
                        Text("خلصت ورد النهاردة", style = MaterialTheme.typography.titleLarge, color = d.ink)
                        Spacer(Modifier.height(8.dp))
                        Text("ثبّتت $fixed آية، وتعثرت في $missed.", style = MaterialTheme.typography.bodyMedium, color = d.muted)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "المتعثر رجع من بكرة، والمثبّت ابتعد في الجدول.",
                            style = MaterialTheme.typography.bodySmall,
                            color = d.muted
                        )
                        Spacer(Modifier.height(16.dp))
                        GlassButton(d, strong = true, label = "تم", onClick = onBack)
                    }
                }

                current != null -> {
                    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 28.dp) {
                        Column(Modifier.padding(20.dp)) {
                            Text(
                                quran.rangeText(current.surah, current.ayah, current.ayah),
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                            Spacer(Modifier.height(12.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(d.ink.copy(alpha = 0.04f))
                                    .clickable {
                                        if (!revealed) {
                                            revealed = true
                                            srs.recordHint(current.surah, current.ayah)
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                            ) {
                                if (revealed) {
                                    Text(
                                        quran.ayahText(current.surah, current.ayah),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = d.ink,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                        fontSize = 26.sp,
                                        lineHeight = 46.sp
                                    )
                                } else {
                                    Column(
                                        Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "• • • • • • • • • •",
                                            color = d.muted,
                                            fontSize = 22.sp,
                                            lineHeight = 34.sp
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "اضغط للكشف — الكشف بيتحسب تلميح",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = d.muted
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "درجة الثقة ${current.score} • تكررت ${current.reps} • تعثرت ${current.lapses}",
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.weight(1f)) {
                            GlassButton(d, strong = true, label = "ثبّت", onClick = {
                                srs.record(current.surah, current.ayah, true, today)
                                fixed++
                                advance(picks, index, onDone = { done = true }) { index = it; revealed = false }
                            })
                        }
                        Box(Modifier.weight(1f)) {
                            GlassButton(d, label = "تعثر", onClick = {
                                srs.record(current.surah, current.ayah, false, today)
                                missed++
                                advance(picks, index, onDone = { done = true }) { index = it; revealed = false }
                            })
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (w.capped) "الورد مقتطع على 20 آية والدَين محفوظ" else "الورد كامل النهاردة",
                            style = MaterialTheme.typography.bodySmall,
                            color = d.muted
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun advance(
    picks: List<AyahState>,
    index: Int,
    onDone: () -> Unit,
    set: (Int) -> Unit
) {
    if (index + 1 >= picks.size) onDone() else set(index + 1)
}

/** Compact card for the home screen: today's word at a glance. */
@Composable
fun WirdCard(srs: SrsStore, onOpen: () -> Unit) {
    val d = LocalDirection.current
    val today = Dates.today()
    val w = remember { srs.todayWord(20, today) }
    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 26.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onOpen() }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(d.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text("${w.picks.size}", color = d.ink, fontSize = 17.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("ورد المراجعة", style = MaterialTheme.typography.titleSmall, color = d.ink)
                Text(
                    when {
                        w.picks.isEmpty() -> "لا شيء مستحق اليوم"
                        w.debtAyahs > 0 -> "دَين ${w.debtAyahs} آية من ${w.debtDays} يوم"
                        else -> "${w.dueCount} آية مستحقة"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = d.muted
                )
            }
            Icon(Ico.ChevronLeft, contentDescription = null, tint = d.muted)
        }
    }
}
