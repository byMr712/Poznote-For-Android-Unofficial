package com.poznote.mobile.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateVersionTest {
    @Test
    fun comparesSemanticParts() {
        assertTrue(AppUpdateChecker.isNewer("1.0.1", "1.0.0"))
        assertTrue(AppUpdateChecker.isNewer("1.1", "1.0.9"))
        assertTrue(AppUpdateChecker.isNewer("2", "1.9.9"))
        assertFalse(AppUpdateChecker.isNewer("1.0.0", "1.0.0"))
        assertFalse(AppUpdateChecker.isNewer("1.0", "1.0.1"))
    }

    @Test
    fun ignoresTextAndHandlesInvalidInput() {
        assertTrue(AppUpdateChecker.isNewer("v1.2.0", "1.1.9"))
        assertFalse(AppUpdateChecker.isNewer("", "1.0"))
        assertFalse(AppUpdateChecker.isNewer("1.0", ""))
    }
}
