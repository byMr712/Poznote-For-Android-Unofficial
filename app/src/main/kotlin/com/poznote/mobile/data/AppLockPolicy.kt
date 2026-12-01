package com.poznote.mobile.data

/**
 * Pure lock timing rules, kept outside Android classes so they can be unit
 * tested without an emulator.
 */
object AppLockPolicy {
    /** Lock immediately when the user leaves if the timeout is "immediately". */
    fun lockOnBackground(lockEnabled: Boolean, timeoutSec: Int): Boolean =
        lockEnabled && timeoutSec <= 0

    /** On return, lock only when the configured timeout has fully elapsed. */
    fun lockOnForeground(
        lockEnabled: Boolean,
        timeoutSec: Int,
        backgroundedAt: Long,
        now: Long,
    ): Boolean {
        if (!lockEnabled || backgroundedAt <= 0L) return false
        return now - backgroundedAt >= timeoutSec.coerceAtLeast(0) * 1000L
    }
}
