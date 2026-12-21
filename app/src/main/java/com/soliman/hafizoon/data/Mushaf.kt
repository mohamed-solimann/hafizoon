package com.soliman.hafizoon.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Madinah mushaf layout (King Fahd Complex, 604 pages, 15 lines) - the same page images
 * used by Masira: pages.json maps a page to its first ayah, ayah_boxes.json gives the
 * rectangle of every ayah on the page so it can be highlighted.
 */
object MushafData {

    data class PageRef(val page: Int, val surah: Int, val ayah: Int, val count: Int)

    private var pages: List<PageRef> = emptyList()
    private var boxes: Map<Int, List<Triple<Int, Int, List<FloatArray>>>> = emptyMap()
    private var loaded = false

    @Synchronized
    fun load(ctx: Context) {
        if (loaded) return
        try {
            val pageText = ctx.assets.open("pages.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(pageText).getJSONArray("pages")
            val list = ArrayList<PageRef>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(PageRef(o.getInt("p"), o.getInt("s"), o.getInt("a"), o.getInt("n")))
            }
            pages = list.sortedBy { it.page }

            val boxText = ctx.assets.open("ayah_boxes.json").bufferedReader().use { it.readText() }
            val boxRoot = JSONObject(boxText)
            val pArr = boxRoot.getJSONArray("pages")
            val map = HashMap<Int, List<Triple<Int, Int, List<FloatArray>>>>(pArr.length())
            for (i in 0 until pArr.length()) {
                val po = pArr.getJSONObject(i)
                val page = po.getInt("p")
                val aArr = po.getJSONArray("a")
                val items = ArrayList<Triple<Int, Int, List<FloatArray>>>(aArr.length())
                for (k in 0 until aArr.length()) {
                    val item = aArr.getJSONArray(k)
                    val surah = item.getInt(0)
                    val ayah = item.getInt(1)
                    val rects = item.getJSONArray(2)
                    val list2 = ArrayList<FloatArray>(rects.length())
                    for (r in 0 until rects.length()) {
                        val rect = rects.getJSONArray(r)
                        list2.add(
                            floatArrayOf(
                                rect.getDouble(0).toFloat(),
                                rect.getDouble(1).toFloat(),
                                rect.getDouble(2).toFloat(),
                                rect.getDouble(3).toFloat()
                            )
                        )
                    }
                    items.add(Triple(surah, ayah, list2))
                }
                map[page] = items
            }
            boxes = map
            loaded = true
        } catch (e: Exception) {
            loaded = true
        }
    }

    fun pageFor(surah: Int, ayah: Int): Int {
        if (pages.isEmpty()) return 1
        var chosen = pages.first().page
        for (p in pages) {
            if (p.surah < surah || (p.surah == surah && p.ayah <= ayah)) chosen = p.page else break
        }
        return chosen
    }

    fun pageCount(): Int = pages.size

    fun pageLabel(page: Int): String = "صفحة $page"

    fun boxesFor(page: Int, surah: Int, from: Int, to: Int): List<Pair<Int, List<FloatArray>>> {
        val items = boxes[page] ?: return emptyList()
        val out = ArrayList<Pair<Int, List<FloatArray>>>()
        for (t in items) {
            if (t.first == surah && t.second in from..to) out.add(Pair(t.second, t.third))
        }
        if (out.isEmpty()) {
            // Some pages carry a different surah marker on the last ayah of a surah;
            // fall back to the ayah range alone so the highlight still lands.
            for (t in items) {
                if (t.second in from..to) out.add(Pair(t.second, t.third))
            }
        }
        return out
    }

    fun rectsFor(page: Int, surah: Int, from: Int, to: Int): List<FloatArray> {
        val items = boxes[page] ?: return emptyList()
        val out = ArrayList<FloatArray>()
        for (t in items) {
            if (t.first == surah && t.second in from..to) out.addAll(t.third)
        }
        return out
    }

    fun pageWidth(page: Int): Float = 1080f
    fun pageHeight(page: Int): Float = 2160f
}

object MushafImages {
    private const val BASE = "https://raw.githubusercontent.com/SakinaDevGroup/mushaf-madani-cdn/main"
    private const val MIRROR = "https://cdn.jsdelivr.net/gh/SakinaDevGroup/mushaf-madani-cdn@main"

    private val decoded = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val locks = ConcurrentHashMap<String, Any>()

    private fun dir(ctx: Context): File {
        val d = File(ctx.filesDir, "mushaf")
        if (!d.exists()) d.mkdirs()
        return d
    }

    private fun name(page: Int, dark: Boolean) = (if (dark) "d" else "l") + page + ".png"

    fun cached(ctx: Context, page: Int, dark: Boolean): File? {
        val f = File(dir(ctx), name(page, dark))
        return if (f.length() > 0L) f else null
    }

    fun ensure(ctx: Context, page: Int, dark: Boolean): File? {
        cached(ctx, page, dark)?.let { return it }
        val out = File(dir(ctx), name(page, dark))
        synchronized(locks.getOrPut(name(page, dark)) { Any() }) {
            cached(ctx, page, dark)?.let { return it }
            val theme = if (dark) "dark" else "light"
            val tmp = File.createTempFile("p$page-", ".part", dir(ctx))
            try {
                for (u in listOf("$MIRROR/$theme/p$page.png", "$BASE/$theme/p$page.png")) {
                    var conn: HttpURLConnection? = null
                    try {
                        conn = (URL(u).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 8000
                            readTimeout = 20000
                        }
                        if (conn.responseCode != HttpURLConnection.HTTP_OK) continue
                        conn.inputStream.use { input -> tmp.outputStream().use { output -> input.copyTo(output) } }
                        if (tmp.length() > 4096L) {
                            if (out.exists()) out.delete()
                            if (tmp.renameTo(out)) return out
                        }
                    } catch (e: Exception) {
                    } finally {
                        try {
                            conn?.disconnect()
                        } catch (e: Exception) {
                        }
                    }
                }
            } finally {
                tmp.delete()
            }
        }
        return null
    }

    fun bitmap(ctx: Context, page: Int, dark: Boolean): Bitmap? {
        val key = name(page, dark)
        decoded.get(key)?.let { return it }
        val f = ensure(ctx, page, dark) ?: return null
        val bmp = BitmapFactory.decodeFile(f.absolutePath) ?: return null
        decoded.put(key, bmp)
        return bmp
    }
}
