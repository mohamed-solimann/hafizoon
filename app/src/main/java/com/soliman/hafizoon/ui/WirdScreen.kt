package com.soliman.hafizoon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberUpdatedState
import com.soliman.hafizoon.audio.AndroidSpeechSource
import com.soliman.hafizoon.audio.AyahAudio
import com.soliman.hafizoon.audio.LevenshteinAligner
import com.soliman.hafizoon.audio.SpeechConsent
import com.soliman.hafizoon.audio.SpeechProblem
import com.soliman.hafizoon.audio.TasmeeText
import com.soliman.hafizoon.audio.WordState
import com.soliman.hafizoon.audio.Player
import com.soliman.hafizoon.audio.Recorder
import com.soliman.hafizoon.audio.reciterById
import com.soliman.hafizoon.data.ArabicText
import com.soliman.hafizoon.data.AyahState
import com.soliman.hafizoon.data.Dates
import com.soliman.hafizoon.data.Hafiz
import com.soliman.hafizoon.data.Quran
import com.soliman.hafizoon.data.Similar
import com.soliman.hafizoon.data.Similars
import com.soliman.hafizoon.data.SrsStore
import com.soliman.hafizoon.data.Wird
import com.soliman.hafizoon.data.WirdSeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class HideMode(val label: String) {
    Whole("الآية"),
    FirstLetter("أول حرف"),
    Words("كلمات مختارة")
}

