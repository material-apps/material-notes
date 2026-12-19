package com.materialapps.notes.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupPolicyTest {

    @Test
    fun dueWhenNeverBackedUp() {
        assertTrue(AutoBackupPolicy.isDue(now = 0L, lastBackupAt = 0L))
        assertTrue(AutoBackupPolicy.isDue(now = 1_700_000_000_000L, lastBackupAt = 0L))
    }

    @Test
    fun dueAfterFullDayThreshold() {
        val last = 1_700_000_000_000L
        val day = AutoBackupPolicy.INTERVAL_MS

        assertFalse(AutoBackupPolicy.isDue(last + day - 1, last))
        assertFalse(AutoBackupPolicy.isDue(last, last))
        assertFalse(AutoBackupPolicy.isDue(last - 5_000, last))
        assertTrue(AutoBackupPolicy.isDue(last + day, last))
        assertTrue(AutoBackupPolicy.isDue(last + day + 1, last))
    }
}
