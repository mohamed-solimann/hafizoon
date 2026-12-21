package com.soliman.hafizoon.data

import android.content.Context
import org.json.JSONObject

data class Surah(val n: Int, val name: String, val ayahs: List<String>)

data class JuzRange(
    val startSurah: Int,
    val startAyah: Int,
    val endSurah: Int,
    val endAyah: Int
)

class Quran(context: Context) {

    val surahs: List<Surah>
    val juzs: List<JuzRange>
    private val offsets = IntArray(115)

    init {
        val text = context.assets.open("quran.json").bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        val arr = root.getJSONArray("surahs")
        val list = ArrayList<Surah>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val a = o.getJSONArray("ayahs")
            val ayahs = ArrayList<String>(a.length())
            for (k in 0 until a.length()) ayahs.add(a.getString(k))
            list.add(Surah(o.getInt("n"), o.getString("name"), ayahs))
        }
        surahs = list

        var running = 0
        for (s in surahs) {
            offsets[s.n - 1] = running
            running += s.ayahs.size
        }
        offsets[114] = running

        val j = root.getJSONArray("juzs")
        val starts = ArrayList<Pair<Int, Int>>(j.length())
        for (i in 0 until j.length()) {
            val p = j.getJSONArray(i)
            starts.add(Pair(p.getInt(0), p.getInt(1)))
        }
        val ranges = ArrayList<JuzRange>(starts.size)
        for (i in starts.indices) {
            val start = starts[i]
            val end: Pair<Int, Int> = if (i + 1 < starts.size) {
                val nxt = starts[i + 1]
                if (nxt.second > 1) Pair(nxt.first, nxt.second - 1) else Pair(nxt.first - 1, surahs[nxt.first - 2].ayahs.size)
            } else {
                Pair(114, surahs[113].ayahs.size)
            }
            ranges.add(JuzRange(start.first, start.second, end.first, end.second))
        }
        juzs = ranges
    }

    fun surah(n: Int): Surah = surahs[n - 1]

    fun totalAyahs(): Int = offsets[114]

    fun ayahText(surah: Int, ayah: Int): String {
        val s = surahs.getOrNull(surah - 1) ?: return ""
        return s.ayahs.getOrNull(ayah - 1) ?: ""
    }

    fun indexOf(surah: Int, ayah: Int): Int = offsets[surah - 1] + (ayah - 1)

    fun locate(index: Int): Pair<Int, Int> {
        var s = 1
        while (s < 114 && offsets[s] <= index) s++
        return Pair(s, index - offsets[s - 1] + 1)
    }

    fun rangeText(surah: Int, from: Int, to: Int): String {
        val name = surah(surah).name
        return if (from == to) "$name $from" else "$name $from-$to"
    }

    fun ayahsOf(surah: Int, from: Int, to: Int): List<Pair<Int, String>> {
        val s = surahs.getOrNull(surah - 1) ?: return emptyList()
        val start = from.coerceIn(1, s.ayahs.size)
        val end = to.coerceIn(start, s.ayahs.size)
        return (start..end).map { Pair(it, s.ayahs[it - 1]) }
    }
}
