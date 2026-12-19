package com.materialapps.notes.data

object AutoBackupPolicy {
    const val INTERVAL_MS = 24L * 60L * 60L * 1000L

    /**
     * An auto backup is due when none has succeeded yet or at least 24 hours have
     * passed since the last successful one.
     */
    fun isDue(now: Long, lastBackupAt: Long): Boolean =
        lastBackupAt <= 0L || now - lastBackupAt >= INTERVAL_MS
}
