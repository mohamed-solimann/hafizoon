package com.soliman.hafizoon.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Reciter(val id: String, val name: String, val folder: String)

val RECITERS = listOf(
    Reciter("alafasy", "مشاري العفاسي", "Alafasy_128kbps"),
    Reciter("husary", "محمود خليل الحصري", "Husary_128kbps"),
    Reciter("minshawi", "محمد صديق المنشاوي", "Minshawy_Murattal_128kbps"),
    Reciter("shaatri", "أبو بكر الشاطري", "Shatri_128kbps")
)

fun reciterById(id: String): Reciter = RECITERS.firstOrNull { it.id == id } ?: RECITERS[0]

object AyahAudio {
    fun url(reciter: Reciter, surah: Int, ayah: Int): String {
        val n = String.format("%03d%03d", surah, ayah)
        return "https://everyayah.com/data/${reciter.folder}/$n.mp3"
    }

    fun localFile(ctx: Context, reciter: Reciter, surah: Int, ayah: Int): File {
        val dir = File(ctx.filesDir, "audio/${reciter.id}")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, String.format("%03d%03d.mp3", surah, ayah))
    }

    suspend fun ensure(ctx: Context, reciter: Reciter, surah: Int, ayah: Int): File? =
        withContext(Dispatchers.IO) {
            val f = localFile(ctx, reciter, surah, ayah)
            if (f.exists() && f.length() > 2000) return@withContext f
            try {
                val conn = URL(url(reciter, surah, ayah)).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.instanceFollowRedirects = true
                conn.inputStream.use { input ->
                    f.outputStream().use { out -> input.copyTo(out) }
                }
                if (f.length() > 2000) f else null
            } catch (e: Exception) {
                try {
                    f.delete()
                } catch (ignored: Exception) {
                }
                null
            }
        }

    fun isDownloaded(ctx: Context, reciter: Reciter, surah: Int, from: Int, to: Int): Boolean =
        (from..to).all { localFile(ctx, reciter, surah, it).exists() }

    suspend fun downloadRange(ctx: Context, reciter: Reciter, surah: Int, from: Int, to: Int, onProgress: (Int) -> Unit) {
        var done = 0
        for (a in from..to) {
            ensure(ctx, reciter, surah, a)
            done++
            withContext(Dispatchers.Main) { onProgress(done) }
        }
    }
}

class Player(private val ctx: Context) {

    private var mp: MediaPlayer? = null
    private var ended = false
    var playingKey by mutableStateOf<String?>(null)
        private set
    var paused by mutableStateOf(false)
        private set

    fun play(file: File, key: String, onEnd: () -> Unit = {}) {
        stop()
        ended = false
        try {
            val p = MediaPlayer()
            p.setDataSource(file.absolutePath)
            p.setOnCompletionListener { finish(onEnd) }
            p.setOnErrorListener { _, _, _ ->
                finish(onEnd)
                true
            }
            p.prepare()
            p.start()
            mp = p
            playingKey = key
            paused = false
        } catch (e: Exception) {
            finish(onEnd)
        }
    }

    /** A completion and a failure both end the ayah, so a playlist never stalls on one bad file. */
    private fun finish(onEnd: () -> Unit) {
        if (ended) return
        ended = true
        playingKey = null
        paused = false
        onEnd()
    }

    fun pause() {
        if (paused) return
        try {
            if (mp?.isPlaying == true) mp?.pause()
            paused = true
        } catch (e: Exception) {
        }
    }

    fun resume() {
        if (!paused) return
        try {
            mp?.start()
            paused = false
        } catch (e: Exception) {
        }
    }

    fun stop() {
        ended = true
        try {
            mp?.stop()
        } catch (e: Exception) {
        }
        try {
            mp?.release()
        } catch (e: Exception) {
        }
        mp = null
        playingKey = null
        paused = false
    }
}

class Recorder(private val ctx: Context) {

    private var rec: MediaRecorder? = null
    private var current: File? = null
    private var startedAt = 0L
    var recording by mutableStateOf(false)
        private set

    fun start(): Boolean {
        try {
            val dir = File(ctx.filesDir, "rec")
            if (!dir.exists()) dir.mkdirs()
            val f = File(dir, "rec_" + System.currentTimeMillis() + ".m4a")
            val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(96000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            rec = r
            current = f
            startedAt = System.currentTimeMillis()
            recording = true
            return true
        } catch (e: Exception) {
            recording = false
            return false
        }
    }

    fun stop(): Pair<File, Long>? {
        val r = rec ?: return null
        val f = current
        try {
            r.stop()
        } catch (e: Exception) {
        }
        try {
            r.release()
        } catch (e: Exception) {
        }
        rec = null
        recording = false
        if (f == null) return null
        val ms = System.currentTimeMillis() - startedAt
        return if (f.exists() && f.length() > 1000) Pair(f, ms) else null
    }
}
