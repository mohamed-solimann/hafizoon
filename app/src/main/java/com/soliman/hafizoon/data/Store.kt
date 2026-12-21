package com.soliman.hafizoon.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object Dates {
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val months = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )

    fun today(): String = fmt.format(Date())

    fun parse(s: String): Date = try {
        fmt.parse(s) ?: Date()
    } catch (e: Exception) {
        Date()
    }

    fun add(s: String, days: Int): String {
        val c = Calendar.getInstance()
        c.time = parse(s)
        c.add(Calendar.DAY_OF_YEAR, days)
        return fmt.format(c.time)
    }

    fun diff(from: String, to: String): Int {
        var cur = from
        var n = 0
        var guard = 0
        while (cur != to && guard < 5000) {
            cur = add(cur, 1)
            n++
            guard++
        }
        return n
    }

    fun pretty(s: String): String {
        val c = Calendar.getInstance()
        c.time = parse(s)
        return "${c.get(Calendar.DAY_OF_MONTH)} ${months[c.get(Calendar.MONTH)]}"
    }

    fun weekday(s: String): String {
        val c = Calendar.getInstance()
        c.time = parse(s)
        val names = arrayOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
        return names[c.get(Calendar.DAY_OF_WEEK) - 1]
    }
}

data class Portion(
    val id: String,
    val surah: Int,
    val from: Int,
    val to: Int,
    val date: String,
    val done: Boolean = false
) {
    val count: Int get() = to - from + 1
}

data class Plan(
    val id: String,
    val kind: String,
    val title: String,
    val surah: Int,
    val from: Int,
    val to: Int,
    val perDay: Int,
    val startDate: String,
    val createdAt: Long,
    val portions: List<Portion>
) {
    val doneCount: Int get() = portions.count { it.done }
    val totalAyahs: Int get() = portions.sumOf { it.count }
    val doneAyahs: Int get() = portions.filter { it.done }.sumOf { it.count }
    val days: Int get() = portions.map { it.date }.distinct().size
    val lastDate: String get() = portions.lastOrNull()?.date ?: startDate
    val lateCount: Int get() = portions.count { !it.done && it.date < Dates.today() }
}

data class ReviewItem(
    val id: String,
    val surah: Int,
    val from: Int,
    val to: Int,
    val title: String,
    val learnedAt: Long,
    val stage: Int,
    val nextReview: String,
    val lastReview: String,
    val source: String
) {
    val count: Int get() = to - from + 1
    val far: Boolean get() = stage >= 3
}

data class AyahSet(
    val id: String,
    val title: String,
    val surah: Int,
    val from: Int,
    val to: Int,
    val createdAt: Long,
    val memorized: Boolean
) {
    val count: Int get() = to - from + 1
}

data class DayLog(
    val date: String,
    val ayahs: Int,
    val reviews: Int,
    val done: Boolean
)

data class Recording(
    val id: String,
    val date: String,
    val path: String,
    val title: String,
    val ms: Long
)

data class AppSettings(
    val reciter: String = "alafasy",
    val repeat: Int = 1,
    val hideDefault: Boolean = false,
    val darkMode: Boolean = false,
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
    val speechOnline: Boolean = false
)

class Hafiz(context: Context) {

    private val file = File(context.filesDir, "hafizoon.json")

    var plan by mutableStateOf<Plan?>(null)
        private set
    var pastPlans by mutableStateOf<List<Plan>>(emptyList())
        private set
    var reviews by mutableStateOf<List<ReviewItem>>(emptyList())
        private set
    var sets by mutableStateOf<List<AyahSet>>(emptyList())
        private set
    var days by mutableStateOf<Map<String, DayLog>>(emptyMap())
        private set
    var recordings by mutableStateOf<List<Recording>>(emptyList())
        private set
    var settings by mutableStateOf(AppSettings())
        private set

    init {
        load()
    }

    // ---------- plan ----------

    fun buildPortions(
        quran: Quran,
        surah: Int,
        from: Int,
        to: Int,
        perDay: Int,
        startDate: String
    ): List<Portion> {
        val startIndex = quran.indexOf(surah, from)
        val endIndex = quran.indexOf(surah, to)
        if (endIndex < startIndex) return emptyList()
        val out = ArrayList<Portion>()
        var cursor = startIndex
        var day = 0
        val per = max(1, perDay)
        while (cursor <= endIndex) {
            val chunkEnd = min(cursor + per - 1, endIndex)
            val date = Dates.add(startDate, day)
            var pieceStart = cursor
            while (pieceStart <= chunkEnd) {
                val (s, a) = quran.locate(pieceStart)
                val surahEnd = quran.indexOf(s, quran.surah(s).ayahs.size)
                val pieceEnd = min(chunkEnd, surahEnd)
                val (_, aEnd) = quran.locate(pieceEnd)
                out.add(
                    Portion(
                        id = "p" + pieceStart + "_" + day,
                        surah = s,
                        from = a,
                        to = aEnd,
                        date = date
                    )
                )
                pieceStart = pieceEnd + 1
            }
            cursor = chunkEnd + 1
            day++
        }
        return out
    }