@Composable
fun WirdScreen(
    hafiz: Hafiz,
    quran: Quran,
    srs: SrsStore,
    onBack: () -> Unit,
    initialMode: HideMode = HideMode.Whole,
    forceAyah: String? = null,
    onOpenErrors: () -> Unit = {},
    onOpenExtra: () -> Unit = {}
) {
    val d = LocalDirection.current
    val today = Dates.today()

    var wird by remember { mutableStateOf<Wird?>(null) }
    var index by remember { mutableStateOf(0) }
    var mode by remember { mutableStateOf(initialMode) }
    var revealed by remember { mutableStateOf(false) }
    var hidden by remember { mutableStateOf(setOf<Int>()) }
    var fixed by remember { mutableStateOf(0) }
    var missed by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }
    var similars by remember { mutableStateOf<List<Similar>>(emptyList()) }
    var compare by remember { mutableStateOf<List<Similar>>(emptyList()) }

    LaunchedEffect(today) {
        WirdSeed.run(srs, hafiz.plan, hafiz.sets, hafiz.reviews, today)
        val base = srs.todayWord(20, today)
        val forced = forceAyah?.split(":")?.takeIf { it.size == 2 }
        wird = if (forced == null) base else {
            val su = forced[0].toIntOrNull() ?: 1
            val ay = forced[1].toIntOrNull() ?: 1
            val st = srs.stateFor(su, ay, today)
            base.copy(picks = listOf(st) + base.picks.filterNot { it.surah == su && it.ayah == ay })
        }
    }

    val w = wird
    val picks = w?.picks ?: emptyList()
    val current: AyahState? = picks.getOrNull(index)

    // look-alike detection runs once per ayah, off the main thread
    LaunchedEffect(current?.surah, current?.ayah) {
        val s = current ?: return@LaunchedEffect
        similars = withContext(Dispatchers.Default) { Similars.find(quran, s.surah, s.ayah) }
    }

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { Player(ctx) }
    val recorder = remember { Recorder(ctx) }
    val reciter = remember(hafiz.settings.reciter) { reciterById(hafiz.settings.reciter) }
    var take by remember(current?.surah, current?.ayah) { mutableStateOf(takeFile(ctx, current?.surah ?: 0, current?.ayah ?: 0)) }
    var recordingError by remember { mutableStateOf<String?>(null) }
    var takeSeconds by remember(current?.surah, current?.ayah) { mutableStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            player.stop()
            recorder.stop()
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            if (!recorder.start()) recordingError = "لم نتمكن من بدء التسجيل"
        } else recordingError = "التسجيل يحتاج إذن الميكروفون"
    }

    fun playReciter() {
        val s = current ?: return
        scope.launch {
            val f = AyahAudio.ensure(ctx, reciter, s.surah, s.ayah) ?: return@launch
            player.play(f, "ab-a-${s.surah}-${s.ayah}")
        }
    }

    fun toggleRecord() {
        val s = current ?: return
        if (recorder.recording) {
            val res = recorder.stop() ?: run {
                recordingError = "التسجيل فشل، جرّب تاني"
                return
            }
            val target = File(recDir(ctx), "ab_${s.surah}_${s.ayah}.m4a")
            try {
                if (target.exists()) target.delete()
                res.first.renameTo(target)
            } catch (e: Exception) {
            }
            take = if (target.exists()) target else res.first
            takeSeconds = (res.second / 1000).toInt()
        } else {
            val granted = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                if (!recorder.start()) recordingError = "لم نتمكن من بدء التسجيل"
            } else micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun playTake() {
        val f = take ?: return
        if (f.exists()) player.play(f, "ab-b")
    }

    val speech = remember { AndroidSpeechSource(ctx) }
    var listening by remember { mutableStateOf(false) }
    var confirmed by remember(current?.surah, current?.ayah) { mutableStateOf(0) }
    var speechStates by remember(current?.surah, current?.ayah) { mutableStateOf<List<WordState>?>(null) }
    var speechNote by remember(current?.surah, current?.ayah) { mutableStateOf<String?>(null) }
    var askOnline by remember { mutableStateOf(false) }

    val speechHandler = rememberUpdatedState<(String, Boolean) -> Unit> { text, isFinal ->
        val s = current ?: return@rememberUpdatedState
        val expected = TasmeeText.words(quran.ayahText(s.surah, s.ayah))
        val heard = TasmeeText.words(text)
        if (heard.isEmpty() || expected.isEmpty()) return@rememberUpdatedState
        val remaining = expected.drop(confirmed)
        if (remaining.isEmpty()) return@rememberUpdatedState
        val st = LevenshteinAligner.states(remaining, heard)
        val prefix = st.takeWhile { it == WordState.CORRECT }.size
        speechStates = List(confirmed) { WordState.CORRECT } + st
        if (isFinal) {
            confirmed = (confirmed + prefix).coerceAtMost(expected.size)
            if (confirmed >= expected.size) {
                speech.stop()
                listening = false
                speechNote = "سمّعت الآية كاملة — اضغط «ثبّت» لو تمام."
            }
        }
    }

    val speechError = rememberUpdatedState<(SpeechProblem, String) -> Unit> { problem, message ->
        if (problem != SpeechProblem.OTHER) listening = false
        speechNote = when (problem) {
            SpeechProblem.NO_LANGUAGE ->
                if (!SpeechConsent.allowed(ctx)) {
                    askOnline = true
                    null
                } else {
                    "التعرّف على العربي مش متاح على الموبايل ولا عبر النت. نزّل حزمة العربية من إعدادات الجهاز، أو شغّل التسميع من غير نت لما تتوفر."
                }
            SpeechProblem.NO_RECOGNIZER ->
                "الموبايل مالوش محرّك تعرّف على الكلام خالص. ثبّت تطبيق Google (فيه خدمة التعرّف) وجرّب تاني."
            SpeechProblem.NO_NETWORK ->
                "التعرّف محتاج نت والنت مش واصل. لما يرجع اضغط «ابدأ التسميع» تاني."
            SpeechProblem.PERMISSION -> "من غير إذن الميكروفون مش هقدر أسمعك."
            else -> message
        }
    }

    DisposableEffect(speech) {
        speech.onHeard = { t, f -> speechHandler.value(t, f) }
        speech.onError = { p, m -> speechError.value(p, m) }
        onDispose {
            speech.onHeard = null
            speech.onError = null
            speech.release()
        }
    }

    fun beginListening() {
        val granted = ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (hafiz.settings.speechOnline && !SpeechConsent.allowed(ctx)) {
            SpeechConsent.set(ctx, true)
        }
        if (!SpeechConsent.allowed(ctx) && !speech.isOnDevice()) {
            askOnline = true
            return
        }
        speechNote = null
        confirmed = 0
        speechStates = null
        speech.start()
        listening = true
    }

    fun stopListening() {
        speech.stop()
        listening = false
    }

    fun resetForNext() {
        revealed = false
        hidden = emptySet()
        compare = emptyList()
    }

    fun grade(remembered: Boolean) {
        val s = current ?: return
        player.stop()
        if (recorder.recording) recorder.stop()
        if (listening) stopListening()
        srs.record(s.surah, s.ayah, remembered, today)
        if (remembered) fixed++ else {
            missed++
            if (similars.isNotEmpty()) compare = similars
        }
        if (index + 1 >= picks.size) done = true else {
            index++
            resetForNext()
        }
    }

    if (askOnline) {
        AlertDialog(
            onDismissRequest = { askOnline = false },
            title = { Text("التسميع بالنت") },
            text = {
                Text(
                    "جهازك مش فيه حزمة العربية للتعرّف على الكلام من غير نت. " +
                        "لو كمّلت، صوتك هيتبعت لخدمة التعرّف عشان تتعرّف الكلمات. " +
                        "تقدر تقفل الخيار ده وتبقى التسميع على الجهاز بس."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    SpeechConsent.set(ctx, true)
                    hafiz.updateSettings(hafiz.settings.copy(speechOnline = true))
                    askOnline = false
                    beginListening()
                }) { Text("موافق، ابعت الصوت") }
            },
            dismissButton = {
                TextButton(onClick = {
                    SpeechConsent.set(ctx, false)
                    askOnline = false
                    speechNote = "التسميع بالنت مقفول. فعّل حزمة العربية في إعدادات الجهاز عشان يشتغل من غير نت."
                }) { Text("مش دلوقتي") }
            }
        )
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
                    Text(
                        "ورد المراجعة",
                        style = MaterialTheme.typography.titleLarge,
                        color = d.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        when {
                            w == null -> "جاري التجهيز"
                            picks.isEmpty() -> "لا شيء مستحق اليوم"
                            w.debtAyahs > 0 -> "${w.dueCount} آية مستحقة • دَين ${w.debtAyahs} من ${w.debtDays} يوم"
                            else -> "${w.dueCount} آية مستحقة اليوم"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = d.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (picks.isNotEmpty() && !done) {
                    Text(
                        "الآية ${(index + 1).coerceAtMost(picks.size)} من ${picks.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = d.ink,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeaderChip("احفظ زيادة", d.accent, onOpenExtra)
                HeaderChip("سجل الأخطاء", d.muted, onOpenErrors)
            }

            Spacer(Modifier.height(14.dp))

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
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                GlassButton(d, label = "أعد الورد من الأول", onClick = {
                                    index = 0
                                    fixed = 0
                                    missed = 0
                                    done = false
                                    resetForNext()
                                })
                            }
                            Box(Modifier.weight(1f)) {
                                GlassButton(d, strong = true, label = "تم", onClick = onBack)
                            }
                        }
                    }
                }

                current != null -> {
                    if (!done) {
                        ModeRow(
                            mode = mode,
                            onPick = {
                                mode = it
                                resetForNext()
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 28.dp) {
                        Column(Modifier.padding(20.dp)) {
                            Text(
                                quran.rangeText(current.surah, current.ayah, current.ayah),
                                style = MaterialTheme.typography.bodySmall,
                                color = d.muted
                            )
                            Spacer(Modifier.height(12.dp))

                            AyahBody(
                                quran = quran,
                                text = quran.ayahText(current.surah, current.ayah),
                                mode = mode,
                                revealed = revealed,
                                hidden = hidden,
                                similars = similars,
                                states = speechStates,
                                onRevealAll = {
                                    if (!revealed) {
                                        revealed = true
                                        srs.recordHint(current.surah, current.ayah)
                                    }
                                },
                                onToggleWord = { i, wasHidden ->
                                    hidden = if (wasHidden) hidden - i else hidden + i
                                    if (wasHidden) srs.recordHint(current.surah, current.ayah)
                                }
                            )

                            if (mode == HideMode.Words) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (similarWordsHint(similars)) "الكلمات المسطّرة بتتشابه مع آية تانية — اضغط أي كلمة تخفيها"
                                    else "اضغط على أي كلمة تخفيها، واضغط عليها تاني تكشفها",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = d.muted
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "درجة الثقة ${current.score} • تكررت ${current.reps} • تعثرت ${current.lapses}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = d.muted,
                                    modifier = Modifier.weight(1f)
                                )
                                if (mode == HideMode.Words && hidden.isNotEmpty()) {
                                    Text(
                                        "أظهر الكل",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = d.accent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                hidden = emptySet()
                                                srs.recordHint(current.surah, current.ayah)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    CompareRow(
                        hasTake = take != null,
                        takeSeconds = takeSeconds,
                        recording = recorder.recording,
                        playingKey = player.playingKey,
                        aKey = "ab-a-${current.surah}-${current.ayah}",
                        onPlayReciter = { playReciter() },
                        onToggleRecord = { toggleRecord() },
                        onPlayTake = { playTake() },
                        error = recordingError
                    )

                    Spacer(Modifier.height(10.dp))
                    SpeechCard(
                        listening = listening,
                        note = speechNote,
                        progress = if (speechStates == null) 0 to 0 else
                            speechStates!!.count { it == WordState.CORRECT } to speechStates!!.size,
                        onToggle = { if (listening) stopListening() else beginListening() }
                    )

                    if (compare.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        CompareCard(
                            quran = quran,
                            similars = compare,
                            onDismiss = { compare = emptyList() }
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.weight(1f)) {
                            GlassButton(d, strong = true, label = "ثبّت", onClick = { grade(true) })
                        }
                        Box(Modifier.weight(1f)) {
                            GlassButton(d, label = "تعثر", onClick = { grade(false) })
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

@Composable
private fun ModeRow(mode: HideMode, onPick: (HideMode) -> Unit) {
    val d = LocalDirection.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HideMode.values().forEach { m ->
            val on = m == mode
            val bg = when {
                on -> d.primary.copy(alpha = if (d.dark) 0.28f else 0.16f)
                d.dark -> Color.White.copy(alpha = 0.12f)
                else -> d.surface.copy(alpha = 0.75f)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .clickable { onPick(m) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    m.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (on) d.ink else if (d.dark) Color.White.copy(alpha = 0.88f) else d.ink.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
private fun AyahBody(
    quran: Quran,
    text: String,
    mode: HideMode,
    revealed: Boolean,
    hidden: Set<Int>,
    similars: List<Similar>,
    states: List<WordState>?,
    onRevealAll: () -> Unit,
    onToggleWord: (Int, Boolean) -> Unit
) {
    val d = LocalDirection.current
    val similarWords = remember(text, similars) {
        val best = similars.firstOrNull()
        if (best == null || best.ratio >= 0.95f) emptySet()
        else Similars.distinctiveShared(quran, text, best.text)
    }

    if (mode != HideMode.Words && !revealed) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(d.ink.copy(alpha = 0.04f))
                .clickable { onRevealAll() }
                .padding(horizontal = 16.dp, vertical = 22.dp)
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (mode == HideMode.FirstLetter) {
                    val words = ArabicText.words(text)
                    Text(
                        words.joinToString(" ") { ArabicText.firstLetter(it) },
                        color = d.muted,
                        fontSize = 24.sp,
                        lineHeight = 44.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                } else {
                    Text("• • • • • • • • • •", color = d.muted, fontSize = 22.sp, lineHeight = 34.sp)
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    if (mode == HideMode.FirstLetter) "اضغط للكشف الكامل — بيتحسب تلميح"
                    else "اضغط للكشف — الكشف بيتحسب تلميح",
                    style = MaterialTheme.typography.bodySmall,
                    color = d.muted
                )
            }
        }
        return
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val words = remember(text) { ArabicText.words(text) }
    val ranges = remember(text, mode, hidden, similarWords) { ArrayList<IntArray>(words.size) }

    val annotated: AnnotatedString = remember(text, mode, hidden, similarWords, states) {
        ranges.clear()
        buildAnnotatedString {
            words.forEachIndexed { i, wd ->
                if (i > 0) append(" ")
                val shown = when {
                    mode == HideMode.FirstLetter -> wd.text
                    mode == HideMode.Words && hidden.contains(i) -> ArabicText.mask(wd)
                    else -> wd.text
                }
                val start = length
                append(shown)
                val end = length
                ranges.add(intArrayOf(start, end))
                if (mode == HideMode.Words && similarWords.contains(ArabicText.normalize(wd.text))) {
                    addStyle(
                        SpanStyle(
                            color = if (d.dark) d.accent.copy(alpha = 0.95f) else d.accent,
                            textDecoration = TextDecoration.Underline
                        ),
                        start,
                        end
                    )
                }
                if (mode == HideMode.Words && hidden.contains(i)) {
                    addStyle(SpanStyle(color = d.muted), start, end)
                }
                val st = states?.getOrNull(i)
                if (st != null) {
                    when (st) {
                        WordState.CORRECT -> addStyle(SpanStyle(color = d.primary), start, end)
                        WordState.WRONG -> addStyle(SpanStyle(color = d.accent, textDecoration = TextDecoration.Underline), start, end)
                        WordState.HIDDEN -> addStyle(SpanStyle(color = d.muted.copy(alpha = 0.55f)), start, end)
                    }
                }
            }
        }
    }

    Text(
        annotated,
        style = MaterialTheme.typography.displayMedium,
        color = d.ink,
        textAlign = TextAlign.Center,
        fontSize = 26.sp,
        lineHeight = 46.sp,
        onTextLayout = { layout = it },
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(mode, annotated) {
                if (mode != HideMode.Words) return@pointerInput
                detectTapGestures { pos ->
                    val off = layout?.getOffsetForPosition(pos) ?: return@detectTapGestures
                    val idx = ranges.indexOfFirst { off >= it[0] && off < it[1] }
                    if (idx >= 0) onToggleWord(idx, hidden.contains(idx))
                }
            }
            .padding(vertical = 4.dp)
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderChip(
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val d = LocalDirection.current
    Box(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (d.dark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f)
                else d.primary.copy(alpha = 0.10f)
            )
            .border(
                width = 1.dp,
                color = if (d.dark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.28f)
                else d.primary.copy(alpha = 0.28f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleSmall,
            color = if (d.dark) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.94f) else d.ink
        )
    }
}

private fun similarWordsHint(similars: List<Similar>): Boolean =
    similars.firstOrNull()?.let { it.ratio < 0.95f } ?: false

@Composable
private fun CompareCard(quran: Quran, similars: List<Similar>, onDismiss: () -> Unit) {
    val d = LocalDirection.current
    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 24.dp) {
        Column(Modifier.padding(16.dp)) {
            Text("تشابه — قارن الفرق", style = MaterialTheme.typography.titleSmall, color = d.ink)
            Spacer(Modifier.height(6.dp))
            similars.forEach { s ->
                Text(
                    quran.rangeText(s.surah, s.ayah, s.ayah),
                    style = MaterialTheme.typography.labelSmall,
                    color = d.accent
                )
                Text(
                    s.text,
                    style = MaterialTheme.typography.displayMedium,
                    color = d.ink,
                    fontSize = 19.sp,
                    lineHeight = 34.sp
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                "الكلمات المظللة في الآية هي اللي بتتشابه مع اللي فوق.",
                style = MaterialTheme.typography.bodySmall,
                color = d.muted
            )
            Spacer(Modifier.height(10.dp))
            GlassButton(d, label = "تم", onClick = onDismiss)
        }
    }
}

@Composable
private fun SpeechCard(
    listening: Boolean,
    note: String?,
    progress: Pair<Int, Int>,
    onToggle: () -> Unit
) {
    val d = LocalDirection.current
    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 24.dp) {
        Column(Modifier.padding(14.dp)) {
            Text("سمّع الآية", style = MaterialTheme.typography.titleSmall, color = d.ink)
            Spacer(Modifier.height(10.dp))
            GlassButton(
                d,
                strong = listening,
                label = if (listening) "أوقف التسميع" else "ابدأ التسميع",
                onClick = onToggle
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    note != null -> note
                    listening -> "بيسمعك… الكلمات اللي بتقولها بتتعلّم، والغلط بيتسطّر."
                    progress.second > 0 -> "قلت ${progress.first} من ${progress.second} كلمة."
                    else -> "دوس وابدأ تقول الآية، والتطبيق يتابعك كلمة بكلمة."
                },
                style = MaterialTheme.typography.bodySmall,
                color = d.muted
            )
        }
    }
}

private fun recDir(ctx: android.content.Context): File {
    val dir = File(ctx.filesDir, "rec")
    if (!dir.exists()) dir.mkdirs()
    return dir
}

private fun takeFile(ctx: android.content.Context, surah: Int, ayah: Int): File? {
    if (surah == 0 || ayah == 0) return null
    val f = File(recDir(ctx), "ab_${surah}_${ayah}.m4a")
    return if (f.exists()) f else null
}

@Composable
private fun CompareRow(
    hasTake: Boolean,
    takeSeconds: Int,
    recording: Boolean,
    playingKey: String?,
    aKey: String,
    onPlayReciter: () -> Unit,
    onToggleRecord: () -> Unit,
    onPlayTake: () -> Unit,
    error: String?
) {
    val d = LocalDirection.current
    GlassCard(d, Modifier.padding(horizontal = 16.dp), radius = 24.dp) {
        Column(Modifier.padding(14.dp)) {
            Text("قارن تلاوتك بالقارئ", style = MaterialTheme.typography.titleSmall, color = d.ink)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    GlassButton(
                        d,
                        label = if (playingKey == aKey) "بيشتغل…" else "القارئ",
                        onClick = onPlayReciter
                    )
                }
                Box(Modifier.weight(1f)) {
                    GlassButton(
                        d,
                        strong = recording,
                        label = if (recording) "أوقف" else if (hasTake) "سجّل تاني" else "سجّل",
                        onClick = onToggleRecord
                    )
                }
                Box(Modifier.weight(1f)) {
                    GlassButton(d, label = "تسجيلي", onClick = { if (hasTake) onPlayTake() })
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    error != null -> error
                    recording -> "بيسجّل… اتكلم بالآية وبعدين أوقف."
                    hasTake && takeSeconds > 0 -> "عندك تسجيل للآية دي مدته $takeSeconds ثانية — اسمع الاتنين وقارن."
                    hasTake -> "عندك تسجيل للآية دي — اسمع الاتنين وقارن."
                    else -> "اسمع القارئ، سجّل نفسك، وبعدين اسمع الاتنين ورا بعض."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) d.accent else d.muted
            )
        }
    }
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
