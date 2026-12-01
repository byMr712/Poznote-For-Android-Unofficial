package com.poznote.mobile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.poznote.mobile.data.LocalStore
import com.poznote.mobile.util.ChecklistParser
import com.poznote.mobile.util.SearchText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalBehaviorTest {
    private val store = LocalStore(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun searchHandlesWordOrderPhraseAccentsAndVisibleText() {
        val tag = System.currentTimeMillis().toString()
        val order = store.createNote(
            "My notes",
            "markdown",
            null,
            "Buy milk $tag",
            "Need to buy bread and then milk $tag. Also cheese.",
        )
        val accent = store.createNote(
            "My notes",
            "markdown",
            null,
            "Café $tag",
            "A note about coffee $tag.",
        )
        val hidden = store.createNote(
            "My notes",
            "note",
            null,
            "Visible $tag",
            """<p>Visible words $tag</p><div data-secret="zzzsecret$tag">More visible</div>""" +
                """<p><a href="https://zzzlink$tag.example">link label</a></p><!-- zzzcomment$tag -->""",
        )
        try {
            assertTrue(store.search("My notes", "milk $tag buy").any { it.id == order.id })
            assertTrue(store.search("My notes", "\"buy bread\"").any { it.id == order.id })
            assertFalse(store.search("My notes", "\"bread buy\"").any { it.id == order.id })

            assertTrue(store.search("My notes", "cafe $tag").any { it.id == accent.id })
            assertTrue(store.search("My notes", "visible $tag").any { it.id == hidden.id })
            assertTrue(store.search("My notes", "zzzsecret$tag").isEmpty())
            assertTrue(store.search("My notes", "zzzlink$tag").isEmpty())
            assertTrue(store.search("My notes", "zzzcomment$tag").isEmpty())

            assertEquals(SearchText.fold("Café"), SearchText.fold("Cafe"))
            assertNotEquals(SearchText.fold("мой"), SearchText.fold("мои"))
        } finally {
            store.deleteNote(order.id)
            store.deleteNote(accent.id)
            store.deleteNote(hidden.id)
        }
    }

    @Test
    fun titlesAreUniqueInsideAFolder() {
        val base = "Unique ${System.currentTimeMillis()}"
        val first = store.createNote("My notes", "markdown", null, base, "one")
        val second = store.createNote("My notes", "markdown", null, base, "two")
        try {
            assertEquals(base, first.heading)
            assertEquals("$base (1)", second.heading)
            val renamed = store.updateNoteHeading(second.id, base)
            assertEquals("$base (1)", renamed)
        } finally {
            store.deleteNote(first.id)
            store.deleteNote(second.id)
        }
    }

    @Test
    fun restoringTrashedNoteKeepsTitlesUnique() {
        val base = "Trash ${System.currentTimeMillis()}"
        val first = store.createNote("My notes", "markdown", null, base, "one")
        store.setTrashed(first.id, true)
        val second = store.createNote("My notes", "markdown", null, base, "two")
        try {
            assertEquals(base, second.heading)
            store.setTrashed(first.id, false)
            assertEquals("$base (1)", store.note(first.id)?.heading)
        } finally {
            store.deleteNote(first.id)
            store.deleteNote(second.id)
        }
    }

    @Test
    fun checkboxesInOrdinaryNotesAppearAndToggle() {
        val base = "Checklist ${System.currentTimeMillis()}"
        val markdown = store.createNote(
            "My notes",
            "markdown",
            null,
            base,
            "- [ ] First\n- [x] Second",
        )
        try {
            val parsed = ChecklistParser.items(
                markdown.type,
                store.note(markdown.id)?.content.orEmpty(),
            )
            assertEquals(2, parsed.size)
            assertFalse(parsed[0].completed)
            assertTrue(parsed[1].completed)
            assertTrue(store.notesWithTasks("My notes").any { it.id == markdown.id })
            assertTrue(store.toggleChecklistItem(markdown.id, 0))
            assertTrue(store.note(markdown.id)?.content.orEmpty().contains("- [x] First"))
        } finally {
            store.deleteNote(markdown.id)
        }

        val html = store.createNote(
            "My notes",
            "note",
            null,
            "$base html",
            "<p>Intro</p><ul><li><input type=\"checkbox\"> Html task</li></ul>",
        )
        try {
            val parsed = ChecklistParser.items(
                html.type,
                store.note(html.id)?.content.orEmpty(),
            )
            assertEquals(1, parsed.size)
            assertTrue(store.toggleChecklistItem(html.id, 0))
            assertTrue(store.note(html.id)?.content.orEmpty().contains("checked"))
        } finally {
            store.deleteNote(html.id)
        }
    }
}