    fun startPlan(quran: Quran, kind: String, title: String, surah: Int, from: Int, to: Int, perDay: Int, startDate: String) {
        val portions = buildPortions(quran, surah, from, to, perDay, startDate)
        if (portions.isEmpty()) return
        plan?.let { pastPlans = pastPlans + it }
        plan = Plan(
            id = "plan" + System.currentTimeMillis(),
            kind = kind,
            title = title,
            surah = surah,
            from = from,
            to = to,
            perDay = perDay,
            startDate = startDate,
            createdAt = System.currentTimeMillis(),
            portions = portions
        )
        save()
    }

    fun archivePlan() {
        plan?.let { pastPlans = pastPlans + it }
        plan = null
        save()
    }

    fun completePortion(portionId: String) {
        val p = plan ?: return
        val portion = p.portions.firstOrNull { it.id == portionId } ?: return
        if (portion.done) return
        val updated = p.portions.map { if (it.id == portionId) it.copy(done = true) else it }
        plan = p.copy(portions = updated)
        addReview(portion.surah, portion.from, portion.to, portion.date)
        val allToday = updated.filter { it.date == portion.date }
        val log = days[portion.date] ?: DayLog(portion.date, 0, 0, false)
        val doneNow = allToday.all { it.done }
        days = days + (portion.date to log.copy(ayahs = log.ayahs + portion.count, done = doneNow || log.done))
        save()
    }

    fun portionsOn(date: String): List<Portion> =
        plan?.portions?.filter { it.date == date } ?: emptyList()

    fun nextPortions(): List<Portion> {
        val p = plan ?: return emptyList()
        val today = Dates.today()
        val pending = p.portions.filter { !it.done }
        if (pending.isEmpty()) return emptyList()
        val late = pending.filter { it.date < today }
        if (late.isNotEmpty()) return late
        return pending.filter { it.date == today }
    }

    // ---------- reviews ----------

    private fun addReview(surah: Int, from: Int, to: Int, learned: String, source: String = "plan") {
        val item = ReviewItem(
            id = "r" + System.currentTimeMillis() + "_" + from,
            surah = surah,
            from = from,
            to = to,
            title = "",
            learnedAt = System.currentTimeMillis(),
            stage = 0,
            nextReview = Dates.add(learned, 1),
            lastReview = learned,
            source = source
        )
        reviews = reviews + item
    }

    fun dueReviews(): List<ReviewItem> {
        val today = Dates.today()
        return reviews.filter { it.nextReview <= today }
    }

    fun gradeReview(id: String, remembered: Boolean) {
        val today = Dates.today()
        reviews = reviews.map { item ->
            if (item.id != id) item
            else {
                val stage = if (remembered) min(item.stage + 1, INTERVALS.size - 1) else max(0, item.stage - 2)
                val gap = INTERVALS[stage]
                item.copy(stage = stage, nextReview = Dates.add(today, gap), lastReview = today)
            }
        }
        val log = days[today] ?: DayLog(today, 0, 0, false)
        days = days + (today to log.copy(reviews = log.reviews + 1, done = log.done))
        save()
    }

    // ---------- sets ----------

    fun addSet(title: String, surah: Int, from: Int, to: Int) {
        sets = sets + AyahSet(
            id = "set" + System.currentTimeMillis(),
            title = title,
            surah = surah,
            from = from,
            to = to,
            createdAt = System.currentTimeMillis(),
            memorized = false
        )
        save()
    }

    fun markSetMemorized(id: String) {
        val s = sets.firstOrNull { it.id == id } ?: return
        if (s.memorized) return
        sets = sets.map { if (it.id == id) it.copy(memorized = true) else it }
        addReview(s.surah, s.from, s.to, Dates.today(), "set")
        val today = Dates.today()
        val log = days[today] ?: DayLog(today, 0, 0, false)
        days = days + (today to log.copy(ayahs = log.ayahs + s.count))
        save()
    }

