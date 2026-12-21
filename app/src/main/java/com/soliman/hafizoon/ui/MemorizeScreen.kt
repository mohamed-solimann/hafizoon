package com.soliman.hafizoon.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.soliman.hafizoon.audio.Recorder
import com.soliman.hafizoon.audio.reciterById
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun MemorizeScreen(
    hafiz: Hafiz,
    quran: Quran,
    surah: Int,
    from: Int,
    to: Int,
    portionId: String?,
    setId: String?,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { Player(ctx) }
    val recorder = remember { Recorder(ctx) }
    val reciter = reciterById(hafiz.settings.reciter)
    val ayahs = remember(surah, from, to) { quran.ayahsOf(surah, from, to) }

    var hidden by remember { mutableStateOf(hafiz.settings.hideDefault) }
    var revealed by remember { mutableStateOf(setOf<Int>()) }
    var marked by remember { mutableStateOf(setOf<Int>()) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0) }
    var loadingAudio by remember { mutableStateOf(false) }
    var playingAyah by remember { mutableStateOf<Int?>(null) }
    var sequenceActive by remember { mutableStateOf(false) }
    var seqIndex by remember { mutableStateOf(0) }
    var seqRound by remember { mutableStateOf(0) }
    var showFinish by remember { mutableStateOf(false) }
    var lastRecording by remember { mutableStateOf<File?>(null) }
    var recordingError by remember { mutableStateOf<String?>(null) }
    val title = quran.rangeText(surah, from, to)
    val recordings = hafiz.recordings.filter { it.title == title }

    DisposableEffect(Unit) {
        onDispose {
            player.stop()
            recorder.stop()
        }
    }

    fun playAt(index: Int) {
        if (index >= ayahs.size) {
            if (seqRound + 1 < hafiz.settings.repeat) {
                seqRound += 1
                playAt(0)
            } else {
                sequenceActive = false
                playingAyah = null
            }
            return
        }
        seqIndex = index
        val a = ayahs[index].first
        scope.launch {
            val f = AyahAudio.ensure(ctx, reciter, surah, a)
            if (f == null) {
                sequenceActive = false
                playingAyah = null
                return@launch
            }
            playingAyah = a
            player.play(f, "$surah-$a") { playAt(index + 1) }
        }
    }

    fun startSequence() {
        sequenceActive = true
        seqRound = 0
        seqIndex = 0
        scope.launch {
            downloading = true
            downloadProgress = 0
            var done = 0
            for (a in from..to) {
                AyahAudio.ensure(ctx, reciter, surah, a)
                done++
                downloadProgress = done
            }
            downloading = false
            playAt(0)
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (recorder.start()) {
                lastRecording = null
            } else {
                recordingError = "لم نتمكن من بدء التسجيل على هذا الجهاز"
            }
        } else {
            recordingError = "التسجيل يحتاج إذن الميكروفون"
        }
    }

    fun toggleRecording() {
        if (recorder.recording) {
            val result = recorder.stop()
            if (result != null) {
                lastRecording = result.first
                hafiz.addRecording(result.first.absolutePath, title, result.second)
            }
        } else {
            val granted = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                if (!recorder.start()) recordingError = "لم نتمكن من بدء التسجيل على هذا الجهاز"
            } else {
                permission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        HeaderBar(
            title = title,
            subtitle = "${ayahs.size} آية • ${reciter.name}",
            onBack = onBack,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (hidden) Gold else Color(0x22FFFFFF))
                        .clickable {
                            hidden = !hidden
                            revealed = emptySet()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (hidden) "أظهر" else "أخفِ",
                        color = if (hidden) Green else Cream,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        )

        LinearProgressIndicator(
            progress = { marked.size.toFloat() / ayahs.size.coerceAtLeast(1) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = Gold,
            trackColor = CreamDeep
        )

        if (downloading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GoldSoft)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "جاري تجهيز التلاوة $downloadProgress/${ayahs.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Green
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    if (hidden) "اضغط على أي آية لكشفها، وسمّع من ذاكرتك."
                    else "اقرأ الآيات، واستمع للتلاوة، ثم أخفِ الآيات وسمّع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
            items(ayahs) { pair ->
                val number = pair.first
                val text = pair.second
                val isHidden = hidden && !revealed.contains(number)
                val isMarked = marked.contains(number)
                Surface(
                    color = if (isMarked) Color(0xFFF3F7F1) else Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (isMarked) Color(0xFFCFE0C9) else Line, RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(CreamDeep),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$number",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Green
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                scope.launch {
                                    loadingAudio = true
                                    val f = AyahAudio.ensure(ctx, reciter, surah, number)
                                    loadingAudio = false
                                    if (f != null) {
                                        sequenceActive = false
                                        playingAyah = number
                                        player.play(f, "$surah-$number") { playingAyah = null }
                                    }
                                }
                            }) {
                                Icon(
                                    if (playingAyah == number) Ico.Pause else Ico.Play,
                                    contentDescription = "تشغيل الآية",
                                    tint = GreenSoft
                                )
                            }
                            IconButton(onClick = {
                                marked = if (isMarked) marked - number else marked + number
                            }) {
                                Icon(
                                    Ico.Check,
                                    contentDescription = "حفظتها",
                                    tint = if (isMarked) Green else Color(0xFFB9C3BC)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (isHidden) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CreamDeep)
                                    .clickable { revealed = revealed + number }
                                    .padding(vertical = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "اضغط للكشف",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Muted
                                )
                            }
                        } else {
                            Text(
                                text,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 23.sp,
                                    lineHeight = 44.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = Ink,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(
                        label = if (sequenceActive) "إيقاف" else "تشغيل الورد",
                        icon = if (sequenceActive) Ico.Stop else Ico.Play,
                        tint = Green,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (sequenceActive) {
                            sequenceActive = false
                            player.stop()
                            playingAyah = null
                        } else {
                            startSequence()
                        }
                    }
                    ActionTile(
                        label = if (recorder.recording) "أوقف التسجيل" else "سجّل تسميعي",
                        icon = if (recorder.recording) Ico.Stop else Ico.Mic,
                        tint = if (recorder.recording) Rose else Green,
                        modifier = Modifier.weight(1f)
                    ) { toggleRecording() }
                }
                if (lastRecording != null || recordings.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("تسجيلاتي", style = MaterialTheme.typography.titleSmall, color = Ink)
                    Spacer(Modifier.height(6.dp))
                    val shown = recordings.takeLast(3).reversed()
                    shown.forEach { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .clickable {
                                    val f = File(r.path)
                                    if (f.exists()) {
                                        player.play(f, r.id) {}
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Ico.Play,
                                contentDescription = null,
                                tint = GreenSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${Dates.pretty(r.date)} • ${r.ms / 1000} ثانية",
                                style = MaterialTheme.typography.bodySmall,
                                color = Ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text("اسمع", style = MaterialTheme.typography.labelSmall, color = Muted)
                        }
                    }
                }
                if (recordingError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(recordingError!!, style = MaterialTheme.typography.bodySmall, color = Rose)
                }
                Spacer(Modifier.height(80.dp))
            }
        }

        Surface(color = Color.White, shadowElevation = 12.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${marked.size} من ${ayahs.size} آية",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink
                    )
                    Text(
                        if (marked.size == ayahs.size) "جاهز للإتمام" else "علّم الآيات التي حفظتها",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                Surface(
                    color = Green,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable {
                        showFinish = true
                    }
                ) {
                    Text(
                        "أنهيت الحفظ",
                        color = Cream,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }

    if (showFinish) {
        AlertDialog(
            onDismissRequest = { showFinish = false },
            title = { Text("أتممت هذا الورد؟", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "سيُضاف إلى مراجعتك القريبة، وستبدأ مراجعاته بعد يوم.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showFinish = false
                    if (portionId != null) hafiz.completePortion(portionId)
                    if (setId != null) hafiz.markSetMemorized(setId)
                    player.stop()
                    onFinished()
                }) { Text("نعم، تم", color = Green) }
            },
            dismissButton = {
                TextButton(onClick = { showFinish = false }) { Text("ليس بعد", color = Muted) }
            },
            containerColor = Cream
        )
    }
}

@Composable
private fun ActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Ink)
        }
    }
}
