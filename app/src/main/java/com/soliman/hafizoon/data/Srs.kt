package com.soliman.hafizoon.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Per-ayah confidence state for the memorization/review engine.
 *
 * The score is derived from behaviour (repetitions, lapses, open hints and how
 * long the ayah has survived) - the user is never asked to rate himself.
 */
data class AyahState(
    val surah: Int,
    val ayah: Int,
    val reps: Int = 0,
    val lapses: Int = 0,
    val hints: Int = 0,
    val intervalDays: Int = 0,
    val lastSeen: String = "",
    val nextDue: String = ""
) {
    val key: String get() = "$surah:$ayah"

    /** 0..100, derived - never entered by the user. */
    val score: Int
        get() {
            val intervalPart = min(60, intervalDays * 6)
            val repPart = min(20, reps * 4)
            val penalty = lapses * 12 + hints * 8
            return (intervalPart + repPart - penalty).coerceIn(0, 100)
        }
}

object Srs {

    /** Growth of the interval in days, indexed by successful repetitions. */
    val LADDER = intArrayOf(1, 2, 4, 7, 14, 30, 60, 120, 240)

    /** A busy day still gets this many ayahs so nothing rots. */
    const val MIN_SURVIVAL = 8

    fun fresh(surah: Int, ayah: Int, today: String): AyahState =
        AyahState(surah = surah, ayah = ayah, nextDue = today, lastSeen = "")

    /** Apply one review result. A miss steps back but never wipes the history. */
    fun review(state: AyahState, remembered: Boolean, today: String): AyahState {
        return if (remembered) {
            val reps = state.reps + 1
            val gap = LADDER[min(reps - 1, LADDER.size - 1)]
            state.copy(
                reps = reps,
                hints = 0,
                intervalDays = gap,
                lastSeen = today,
                nextDue = Dates.add(today, gap)
            )
        } else {
            val reps = max(0, state.reps - 2)
            state.copy(
                reps = reps,
                lapses = state.lapses + 1,
                hints = state.hints + 1,
                intervalDays = 1,
                lastSeen = today,
                nextDue = Dates.add(today, 1)
            )
        }
    }

    /** A hint (reveal, first-letter peek) is an open error until the next clean pass. */
    fun hint(state: AyahState): AyahState = state.copy(hints = state.hints + 1)

    fun isDue(state: AyahState, today: String): Boolean = state.nextDue <= today

    /** Ayahs whose day has passed: carried as debt, never reset. */
    fun overdue(state: AyahState, today: String): Int =
        if (state.nextDue < today) Dates.diff(state.nextDue, today) else 0
}

data class Wird(
    val picks: List<AyahState>,
    val dueCount: Int,
    val debtAyahs: Int,
    val debtDays: Int,
    val capped: Boolean
) {
    val isEmpty: Boolean get() = picks.isEmpty()
}

/**
 * Today's word: struggling ayahs first (longest overdue, lowest score), mastered
 * ones pushed back. Missed days accumulate as debt instead of resetting, and a
 * busy day still yields [Srs.MIN_SURVIVAL] ayahs.
 */
object WirdBuilder {

    fun build(states: Collection<AyahState>, today: String, budget: Int = 20): Wird {
        val due = states.filter { Srs.isDue(it, today) }
        val debtAyahs = due.count { it.nextDue < today }
        val debtDays = due.maxOfOrNull { Srs.overdue(it, today) } ?: 0

        val ranked = due.sortedWith(
            compareByDescending<AyahState> { Srs.overdue(it, today) }
                .thenBy { it.score }
                .thenBy { it.lapses }
        )

        val cap = max(Srs.MIN_SURVIVAL, budget)
        val picks = ranked.take(min(cap, ranked.size))
        return Wird(
            picks = picks,
            dueCount = due.size,
            debtAyahs = debtAyahs,
            debtDays = debtDays,
            capped = due.size > picks.size
        )
    }
}

/** Seeds the engine from what he has already learned, so the word is never empty on day one. */
object WirdSeed {
    fun run(srs: SrsStore, plan: Plan?, sets: List<AyahSet>, reviews: List<ReviewItem>, today: String = Dates.today()) {
        plan?.portions?.filter { it.done }?.forEach { srs.ensure(it.surah, it.from, it.to, today) }
        sets.filter { it.memorized }.forEach { srs.ensure(it.surah, it.from, it.to, today) }
        reviews.forEach { srs.ensure(it.surah, it.from, it.to, today) }
    }
}

/** Small JSON store so the engine stays independent of the main app state file. */
class SrsStore(context: Context) {

    private val file = File(context.filesDir, "srs.json")
    private val map = LinkedHashMap<String, AyahState>()

    init {
        load()
    }

    fun all(): List<AyahState> = map.values.toList()

    fun get(surah: Int, ayah: Int): AyahState? = map["$surah:$ayah"]

    fun stateFor(surah: Int, ayah: Int, today: String = Dates.today()): AyahState =
        map["$surah:$ayah"] ?: Srs.fresh(surah, ayah, today)

    fun ensure(surah: Int, from: Int, to: Int, today: String = Dates.today()) {
        var changed = false
        for (a in from..to) {
            val k = "$surah:$a"
            if (!map.containsKey(k)) {
                map[k] = Srs.fresh(surah, a, today)
                changed = true
            }
        }
        if (changed) save()
    }

    fun record(surah: Int, ayah: Int, remembered: Boolean, today: String = Dates.today()) {
        val cur = stateFor(surah, ayah, today)
        map["$surah:$ayah"] = Srs.review(cur, remembered, today)
        save()
    }

    fun recordHint(surah: Int, ayah: Int) {
        val cur = map["$surah:$ayah"] ?: return
        map["$surah:$ayah"] = Srs.hint(cur)
        save()
    }

    fun todayWord(budget: Int = 20, today: String = Dates.today()): Wird =
        WirdBuilder.build(map.values, today, budget)

    private fun load() {
        if (!file.exists()) return
        try {
            val arr = JSONArray(file.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val s = AyahState(
                    surah = o.getInt("surah"),
                    ayah = o.getInt("ayah"),
                    reps = o.optInt("reps", 0),
                    lapses = o.optInt("lapses", 0),
                    hints = o.optInt("hints", 0),
                    intervalDays = o.optInt("intervalDays", 0),
                    lastSeen = o.optString("lastSeen", ""),
                    nextDue = o.optString("nextDue", "")
                )
                map[s.key] = s
            }
        } catch (e: Exception) {
            // corrupted file: start clean rather than crash
        }
    }

    private fun save() {
        try {
            val arr = JSONArray()
            for (s in map.values) {
                arr.put(
                    JSONObject()
                        .put("surah", s.surah)
                        .put("ayah", s.ayah)
                        .put("reps", s.reps)
                        .put("lapses", s.lapses)
                        .put("hints", s.hints)
                        .put("intervalDays", s.intervalDays)
                        .put("lastSeen", s.lastSeen)
                        .put("nextDue", s.nextDue)
                )
            }
            file.writeText(arr.toString())
        } catch (e: Exception) {
            // ignore write failures; state is rebuilt from reviews
        }
    }
}
