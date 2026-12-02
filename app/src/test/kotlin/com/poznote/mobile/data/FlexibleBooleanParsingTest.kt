package com.poznote.mobile.data

import com.google.gson.Gson
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlexibleBooleanParsingTest {
    private val gson = Gson()

    @Test
    fun sharedNoteLinkAcceptsNumericHasPassword() {
        val link = gson.fromJson(
            """{"note_id":7,"hasPassword":1}""",
            SharedNoteLink::class.java,
        )
        assertTrue(link.hasPassword)

        val noPassword = gson.fromJson(
            """{"note_id":7,"hasPassword":0}""",
            SharedNoteLink::class.java,
        )
        assertFalse(noPassword.hasPassword)
    }

    @Test
    fun sharedWorkspaceAcceptsNumericReadOnly() {
        val workspace = gson.fromJson(
            """{"workspace":"Work","read_only":1}""",
            SharedWorkspace::class.java,
        )
        assertTrue(workspace.readOnly)

        val editable = gson.fromJson(
            """{"workspace":"Work","read_only":0}""",
            SharedWorkspace::class.java,
        )
        assertFalse(editable.readOnly)
    }

    @Test
    fun shareStateAcceptsNumericHasPassword() {
        val share = gson.fromJson("""{"hasPassword":1}""", ShareState::class.java)
        assertTrue(share.hasPassword)
    }
}