    fun deleteSet(id: String) {
        sets = sets.filter { it.id != id }
        save()
    }

    // ---------- recordings ----------

    fun addRecording(path: String, title: String, ms: Long) {
        recordings = recordings + Recording(
            id = "rec" + System.currentTimeMillis(),
            date = Dates.today(),
            path = path,
            title = title,
            ms = ms
        )
        save()
    }

    fun deleteRecording(id: String) {
        val r = recordings.firstOrNull { it.id == id } ?: return
        try {
            File(r.path).delete()
        } catch (e: Exception) {
        }
        recordings = recordings.filter { it.id != id }
        save()
    }

    // ---------- settings ----------

    fun updateSettings(s: AppSettings) {
        settings = s
        save()
    }

    // ---------- stats ----------

    fun streak(): Int {
        var day = Dates.today()
        if (days[day]?.done != true) {
            val yesterday = Dates.add(day, -1)
            if (days[yesterday]?.done != true) return 0
            day = yesterday
        }
        var n = 0
        while (days[day]?.done == true && n < 4000) {
            n++
            day = Dates.add(day, -1)
        }
        return n
    }

    fun doneDays(): Int = days.values.count { it.done }

    fun memorizedAyahs(): Int {
        val fromPlan = plan?.portions?.filter { it.done }?.sumOf { it.count } ?: 0
        val fromSets = sets.filter { it.memorized }.sumOf { it.count }
        return fromPlan + fromSets
    }

    fun memorizedBySurah(): Map<Int, Int> {
        val map = HashMap<Int, Int>()
        plan?.portions?.filter { it.done }?.forEach { p ->
            map[p.surah] = (map[p.surah] ?: 0) + p.count
        }
        sets.filter { it.memorized }.forEach { s ->
            map[s.surah] = (map[s.surah] ?: 0) + s.count
        }
        return map
    }

    fun markDayDone(date: String) {
        val log = days[date] ?: DayLog(date, 0, 0, false)
        days = days + (date to log.copy(done = true))
        save()
    }

    fun clearAll() {
        plan = null
        pastPlans = emptyList()
        reviews = emptyList()
        sets = emptyList()
        days = emptyMap()
        recordings = emptyList()
        settings = AppSettings()
        try {
            file.delete()
        } catch (e: Exception) {
        }
        save()
    }

    // ---------- persistence ----------

    private fun portionJson(p: Portion): JSONObject = JSONObject()
        .put("id", p.id)
        .put("surah", p.surah)
        .put("from", p.from)
        .put("to", p.to)
        .put("date", p.date)
        .put("done", p.done)

    private fun planJson(p: Plan): JSONObject {
        val arr = JSONArray()
        p.portions.forEach { arr.put(portionJson(it)) }
        return JSONObject()
            .put("id", p.id)
            .put("kind", p.kind)
            .put("title", p.title)
            .put("surah", p.surah)
            .put("from", p.from)
            .put("to", p.to)
            .put("perDay", p.perDay)
            .put("startDate", p.startDate)
            .put("createdAt", p.createdAt)
            .put("portions", arr)
    }

    private fun reviewJson(r: ReviewItem): JSONObject = JSONObject()
        .put("id", r.id)
        .put("surah", r.surah)
        .put("from", r.from)
        .put("to", r.to)
        .put("title", r.title)
        .put("learnedAt", r.learnedAt)
        .put("stage", r.stage)
        .put("nextReview", r.nextReview)
        .put("lastReview", r.lastReview)
        .put("source", r.source)

    private fun setJson(s: AyahSet): JSONObject = JSONObject()
        .put("id", s.id)
        .put("title", s.title)
        .put("surah", s.surah)
        .put("from", s.from)
        .put("to", s.to)
        .put("createdAt", s.createdAt)
        .put("memorized", s.memorized)

