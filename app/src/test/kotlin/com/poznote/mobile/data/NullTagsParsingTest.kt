package com.poznote.mobile.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A note without tags can reach the API as `"tags": null`. Gson writes that
 * null straight into the Kotlin String field, so the getters have to accept it
 * instead of calling split() on null (the context menu used to crash here).
 */
class NullTagsParsingTest {
    private val gson = Gson()

    private data class TagProbe(
        @field:com.google.gson.annotations.JsonAdapter(value = NullToEmptyStringAdapter::class, nullSafe = false)
        val tags: String = "",
    )

    @Test
    fun adapterAppliesToASimpleField() {
        val probe = gson.fromJson("""{"tags":null}""", TagProbe::class.java)
        assertEquals("", probe.tags)
    }

    @Test
    fun noteSummaryAcceptsNullTags() {
        val note = gson.fromJson("""{"id":1,"heading":"Welcome","tags":null}""", NoteSummary::class.java)
        assertEquals("", note.tags)
        assertTrue(note.tagList.isEmpty())
    }

    @Test
    fun noteAcceptsNullTags() {
        val note = gson.fromJson("""{"id":1,"heading":"Welcome","tags":null}""", Note::class.java)
        assertEquals("", note.tags)
        assertTrue(note.tagList.isEmpty())
    }

    @Test
    fun trashNoteAcceptsNullTags() {
        val note = gson.fromJson("""{"id":1,"heading":"Welcome","tags":null}""", TrashNote::class.java)
        assertEquals("", note.tags)
    }

    @Test
    fun normalTagsStillSplit() {
        val note = gson.fromJson("""{"id":1,"tags":"one, two"}""", NoteSummary::class.java)
        assertEquals(listOf("one", "two"), note.tagList)
    }
}

