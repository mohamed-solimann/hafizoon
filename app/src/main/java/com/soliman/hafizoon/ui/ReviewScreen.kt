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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.audio.AyahAudio
import com.soliman.hafizoon.audio.Player
import com.soliman.hafizoon.audio.reciterById
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.ReviewItem
import kotlinx.coroutines.launch

@Composable
fun ReviewScreen(
    hafiz: Hafiz,
    quran: Quran,
    onBack: () -> Unit,
    onOpenItem: (ReviewItem) -> Unit
) {
    val pal = LocalPal.current
    val due = hafiz.dueReviews()
    val near = due.filter { !it.far }
    val far = due.filter { it.far }
    val upcoming = hafiz.reviews
        .filter { it.nextReview > Dates.today() }
        .sortedBy { it.nextReview }
        .take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        HeaderBar(
            title = "المراجعة",
            subtitle = "${due.size} مستحقة اليوم • ${hafiz.reviews.size} مقطع محفوظ",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("${near.size}", "مراجعة قريبة", modifier = Modifier.weight(1f))
                    StatCard("${far.size}", "مراجعة بعيدة", modifier = Modifier.weight(1f))
                    StatCard("${hafiz.doneDays()}", "يوم مكتمل", modifier = Modifier.weight(1f))
                }
                if (due.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    EmptyBox(
                        title = "لا شيء مستحق الآن",
                        text = "كل مقاطعك مراجعتها مؤجلة. عد غدًا أو احفظ وردًا جديدًا."
                    )
                }
                if (near.isNotEmpty()) {
                    SectionTitle("مراجعة قريبة")
                }
            }
            items(near) { item ->
                ReviewRowCard(quran, item) { onOpenItem(item) }
            }
            item {
                if (far.isNotEmpty()) SectionTitle("مراجعة بعيدة")
            }
            items(far) { item ->
                ReviewRowCard(quran, item) { onOpenItem(item) }
            }
            item {
                if (upcoming.isNotEmpty()) {
                    SectionTitle("قادمة")
                    upcoming.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                Dates.pretty(item.nextReview),
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted,
                                modifier = Modifier.width(64.dp)
                            )
                            Text(
                                quran.rangeText(item.surah, item.from, item.to),
                                style = MaterialTheme.typography.bodyMedium,
                                color = pal.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${item.count} آية",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.muted
                            )
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun ReviewRowCard(quran: Quran, item: ReviewItem, onClick: () -> Unit) {
    val pal = LocalPal.current
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, pal.line, RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Text("${item.count}", color = pal.primary, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    quran.rangeText(item.surah, item.from, item.to),
                    style = MaterialTheme.typography.titleSmall,
                    color = pal.ink
                )
                Text(
                    "المرحلة ${item.stage + 1} • آخر مراجعة ${Dates.pretty(item.lastReview)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.muted
                )
            }
            Icon(Ico.ChevronLeft, contentDescription = null, tint = pal.muted)
        }
    }
}

@Composable
fun ReviewFlowScreen(
    hafiz: Hafiz,
    quran: Quran,
    item: ReviewItem,
    onBack: () -> Unit,
    onGraded: () -> Unit
) {
    val pal = LocalPal.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { Player(ctx) }
    val reciter = reciterById(hafiz.settings.reciter)
    val ayahs = remember(item.surah, item.from, item.to) { quran.ayahsOf(item.surah, item.from, item.to) }
    var hidden by remember { mutableStateOf(true) }
    var playingAyah by remember { mutableStateOf<Int?>(null) }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        HeaderBar(
            title = quran.rangeText(item.surah, item.from, item.to),
            subtitle = "مراجعة • ${item.count} آية",
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (hidden) pal.accent else Color(0x22FFFFFF))
                        .clickable {
                            hidden = !hidden
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (hidden) "أظهر" else "أخفِ",
                        color = if (hidden) pal.primary else pal.bg,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "اقرأ من ذاكرتك، ثم اكشف الآيات للتحقق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.muted
                )
            }
            items(ayahs) { pair ->
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, pal.line, RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(pal.surfaceAlt),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${pair.first}", style = MaterialTheme.typography.labelSmall, color = pal.primary)
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                scope.launch {
                                    val f = AyahAudio.ensure(ctx, reciter, item.surah, pair.first)
                                    if (f != null) {
                                        playingAyah = pair.first
                                        player.play(f, "r-${item.surah}-${pair.first}") { playingAyah = null }
                                    }
                                }
                            }) {
                                Icon(Ico.Play, contentDescription = "تشغيل", tint = pal.muted)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        if (hidden) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(pal.surfaceAlt)
                                    .padding(vertical = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("سمّع من ذاكرتك", style = MaterialTheme.typography.bodySmall, color = pal.muted)
                            }
                        } else {
                            Text(
                                pair.second,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    lineHeight = 44.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = pal.ink,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
        Surface(color = Color.White, shadowElevation = 12.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = pal.primary,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            player.stop()
                            hafiz.gradeReview(item.id, true)
                            onGraded()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Ico.Check, contentDescription = null, tint = pal.bg, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("حفظتها", color = pal.bg, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Surface(
                    color = pal.surfaceAlt,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            player.stop()
                            hafiz.gradeReview(item.id, false)
                            onGraded()
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Ico.Refresh, contentDescription = null, tint = pal.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("راجعها تاني", color = pal.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
