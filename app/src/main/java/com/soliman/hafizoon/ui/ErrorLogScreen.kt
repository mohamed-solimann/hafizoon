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
import androidx.compose.runtime.DisposableEffect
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
import kotlinx.coroutines.launch

/**
 * سجل الأخطاء: the ayahs that cost him the most, playable as one continuous list so he can
 * hear them back to back instead of tapping through them.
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

    var playing by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var list by remember { mutableStateOf(emptyList<AyahState>()) }

    DisposableEffect(Unit) {
        list = srs.all()
            .filter { it.lapses > 0 || it.hints > 0 }
            .sortedWith(compareByDescending<AyahState> { it.lapses }.thenByDescending { it.hints }.thenBy { it.score })
        onDispose { player.stop() }
    }

    fun playAt(index: Int) {
        if (index >= list.size) {
            running = false
            playing = null
            return
        }
        val a = list[index]
        val key = "${a.surah}:${a.ayah}"
        playing = key
        scope.launch {
            val f = AyahAudio.ensure(ctx, reciter, a.surah, a.ayah)
            if (f == null) {
                running = false
                playing = null
                return@launch
            }
            player.play(f, key) { if (running) playAt(index + 1) else playing = null }
        }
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
                    Text("سجل الأخطاء", style = MaterialTheme.typography.titleLarge, color = d.ink)
                    Text(
                        if (list.isEmpty()) "لسه مفيش آيات متعثرة"
                        else "${list.size} آية بتتعبك — شغّلهم ورا بعض",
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
                        label = if (running) "أوقف التشغيل" else "شغّل الكل ورا بعض",
                        onClick = {
                            if (running) {
                                running = false
                                player.stop()
                                playing = null
                            } else if (list.isNotEmpty()) {
                                running = true
                                playAt(0)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (list.isEmpty())
                            "أول ما تتعثر في آية في ورد المراجعة، هتظهر هنا مع عدد المرات."
                        else "الترتيب من الأكتر تعثرًا للأقل، وكل آية بتتقرا كاملة قبل اللي بعدها.",
                        style = MaterialTheme.typography.bodySmall,
                        color = d.muted
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                list.forEachIndexed { index, a ->
                    val key = "${a.surah}:${a.ayah}"
                    val on = playing == key
                    GlassCard(d, Modifier.fillMaxWidth(), radius = 22.dp) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    running = false
                                    playAt(index)
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (on) d.primary.copy(alpha = 0.22f) else d.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (on) Ico.Pause else Ico.Play,
                                    contentDescription = null,
                                    tint = d.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    quran.rangeText(a.surah, a.ayah, a.ayah),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = d.ink
                                )
                                Text(
                                    "تعثرت ${a.lapses} • تلميحات ${a.hints} • درجة ${a.score}" +
                                        if (a.nextDue.isNotEmpty() && a.nextDue <= Dates.today()) " • مستحقة" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = d.muted
                                )
                            }
                            Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = d.muted, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}
