package com.poznote.mobile.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {
    @Test
    fun immediateTimeoutLocksOnBackground() {
        assertTrue(AppLockPolicy.lockOnBackground(lockEnabled = true, timeoutSec = 0))
        assertFalse(AppLockPolicy.lockOnBackground(lockEnabled = true, timeoutSec = 30))
        assertFalse(AppLockPolicy.lockOnBackground(lockEnabled = false, timeoutSec = 0))
    }

    @Test
    fun foregroundLocksOnlyAfterTimeout() {
        val start = 1_000_000L
        assertFalse(
            AppLockPolicy.lockOnForeground(
                lockEnabled = true,
                timeoutSec = 30,
                backgroundedAt = start,
                now = start + 29_999L,
            ),
        )
        assertTrue(
            AppLockPolicy.lockOnForeground(
                lockEnabled = true,
                timeoutSec = 30,
                backgroundedAt = start,
                now = start + 30_000L,
            ),
        )
    }

    @Test
    fun disabledOrNeverBackgroundedDoesNotLock() {
        assertFalse(
            AppLockPolicy.lockOnForeground(
                lockEnabled = false,
                timeoutSec = 0,
                backgroundedAt = 1L,
                now = 2L,
            ),
        )
        assertFalse(
            AppLockPolicy.lockOnForeground(
                lockEnabled = true,
                timeoutSec = 0,
                backgroundedAt = 0L,
                now = 10_000L,
            ),
        )
    }
}
