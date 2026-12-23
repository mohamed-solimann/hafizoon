package com.soliman.hafizoon.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Portion
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.SrsStore

@Composable
fun HomeGlass(
    hafiz: Hafiz,
    quran: Quran,
    onStartMemorize: (Portion) -> Unit,
    onOpenPlan: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenSets: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    srs: SrsStore? = null,
    onOpenWird: () -> Unit = {},
    onOpenErrors: () -> Unit = {}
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
    val done = todayPortions.filter { it.done }.sumOf { it.to - it.from + 1 }
    val all = todayPortions.sumOf { it.to - it.from + 1 }
    val progress = if (all == 0) 0f else done.toFloat() / all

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
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("حافظون", style = MaterialTheme.typography.displayLarge, color = d.ink, fontSize = 36.sp)
                    Text(
                        "${Dates.weekday(today)} ${Dates.pretty(today)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = d.muted
                    )
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (d.dark) 0.14f else 0.5f))
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Ico.Settings, contentDescription = "الإعدادات", tint = d.ink, modifier = Modifier.size(19.dp))
                }
            }

            Spacer(Modifier.height(16.dp))

            GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 30.dp) {
                Column(Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ورد اليوم", style = MaterialTheme.typography.bodySmall, color = d.muted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (target == null) "لا ورد متبقٍ اليوم"
                                else quran.rangeText(target.surah, target.from, target.to),
                                style = MaterialTheme.typography.titleLarge,
                                color = d.ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (target == null) "أتممت وردك، بارك الله فيك"
                                else "${target.to - target.from + 1} آية • ${if (target.date == today) "اليوم" else "متأخر"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                        }
                        Ring(
                            progress = progress,
                            size = 64.dp,
                            stroke = 6.dp,
                            color = d.primary,
                            track = d.ink.copy(alpha = 0.12f)
                        ) {
                            Text("${(progress * 100).toInt()}%", color = d.ink, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    GlassButton(
                        d,
                        strong = true,
                        label = if (target == null) "الخطة" else "ابدأ الحفظ",
                        onClick = { if (target != null) onStartMemorize(target) else onOpenPlan() }
                    )
                }
            }

            if (srs != null) {
                Spacer(Modifier.height(10.dp))
                WirdCard(srs = srs, onOpen = onOpenWird)
                val weak = srs.all().count { it.lapses > 0 || it.hints > 0 }
                Spacer(Modifier.height(10.dp))
                GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 22.dp) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpenErrors() }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(d.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Ico.Flame, contentDescription = null, tint = d.ink, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("سجل الأخطاء", style = MaterialTheme.typography.titleSmall, color = d.ink)
                            Text(
                                if (weak == 0) "لسه مفيش آيات متعثرة"
                                else "$weak آية بتتعبك — اسمعهم ورا بعض",
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                        }
                        Icon(Ico.ChevronLeft, contentDescription = null, tint = d.muted)
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassTile(d, "${hafiz.streak()}", "يوم متصل", Modifier.weight(1f))
                GlassTile(d, "$memorized", "آية محفوظة", Modifier.weight(1f))
                GlassTile(d, "${due.size}", "مراجعة اليوم", Modifier.weight(1f))
            }

            GlassHead(d, "المراجعة", "عرض الكل", onOpenReview)
            GlassCard(d, Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(18.dp)) {
                    GlassLine(d, "مراجعة قريبة", "آخر ما حفظته هذا الأسبوع", due.count { !it.far }, d.primary)
                    Spacer(Modifier.height(12.dp))
                    GlassLine(d, "مراجعة بعيدة", "القديم الذي يحتاج تثبيتًا", due.count { it.far }, d.accent)
                    Spacer(Modifier.height(16.dp))
                    GlassButton(
                        d,
                        label = if (due.isEmpty()) "لا مراجعات اليوم" else "ابدأ المراجعة • ${due.size}",
                        onClick = onOpenReview
                    )
                }
            }

            GlassHead(d, "آياتي", "إضافة", onOpenSets)
            GlassCard(d, Modifier.padding(horizontal = 16.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(d.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("۞", color = d.ink, fontSize = 19.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("آيات محددة تحفظها بنفسك", style = MaterialTheme.typography.titleSmall, color = d.ink)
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

            GlassHead(d, "تقدمك", "الإحصائيات", onOpenStats)
            GlassCard(d, Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$memorized", style = MaterialTheme.typography.headlineMedium, color = d.ink)
                        Spacer(Modifier.width(6.dp))
                        Text("من $total آية", style = MaterialTheme.typography.bodyMedium, color = d.muted)
                        Spacer(Modifier.weight(1f))
                        Text("${memorized * 100 / total}%", style = MaterialTheme.typography.labelLarge, color = d.ink)
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(d.ink.copy(alpha = 0.10f))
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

            Spacer(Modifier.height(118.dp))
        }
    }
}

@Composable
private fun GlassTile(d: Direction, value: String, label: String, modifier: Modifier = Modifier) {
    GlassCard(d, modifier, radius = 22.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = d.ink, fontSize = 22.sp)
            Text(label, style = MaterialTheme.typography.bodySmall, color = d.muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun GlassHead(d: Direction, title: String, action: String?, onAction: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = d.ink, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelMedium,
                color = d.ink.copy(alpha = 0.65f),
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

@Composable
private fun GlassLine(d: Direction, title: String, subtitle: String, count: Int, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(tint))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = d.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = d.muted)
        }
        Text("$count", style = MaterialTheme.typography.labelLarge, color = d.ink)
    }
}

@Composable
fun GlassNavBar(current: Dest, onPick: (Dest) -> Unit) {
    val d = LocalDirection.current
    val tabs = listOf(
        LiquidNavItem("اليوم", Ico.NavHome) to Dest.Home,
        LiquidNavItem("الخطة", Ico.NavPlan) to Dest.Plan,
        LiquidNavItem("المراجعة", Ico.NavReview) to Dest.Review,
        LiquidNavItem("آياتي", Ico.NavSets) to Dest.Sets,
        LiquidNavItem("تقدمي", Ico.NavStats) to Dest.Stats
    )
    val index = tabs.indexOfFirst { it.second::class == current::class }.coerceAtLeast(0)
    LiquidFloatingNavBar(d, tabs.map { it.first }, index, onSelect = { onPick(tabs[it].second) })
}
