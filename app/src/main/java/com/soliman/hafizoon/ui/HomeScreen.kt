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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.soliman.hafizoon.data.Portion
import com.soliman.hafizoon.data.Quran

@Composable
fun HomeScreen(
    hafiz: Hafiz,
    quran: Quran,
    onStartMemorize: (Portion) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSets: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val today = Dates.today()
    val todayPortions = hafiz.portionsOn(today)
    val pending = todayPortions.filter { !it.done }
    val late = hafiz.plan?.portions?.filter { !it.done && it.date < today } ?: emptyList()
    val due = hafiz.dueReviews()
    val near = due.filter { !it.far }
    val far = due.filter { it.far }
    val total = quran.totalAyahs()
    val memorized = hafiz.memorizedAyahs()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Green, GreenMid, GreenSoft)))
                .padding(horizontal = 18.dp)
                .padding(top = 22.dp, bottom = 22.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "حافظون",
                            style = MaterialTheme.typography.displayMedium,
                            color = Cream
                        )
                        Text(
                            "${Dates.weekday(today)} ${Dates.pretty(today)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xCCF7F2E7)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                            .clickable { onOpenSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Ico.Settings,
                            contentDescription = "الإعدادات",
                            tint = Cream,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                val plan = hafiz.plan
                if (plan == null) {
                    Surface(
                        color = Color(0x14FFFFFF),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                "ابدأ رحلتك في الحفظ",
                                style = MaterialTheme.typography.titleMedium,
                                color = Cream
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "حدّد سورة أو جزء، وكم آية في اليوم، والتطبيق يقسّمها عليك يوم بيوم.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xCCF7F2E7)
                            )
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = Gold,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable { onOpenPlan() }
                            ) {
                                Text(
                                    "أنشئ خطة الحفظ",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Green,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = Color(0x1FFFFFFF),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "ورد اليوم",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xCCF7F2E7)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val headline = when {
                                        todayPortions.isEmpty() && late.isEmpty() -> "لا يوجد ورد اليوم"
                                        pending.isEmpty() && late.isEmpty() -> "أتممت ورد اليوم"
                                        late.isNotEmpty() -> "عليك ورد متأخر"
                                        else -> pending.first().let { quran.rangeText(it.surah, it.from, it.to) }
                                    }
                                    Text(
                                        headline,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Cream
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    if (pending.isNotEmpty() || late.isNotEmpty()) {
                                        val shown = if (late.isNotEmpty()) late else pending
                                        Text(
                                            "${shown.sumOf { it.to - it.from + 1 }} آية • ${shown.size} مقطع",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0x99F7F2E7)
                                        )
                                    } else {
                                        Text(
                                            "بارك الله فيك، واصل المراجعة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0x99F7F2E7)
                                        )
                                    }
                                }
                                val dayTotal = todayPortions.sumOf { it.to - it.from + 1 }
                                val dayDone = todayPortions.filter { it.done }.sumOf { it.to - it.from + 1 }
                                val progress = if (dayTotal == 0) 1f else dayDone.toFloat() / dayTotal
                                Ring(progress = progress, size = 68.dp, stroke = 7.dp) {
                                    Text(
                                        "${(progress * 100).toInt()}%",
                                        color = Cream,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            val target = (if (late.isNotEmpty()) late else pending).firstOrNull()
                            if (target != null) {
                                Surface(
                                    color = Gold,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.clickable { onStartMemorize(target) }
                                ) {
                                    Text(
                                        "ابدأ الحفظ",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Green,
                                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 18.dp)) {

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    value = hafiz.streak().toString(),
                    label = "يوم متصل",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = memorized.toString(),
                    label = "آية محفوظة",
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    value = due.size.toString(),
                    label = "مراجعة اليوم",
                    modifier = Modifier.weight(1f)
                )
            }

            SectionTitle("المراجعة", "التفاصيل") { onOpenReview() }
            SoftCard {
                Column {
                    ReviewRow(
                        title = "مراجعة قريبة",
                        subtitle = "آخر ما حفظته خلال الأسبوع",
                        count = near.size,
                        tint = GreenSoft
                    )
                    Spacer(Modifier.height(10.dp))
                    ReviewRow(
                        title = "مراجعة بعيدة",
                        subtitle = "القديم الذي يحتاج تثبيتًا",
                        count = far.size,
                        tint = Gold
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = if (due.isEmpty()) CreamDeep else Green,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenReview() }
                    ) {
                        Text(
                            if (due.isEmpty()) "لا توجد مراجعات مستحقة" else "ابدأ المراجعة (${due.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (due.isEmpty()) Muted else Cream,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            }

            SectionTitle("آياتي", "إضافة") { onOpenSets() }
            SoftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GoldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("۞", color = Green, fontSize = 20.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "آيات محددة أحفظها بنفسي",
                            style = MaterialTheme.typography.titleSmall,
                            color = Ink
                        )
                        Text(
                            if (hafiz.sets.isEmpty()) "لم تُضف آيات بعد" else "${hafiz.sets.size} مجموعة • ${hafiz.sets.count { it.memorized }} محفوظة",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                    Icon(Ico.ChevronLeft, contentDescription = null, tint = Muted)
                }
            }

            SectionTitle("تقدمك", "الإحصائيات") { onOpenStats() }
            SoftCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$memorized",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Green
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "من $total آية",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Muted
                        )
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
                        color = Gold,
                        trackColor = CreamDeep
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Ico.Flame,
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "أفضل سلسلة: ${hafiz.doneDays()} يوم مكتمل",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                }
            }

            if (late.isNotEmpty()) {
                SectionTitle("متأخر")
                SoftCard(background = Color(0xFFFBF1E4)) {
                    Column {
                        Text(
                            "${late.size} مقطع لم يُحفظ بعد",
                            style = MaterialTheme.typography.titleSmall,
                            color = Rose
                        )
                        Text(
                            "يمكنك تعويضه اليوم أو من شاشة الخطة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ReviewRow(title: String, subtitle: String, count: Int, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(tint)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Pill("$count", bg = if (count > 0) GoldSoft else CreamDeep, fg = if (count > 0) Green else Muted)
    }
}
