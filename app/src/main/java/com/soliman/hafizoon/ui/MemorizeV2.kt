package com.soliman.hafizoon.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.soliman.hafizoon.data.MushafData
import com.soliman.hafizoon.data.MushafImages
import com.soliman.hafizoon.data.Quran
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MemorizeV2(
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
    val d = LocalDirection.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { Player(ctx) }
    val recorder = remember { Recorder(ctx) }
    val reciter = reciterById(hafiz.settings.reciter)
    val title = quran.rangeText(surah, from, to)

    MushafData.load(ctx)
    val page = remember(surah, from) { MushafData.pageFor(surah, from) }
    val boxes = remember(page, surah, from, to) { MushafData.boxesFor(page, surah, from, to) }

    var bitmap by remember(page) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(page) { mutableStateOf(true) }
    var hidden by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(setOf<Int>()) }
    var marked by remember { mutableStateOf(setOf<Int>()) }
    var playingAyah by remember { mutableStateOf<Int?>(null) }
    var recordingError by remember { mutableStateOf<String?>(null) }
    var showFinish by remember { mutableStateOf(false) }
    var lastRecording by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(page, d.dark) {
        loading = true
        bitmap = withContext(Dispatchers.IO) { MushafImages.bitmap(ctx, page, d.dark) }
        loading = false
    }

    DisposableEffect(Unit) {
        onDispose {
            player.stop()
            recorder.stop()
        }
    }

    fun playFrom(ayah: Int) {
        if (ayah > to) {
            playingAyah = null
            return
        }
        scope.launch {
            val f = AyahAudio.ensure(ctx, reciter, surah, ayah)
            if (f == null) {
                playingAyah = null
                return@launch
            }
            playingAyah = ayah
            player.play(f, "m-$surah-$ayah") { playFrom(ayah + 1) }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (!recorder.start()) recordingError = "لم نتمكن من بدء التسجيل"
        } else recordingError = "التسجيل يحتاج إذن الميكروفون"
    }

    Column(Modifier.fillMaxSize().background(d.bg)) {
        // top bar
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(d.surface).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Ico.Close, contentDescription = "رجوع", tint = d.ink, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = d.ink)
                Text(
                    "صفحة $page • ${reciter.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = d.muted
                )
            }
            Surface(
                color = d.primary,
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable {
                    hidden = !hidden
                    if (!hidden) revealed = emptySet()
                }
            ) {
                Text(
                    if (hidden) "أظهر" else "أخفِ",
                    style = MaterialTheme.typography.labelMedium,
                    color = d.onPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // mushaf page
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxHeight()
                    .aspectRatio(0.5f)
                    .align(Alignment.Center)
                    .then(
                        when (d.look) {
                            Look.Modern -> Modifier.shadow(14.dp, RoundedCornerShape(d.radius))
                            Look.Glass -> Modifier.shadow(18.dp, RoundedCornerShape(d.radius), ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.45f))
                            else -> Modifier.border(1.dp, d.line, RoundedCornerShape(d.radius * 0.5f))
                        }
                    )
                    .clip(RoundedCornerShape(if (d.look == Look.Modern || d.look == Look.Glass) d.radius else d.radius * 0.5f))
                    .background(if (d.dark) Color(0xFF0F1620) else Color.White)
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "صفحة $page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val scaleX = size.width / MushafData.pageWidth(page)
                        val scaleY = size.height / MushafData.pageHeight(page)
                        boxes.forEach { entry ->
                            val ayah = entry.first
                            val isCurrent = playingAyah == ayah
                            val isMarked = marked.contains(ayah)
                            val uncovered = !hidden || revealed.contains(ayah)
                            entry.second.forEach { r ->
                                val left = r[0] * scaleX
                                val top = r[1] * scaleY
                                val rectW = (r[2] - r[0]) * scaleX
                                val rectH = (r[3] - r[1]) * scaleY
                                val sz = Size(rectW.coerceAtLeast(1f), rectH.coerceAtLeast(1f))
                                if (!uncovered) {
                                    drawRect(
                                        color = if (d.dark) Color(0xFF1B2531).copy(alpha = 0.62f)
                                        else Color(0xFFFDFAF2).copy(alpha = 0.92f),
                                        topLeft = Offset(left, top),
                                        size = sz
                                    )
                                } else {
                                    if (isCurrent || isMarked) {
                                        drawRect(
                                            color = d.accent.copy(alpha = if (isCurrent) 0.28f else 0.15f),
                                            topLeft = Offset(left, top),
                                            size = sz
                                        )
                                        drawRect(
                                            color = d.accent.copy(alpha = 0.7f),
                                            topLeft = Offset(left, top),
                                            size = sz,
                                            style = Stroke(width = 2f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (hidden) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(boxes, hidden) {
                                    detectTapGestures { tap ->
                                        val fx = tap.x / (size.width.toFloat())
                                        val fy = tap.y / (size.height.toFloat())
                                        val designX = fx * MushafData.pageWidth(page)
                                        val designY = fy * MushafData.pageHeight(page)
                                        boxes.forEach { entry ->
                                            entry.second.forEach { r ->
                                                if (designX in r[0]..r[2] && designY in r[1]..r[3]) {
                                                    revealed = revealed + entry.first
                                                }
                                            }
                                        }
                                    }
                                }
                        )
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (loading) {
                            CircularProgressIndicator(color = d.primary, strokeWidth = 3.dp)
                            Spacer(Modifier.height(12.dp))
                            Text("جاري تحميل الصفحة", style = MaterialTheme.typography.bodySmall, color = d.muted)
                        } else {
                            Text("لا يوجد اتصال", style = MaterialTheme.typography.bodySmall, color = d.muted)
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = d.primary,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        loading = true
                                        bitmap = withContext(Dispatchers.IO) { MushafImages.bitmap(ctx, page, d.dark) }
                                        loading = false
                                    }
                                }
                            ) {
                                Text(
                                    "إعادة المحاولة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = d.onPrimary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            if (hidden) "الآيات مغطاة — اضغط «أظهر» لترجع تشوفها، أو اضغط على آية واحدة لكشفها"
            else "الآيات ظاهرة — اقرأ واسمع، ولما تحب تسمّع من دماغك اضغط «أخفِ»",
            style = MaterialTheme.typography.bodySmall,
            color = d.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 6.dp)
        )

        // controls
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Control(
                    d,
                    icon = if (playingAyah != null) Ico.Stop else Ico.Play,
                    label = if (playingAyah != null) "إيقاف" else "تلاوة",
                    active = playingAyah != null,
                    modifier = Modifier.weight(1f)
                ) {
                    if (playingAyah != null) {
                        player.stop()
                        playingAyah = null
                    } else playFrom(from)
                }
                Control(
                    d,
                    icon = if (recorder.recording) Ico.Stop else Ico.Mic,
                    label = if (recorder.recording) "أوقف" else "سجّل",
                    active = recorder.recording,
                    modifier = Modifier.weight(1f)
                ) {
                    if (recorder.recording) {
                        val res = recorder.stop()
                        if (res != null) {
                            lastRecording = res.first
                            hafiz.addRecording(res.first.absolutePath, title, res.second)
                        }
                    } else {
                        val granted = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            if (!recorder.start()) recordingError = "لم نتمكن من بدء التسجيل"
                        } else permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                Control(
                    d,
                    icon = Ico.Check,
                    label = "أنهيت",
                    active = false,
                    modifier = Modifier.weight(1f)
                ) { showFinish = true }
            }
            if (recordingError != null) {
                Spacer(Modifier.height(6.dp))
                Text(recordingError!!, style = MaterialTheme.typography.bodySmall, color = d.accent)
            }
        }
    }

    if (showFinish) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFinish = false },
            containerColor = d.surface,
            title = { Text("أتممت هذا الورد؟", style = MaterialTheme.typography.titleMedium, color = d.ink) },
            text = {
                Text(
                    "سيُضاف إلى مراجعتك القريبة ويبدأ جدول المراجعة من الغد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = d.muted
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showFinish = false
                    if (portionId != null) hafiz.completePortion(portionId)
                    if (setId != null) hafiz.markSetMemorized(setId)
                    player.stop()
                    onFinished()
                }) { Text("نعم، تم", color = d.primary) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showFinish = false }) {
                    Text("ليس بعد", color = d.muted)
                }
            }
        )
    }
}

@Composable
private fun Control(
    d: Direction,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .then(
                when (d.look) {
                    Look.Modern -> Modifier.shadow(6.dp, RoundedCornerShape(d.radius * 0.6f))
                    Look.Glass -> Modifier.shadow(10.dp, RoundedCornerShape(d.radius * 0.6f), ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.4f))
                    else -> Modifier.border(1.dp, d.line, RoundedCornerShape(d.radius * 0.6f))
                }
            ),
        shape = RoundedCornerShape(d.radius * 0.6f),
        color = if (active) d.primary else if (d.look == Look.Glass) Color.White.copy(alpha = if (d.dark) 0.16f else 0.55f) else d.surface
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) d.onPrimary else d.ink,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) d.onPrimary else d.ink
            )
        }
    }
}
