package com.poznote.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppUpdateCheckerTest {
    @Test
    fun readsVersionFromReleaseTitle() {
        assertEquals("1.0", AppUpdateChecker.versionFrom("Release v1.0"))
        assertEquals("1.2.3", AppUpdateChecker.versionFrom("Release v1.2.3"))
        assertEquals("1.0", AppUpdateChecker.versionFrom("Release 1.0"))
        assertEquals("1.0", AppUpdateChecker.versionFrom("PozNote Mobile 1.0 — release"))
    }

    @Test
    fun ignoresDateInReleaseTitle() {
        assertEquals("1.0", AppUpdateChecker.versionFrom("Release 2026-12-02 v1.0"))
        assertNull(AppUpdateChecker.versionFrom("Release 2026-12-02"))
    }

    @Test
    fun supportsSingleNumberAndNull() {
        assertEquals("2", AppUpdateChecker.versionFrom("Release v2"))
        assertNull(AppUpdateChecker.versionFrom("Release"))
        assertNull(AppUpdateChecker.versionFrom(null))
    }

    @Test
    fun readsVersionFromServerReleaseBody() {
        assertEquals(
            "6.162.0",
            AppUpdateChecker.versionFromReleaseBody(
                """{"tag_name":"6.162.0","name":"Release 6.162.0"}""",
            ),
        )
        assertEquals(
            "6.162.0",
            AppUpdateChecker.versionFromReleaseBody("""{"tag_name":"v6.162.0"}"""),
        )
        assertNull(AppUpdateChecker.versionFromReleaseBody("not json"))
        assertNull(AppUpdateChecker.versionFromReleaseBody("""{"tag_name":null}"""))
    }
}
