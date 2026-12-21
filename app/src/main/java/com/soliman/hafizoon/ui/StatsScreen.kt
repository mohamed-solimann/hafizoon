package com.soliman.hafizoon.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran

@Composable
fun StatsScreen(hafiz: Hafiz, quran: Quran, onBack: () -> Unit) {
    val pal = LocalPal.current
    val bySurah = hafiz.memorizedBySurah()
    val total = quran.totalAyahs()
    val memorized = hafiz.memorizedAyahs()

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        HeaderBar(title = "تقدمك", subtitle = "كل آية تحفظها تبقى معك", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.horizontalGradient(listOf(pal.primary, pal.muted)))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Ico.Flame,
                            contentDescription = null,
                            tint = pal.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${hafiz.streak()} يوم متصل",
                            style = MaterialTheme.typography.titleLarge,
                            color = pal.bg
                        )
                        Text(
                            "${hafiz.doneDays()} يوم مكتمل من أصل ${hafiz.days.size} يوم مسجّل",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xCCF7F2E7)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("$memorized", "آية محفوظة", modifier = Modifier.weight(1f))
                StatCard("${bySurah.size}", "سورة بدأت", modifier = Modifier.weight(1f))
                StatCard("${hafiz.reviews.size}", "مقطع للمراجعة", modifier = Modifier.weight(1f))
            }

            SectionTitle("آخر أسبوعين")
            SoftCard {
                Column {
                    val days = (13 downTo 0).map { Dates.add(Dates.today(), -it) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        days.forEach { d ->
                            val log = hafiz.days[d]
                            val height = when {
                                log == null -> 10
                                log.done -> 46
                                log.ayahs > 0 || log.reviews > 0 -> 26
                                else -> 14
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .width(14.dp)
                                        .height(height.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            when {
                                                log == null -> pal.surfaceAlt
                                                log.done -> pal.primary
                                                log.ayahs > 0 || log.reviews > 0 -> pal.accent
                                                else -> pal.surfaceAlt
                                            }
                                        )
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("منذ أسبوعين", style = MaterialTheme.typography.bodySmall, color = pal.muted)
                        Text("اليوم", style = MaterialTheme.typography.bodySmall, color = pal.muted)
                    }
                }
            }

            SectionTitle("الإجمالي")
            SoftCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$memorized",
                            style = MaterialTheme.typography.headlineMedium,
                            color = pal.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("من $total آية", style = MaterialTheme.typography.bodyMedium, color = pal.muted)
                        Spacer(Modifier.weight(1f))
                        Pill("${(memorized * 100 / total)}%")
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { memorized.toFloat() / total },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = pal.accent,
                        trackColor = pal.surfaceAlt
                    )
                }
            }

            SectionTitle("السور")
            if (bySurah.isEmpty()) {
                SoftCard {
                    Text(
                        "لم تبدأ الحفظ بعد. ابدأ خطتك الأولى من شاشة الخطة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                bySurah.toSortedMap().forEach { (surah, count) ->
                    val s = quran.surah(surah)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                s.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = pal.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "$count / ${s.ayahs.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { count.toFloat() / s.ayahs.size },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = pal.muted,
                            trackColor = pal.surfaceAlt
                        )
                    }
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}
