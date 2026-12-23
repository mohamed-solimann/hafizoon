package com.soliman.hafizoon.data

object Demo {

    fun seed(hafiz: Hafiz, quran: Quran, today: String) {
        if (hafiz.plan != null) return
        val start = Dates.add(today, -9)
        hafiz.startPlan(
            quran = quran,
            kind = "surah",
            title = "سورة البقرة",
            surah = 2,
            from = 1,
            to = 60,
            perDay = 5,
            startDate = start
        )
        val plan = hafiz.plan ?: return
        val done = plan.portions.filter { it.date < today }.take(8)
        done.forEach { hafiz.completePortion(it.id) }
        hafiz.addSet("آيات الصبر", 2, 153, 157)
        hafiz.addSet("آية الكرسي", 2, 255, 255)
        hafiz.addSet("خواتيم البقرة", 2, 285, 286)
    }

    /** Demo only: a believable error log, so the screen shows a real list instead of an empty state. */
    fun seedErrors(srs: SrsStore, today: String) {
        if (srs.all().any { it.lapses > 0 || it.hints > 0 }) return
        fun miss(surah: Int, ayah: Int, times: Int) {
            srs.ensure(surah, ayah, ayah, today)
            repeat(times) { srs.record(surah, ayah, false, today) }
        }
        miss(2, 255, 4)
        miss(2, 286, 3)
        miss(2, 153, 2)
        miss(2, 156, 1)
        miss(2, 285, 1)
        srs.ensure(2, 157, 157, today)
        srs.recordHint(2, 157)
    }
}
