package com.soliman.hafizoon.data

/** Word-level helpers and look-alike (متشابهات) detection for the review screen. */

data class Word(val text: String, val start: Int, val end: Int)

data class Similar(
    val surah: Int,
    val ayah: Int,
    val text: String,
    val ratio: Float
)

object ArabicText {

    private fun isMark(c: Char): Boolean {
        val v = c.code
        return (v in 0x064B..0x065F) || v == 0x0670 || (v in 0x06D6..0x06ED) || v == 0x0640 ||
            v == 0x0610 || v == 0x0611 || v == 0x0612 || v == 0x0613 || v == 0x0614 || v == 0x0615
    }

    /** Strips diacritics and unifies alef/hamza/ta-marbuta forms so words compare cleanly. */
    fun normalize(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (c in raw) {
            if (isMark(c)) continue
            sb.append(
                when (c) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    'ة' -> 'ه'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    else -> c
                }
            )
        }
        return sb.toString().trim()
    }

    fun words(text: String): List<Word> {
        val out = ArrayList<Word>()
        var i = 0
        while (i < text.length) {
            while (i < text.length && text[i].isWhitespace()) i++
            val start = i
            while (i < text.length && !text[i].isWhitespace()) i++
            if (i > start) out.add(Word(text.substring(start, i), start, i))
        }
        return out
    }

    /** A short stand-in that keeps roughly the width of the hidden word. */
    fun mask(word: Word): String {
        val n = (normalize(word.text).length / 2).coerceIn(2, 6)
        return "•".repeat(n)
    }

    fun firstLetter(word: Word): String {
        val clean = normalize(word.text)
        return if (clean.isEmpty()) "•" else clean.substring(0, 1) + "…"
    }
}

object Similars {

    /**
     * Finds the ayahs that look most like this one, so the look-alike wording can be
     * highlighted before he recites and compared after a miss.
     */
    fun find(quran: Quran, surah: Int, ayah: Int, limit: Int = 2): List<Similar> {
        val target = ArabicText.words(quran.ayahText(surah, ayah))
            .map { ArabicText.normalize(it.text) }
            .filter { it.length >= 3 }
            .toSet()
        if (target.size < 3) return emptyList()

        val out = ArrayList<Similar>()
        for (s in 1..114) {
            val surahObj = quran.surah(s)
            for (a in surahObj.ayahs.indices) {
                val n = a + 1
                if (s == surah && n == ayah) continue
                val words = ArabicText.words(surahObj.ayahs[a])
                    .map { ArabicText.normalize(it.text) }
                    .filter { it.length >= 3 }
                    .toSet()
                if (words.isEmpty()) continue
                val shared = words.intersect(target).size
                if (shared < 3) continue
                val ratio = shared.toFloat() / maxOf(words.size, target.size)
                if (ratio >= 0.6f) {
                    out.add(Similar(s, n, surahObj.ayahs[a], ratio))
                }
            }
        }
        return out.sortedByDescending { it.ratio }.take(limit)
    }

    private var freqCache: Map<String, Int>? = null

    /** How often each word occurs across the whole mushaf - rare words are the telling ones. */
    fun frequency(quran: Quran): Map<String, Int> {
        freqCache?.let { return it }
        val counts = HashMap<String, Int>(60000)
        for (s in 1..114) {
            for (a in quran.surah(s).ayahs) {
                for (w in ArabicText.words(a)) {
                    val n = ArabicText.normalize(w.text)
                    if (n.length >= 3) counts[n] = (counts[n] ?: 0) + 1
                }
            }
        }
        freqCache = counts
        return counts
    }

    /**
     * Only the few shared words that actually cause the mix-up: the rarest ones in the
     * corpus. Highlighting every shared word turns the ayah into a slab of colour.
     */
    fun distinctiveShared(quran: Quran, text: String, other: String, limit: Int = 4): Set<String> {
        val shared = sharedWords(text, other)
        if (shared.isEmpty()) return emptySet()
        val freq = frequency(quran)
        return shared.sortedBy { freq[it] ?: 0 }.take(limit).toSet()
    }

    /** The words of [ayah] that also appear in [other] - what to highlight in a light colour. */
    fun sharedWords(text: String, other: String): Set<String> {
        val mine = ArabicText.words(text).map { ArabicText.normalize(it.text) }.filter { it.length >= 3 }.toSet()
        val theirs = ArabicText.words(other).map { ArabicText.normalize(it.text) }.filter { it.length >= 3 }.toSet()
        return mine.intersect(theirs)
    }
}
