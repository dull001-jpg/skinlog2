package com.skinlog.app.domain

object Analytics {
    /** Consecutive days with activity, ending today (or yesterday if today is not logged yet). */
    fun streak(dates: Set<Long>, today: Long): Int {
        var day = if (today in dates) today else today - 1
        var count = 0
        while (day in dates) { count++; day-- }
        return count
    }

    /** One value per day in the window, oldest first; null where there is no entry. */
    fun series(logs: List<DayLog>, today: Long, days: Int, value: (DayLog) -> Int): List<Float?> {
        val byDate = logs.associateBy { it.date }
        return (days - 1 downTo 0).map { back -> byDate[today - back]?.let { value(it).toFloat() } }
    }

    fun average(values: List<Float?>): Float? {
        val present = values.filterNotNull()
        return if (present.isEmpty()) null else present.sum() / present.size
    }

    /** Number of completed routine steps per day, oldest first. */
    fun dailyUsage(usage: List<Usage>, today: Long, days: Int): List<Int> {
        val counts = usage.groupingBy { it.date }.eachCount()
        return (days - 1 downTo 0).map { counts[today - it] ?: 0 }
    }
}