    private fun save() {
        try {
            val root = JSONObject()
            plan?.let { root.put("plan", planJson(it)) }
            val past = JSONArray()
            pastPlans.forEach { past.put(planJson(it)) }
            root.put("pastPlans", past)
            val rev = JSONArray()
            reviews.forEach { rev.put(reviewJson(it)) }
            root.put("reviews", rev)
            val st = JSONArray()
            sets.forEach { st.put(setJson(it)) }
            root.put("sets", st)
            val dayArr = JSONArray()
            days.values.forEach { d ->
                dayArr.put(
                    JSONObject().put("date", d.date).put("ayahs", d.ayahs)
                        .put("reviews", d.reviews).put("done", d.done)
                )
            }
            root.put("days", dayArr)
            val recArr = JSONArray()
            recordings.forEach { r ->
                recArr.put(
                    JSONObject().put("id", r.id).put("date", r.date).put("path", r.path)
                        .put("title", r.title).put("ms", r.ms)
                )
            }
            root.put("recordings", recArr)
            root.put(
                "settings",
                JSONObject().put("reciter", settings.reciter).put("repeat", settings.repeat)
                    .put("hideDefault", settings.hideDefault).put("darkMode", settings.darkMode)
                    .put("highContrast", settings.highContrast).put("reducedMotion", settings.reducedMotion)
                    .put("speechOnline", settings.speechOnline)
            )
            file.writeText(root.toString())
        } catch (e: Exception) {
        }
    }

    private fun load() {
        try {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            root.optJSONObject("plan")?.let { plan = planFrom(it) }
            val past = root.optJSONArray("pastPlans")
            if (past != null) {
                val list = ArrayList<Plan>()
                for (i in 0 until past.length()) list.add(planFrom(past.getJSONObject(i)))
                pastPlans = list
            }
            val rev = root.optJSONArray("reviews")
            if (rev != null) {
                val list = ArrayList<ReviewItem>()
                for (i in 0 until rev.length()) {
                    val o = rev.getJSONObject(i)
                    list.add(
                        ReviewItem(
                            o.optString("id"),
                            o.optInt("surah"),
                            o.optInt("from"),
                            o.optInt("to"),
                            o.optString("title"),
                            o.optLong("learnedAt"),
                            o.optInt("stage"),
                            o.optString("nextReview"),
                            o.optString("lastReview"),
                            o.optString("source", "plan")
                        )
                    )
                }
                reviews = list
            }
            val st = root.optJSONArray("sets")
            if (st != null) {
                val list = ArrayList<AyahSet>()
                for (i in 0 until st.length()) {
                    val o = st.getJSONObject(i)
                    list.add(
                        AyahSet(
                            o.optString("id"),
                            o.optString("title"),
                            o.optInt("surah"),
                            o.optInt("from"),
                            o.optInt("to"),
                            o.optLong("createdAt"),
                            o.optBoolean("memorized")
                        )
                    )
                }
                sets = list
            }
            val dayArr = root.optJSONArray("days")
            if (dayArr != null) {
                val map = HashMap<String, DayLog>()
                for (i in 0 until dayArr.length()) {
                    val o = dayArr.getJSONObject(i)
                    val d = DayLog(
                        o.optString("date"),
                        o.optInt("ayahs"),
                        o.optInt("reviews"),
                        o.optBoolean("done")
                    )
                    map[d.date] = d
                }
                days = map
            }
            val recArr = root.optJSONArray("recordings")
            if (recArr != null) {
                val list = ArrayList<Recording>()
                for (i in 0 until recArr.length()) {
                    val o = recArr.getJSONObject(i)
                    list.add(
                        Recording(
                            o.optString("id"),
                            o.optString("date"),
                            o.optString("path"),
                            o.optString("title"),
                            o.optLong("ms")
                        )
                    )
                }
                recordings = list
            }
            root.optJSONObject("settings")?.let {
                settings = AppSettings(
                    it.optString("reciter", "alafasy"),
                    it.optInt("repeat", 1),
                    it.optBoolean("hideDefault", false),
                    it.optBoolean("darkMode", false),
                    it.optBoolean("highContrast", false),
                    it.optBoolean("reducedMotion", false),
                    it.optBoolean("speechOnline", false)
                )
            }
        } catch (e: Exception) {
        }
    }

    private fun planFrom(o: JSONObject): Plan {
        val arr = o.optJSONArray("portions") ?: JSONArray()
        val portions = ArrayList<Portion>()
        for (i in 0 until arr.length()) {
            val p = arr.getJSONObject(i)
            portions.add(
                Portion(
                    p.optString("id"),
                    p.optInt("surah"),
                    p.optInt("from"),
                    p.optInt("to"),
                    p.optString("date"),
                    p.optBoolean("done")
                )
            )
        }
        return Plan(
            o.optString("id"),
            o.optString("kind", "surah"),
            o.optString("title"),
            o.optInt("surah"),
            o.optInt("from"),
            o.optInt("to"),
            o.optInt("perDay", 5),
            o.optString("startDate"),
            o.optLong("createdAt"),
            portions
        )
    }

    companion object {
        val INTERVALS = intArrayOf(1, 2, 4, 7, 14, 30, 60, 120)
    }
}
