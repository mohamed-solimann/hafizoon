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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soliman.hafizoon.audio.AyahAudio
import com.soliman.hafizoon.audio.Player
import com.soliman.hafizoon.audio.reciterById
import com.soliman.hafizoon.data.AyahState
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.SrsStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * سجل الأخطاء: the ayahs that cost him the most, with the text he actually stumbled on,
 * playable as one continuous list so he can hear them back to back instead of tapping
 * through them one by one.
 */
@Composable
fun ErrorLogScreen(
    hafiz: Hafiz,
    quran: Quran,
    srs: SrsStore,
    onBack: () -> Unit
) {
    val d = LocalDirection.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { Player(ctx) }
    val reciter = remember(hafiz.settings.reciter) { reciterById(hafiz.settings.reciter) }
    val listState = rememberLazyListState()

    val list = remember {
        srs.all()
            .filter { it.lapses > 0 || it.hints > 0 }
            .sortedWith(
                compareByDescending<AyahState> { it.lapses }
                    .thenByDescending { it.hints }
                    .thenBy { it.score }
            )
    }

    // -1 = idle, otherwise the row the player is on right now
    var index by remember { mutableStateOf(-1) }
    var paused by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var session by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            session++
            player.stop()
        }
    }

    // keep the playing ayah on screen without stealing the header away when the list is short
    LaunchedEffect(index) {
        if (index >= 0) {
            val target = index + 1
            val visible = listState.layoutInfo.visibleItemsInfo.any { it.index == target }
            if (!visible) listState.animateScrollToItem(target)
        }
    }

    fun halt() {
        session++
        player.stop()
        index = -1
        paused = false
    }

    /** Plays [from] to the end, one ayah after another, and pre-loads the next one while it plays. */
    fun startPlaylist(from: Int) {
        session++
        val me = session
        index = from
        paused = false
        note = null
        scope.launch {
            var i = from
            var misses = 0
            while (i >= 0 && i < list.size && me == session) {
                index = i
                val a = list[i]
                val file = AyahAudio.ensure(ctx, reciter, a.surah, a.ayah)
                if (me != session) return@launch
                if (file == null) {
                    misses++
                    if (misses >= 3) {
                        note = "مش قادر أنزّل التلاوة. اتأكد من النت وجرّب تاني."
                        break
                    }
                    i++
                    continue
                }
                misses = 0
                list.getOrNull(i + 1)?.let { next ->
                    scope.launch { AyahAudio.ensure(ctx, reciter, next.surah, next.ayah) }
                }
                val done = CompletableDeferred<Unit>()
                player.play(file, "${a.surah}:${a.ayah}") { done.complete(Unit) }
                done.await()
                if (me != session) return@launch
                delay(700)
                i++
            }
            if (me == session) {
                index = -1
                paused = false
            }
        }
    }

    fun togglePause() {
        if (paused) {
            player.resume()
            paused = false
        } else {
            player.pause()
            paused = true
        }
    }

    val active = index >= 0
    val total = list.size
    val due = list.count { it.nextDue.isNotEmpty() && it.nextDue <= Dates.today() }

    GlassBackground(d) {
        LazyColumn(Modifier.fillMaxSize(), state = listState) {
            item {
                Column {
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
                            Text("سجل الأخطاء", style = MaterialTheme.typography.titleLarge, color = d.ink)
                            Text(
                                when {
                                    total == 0 -> "لسه مفيش آيات متعثرة"
                                    due > 0 -> "$total آية بتتعبك • $due مستحقة النهاردة"
                                    else -> "$total آية بتتعبك — اسمعهم ورا بعض"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 26.dp) {
                        Column(Modifier.padding(16.dp)) {
                            GlassButton(
                                d,
                                strong = true,
                                label = when {
                                    !active -> "شغّل القائمة كاملة"
                                    paused -> "كمّل من حيث وقفت"
                                    else -> "وقّف مؤقتًا"
                                },
                                onClick = {
                                    when {
                                        !active -> if (list.isNotEmpty()) startPlaylist(0)
                                        paused -> togglePause()
                                        else -> togglePause()
                                    }
                                }
                            )

                            if (active) {
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "الآية ${index + 1} من $total",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = d.ink
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        "من الأول",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = d.muted,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { startPlaylist(0) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "إيقاف",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = d.muted,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { halt() }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                note ?: if (total == 0)
                                    "أول ما تتعثر في آية في ورد المراجعة، هتظهر هنا مع عدد المرات."
                                else "الترتيب من الأكتر تعثرًا للأقل، وكل آية بتتقرا كاملة قبل اللي بعدها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (note != null) d.primary else d.muted
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
            }

            itemsIndexed(list) { i, a ->
                val on = index == i
                val isPlaying = on && !paused
                Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
                    GlassCard(
                        d,
                        Modifier.fillMaxWidth(),
                        radius = 22.dp,
                        tint = if (on) d.primary.copy(alpha = if (d.dark) 0.22f else 0.14f) else null
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { if (on) togglePause() else startPlaylist(i) }
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (on) d.primary.copy(alpha = 0.28f) else d.accent.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (isPlaying) Ico.Pause else Ico.Play,
                                    contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = d.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        quran.rangeText(a.surah, a.ayah, a.ayah),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = d.ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${i + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = d.muted,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    quran.ayahText(a.surah, a.ayah),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = d.ink.copy(alpha = 0.82f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "تعثرت ${a.lapses} • تلميحات ${a.hints} • درجة ${a.score}" +
                                        if (a.nextDue.isNotEmpty() && a.nextDue <= Dates.today()) " • مستحقة" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = d.muted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(Modifier.height(28.dp)) {}
            }
        }
    }
}
