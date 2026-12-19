package com.materialapps.notes.data

/** Pure retention rules for the Bin, shared by storage, prefs, view model, and tests. */
object TrashPolicy {

    const val OFF = 0
    const val DEFAULT_DAYS = 30
    val DAY_OPTIONS = listOf(7, 14, 30, 60)

    private const val DAY_MILLIS = 24L * 60L * 60L * 1000L

    /** Only the offered day counts and Off are valid; anything else falls back to 30 days. */
    fun normalizeDays(days: Int?): Int {
        if (days == null) return DEFAULT_DAYS
        if (days == OFF) return OFF
        return if (days in DAY_OPTIONS) days else DEFAULT_DAYS
    }

    /**
     * True when [deletedAt] is at least [days] full days old at [now]. Off and notes without
     * a deletion timestamp never expire.
     */
    fun isExpired(deletedAt: Long, days: Int, now: Long): Boolean {
        val normalized = normalizeDays(days)
        if (normalized == OFF || deletedAt <= 0L) return false
        return deletedAt + normalized.toLong() * DAY_MILLIS <= now
    }
}
