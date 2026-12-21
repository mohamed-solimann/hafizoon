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
}
