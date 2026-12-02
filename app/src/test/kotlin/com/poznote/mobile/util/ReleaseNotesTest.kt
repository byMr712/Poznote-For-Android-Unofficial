package com.poznote.mobile.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesTest {
    @Test
    fun parsesHeadingsBulletsAndBlankLines() {
        val notes = """
            ## New Features
            - A mechanism has been implemented to clear the installer cache after an over-the-air application update.
            - Now, when you manually check for updates in the settings, it also triggers the attractive update interface—just like when an update is detected automatically.

            ## Bug Fixes
            - Fixed an issue where the app would continue to store the installation file cache after an update.
        """.trimIndent()

        val blocks = parseReleaseNotes(notes)

        assertEquals(ChangelogBlock.Heading(2, "New Features"), blocks[0])
        assertEquals(0, (blocks[1] as ChangelogBlock.Bullet).depth)
        assertEquals(ChangelogBlock.Spacer, blocks[3])
        assertEquals(ChangelogBlock.Heading(2, "Bug Fixes"), blocks[4])
        assertEquals(
            "Fixed an issue where the app would continue to store the installation file cache after an update.",
            (blocks[5] as ChangelogBlock.Bullet).text,
        )
        assertTrue(blocks.none { it is ChangelogBlock.Bullet && it.text.startsWith("- ") })
    }

    @Test
    fun keepsNestedListsAndNumbering() {
        val blocks = parseReleaseNotes(
            """
            - Parent
              - Child
            1. First
            2. Second
            """.trimIndent(),
        )

        assertEquals(ChangelogBlock.Bullet("Parent", 0), blocks[0])
        assertEquals(ChangelogBlock.Bullet("Child", 1), blocks[1])
        assertEquals(ChangelogBlock.Numbered("First", 0, 1), blocks[2])
        assertEquals(ChangelogBlock.Numbered("Second", 0, 2), blocks[3])
    }

    @Test
    fun joinsWrappedListItemLines() {
        val blocks = parseReleaseNotes(
            """
            - A long item
              that continues on the next line.
            """.trimIndent(),
        )

        assertEquals(ChangelogBlock.Bullet("A long item that continues on the next line.", 0), blocks.single())
    }

    @Test
    fun parsesQuotesCodeAndTaskItems() {
        val blocks = parseReleaseNotes(
            """
            > Read this first
            ```
            val answer = 42
            ```
            - [x] Done
            - [ ] Pending
            3. Third
            """.trimIndent(),
        )

        assertEquals(ChangelogBlock.Quote("Read this first"), blocks[0])
        assertEquals(ChangelogBlock.Code("val answer = 42"), blocks[1])
        assertEquals(ChangelogBlock.Bullet("☑ Done", 0), blocks[2])
        assertEquals(ChangelogBlock.Bullet("☐ Pending", 0), blocks[3])
        assertEquals(ChangelogBlock.Numbered("Third", 0, 3), blocks[4])
    }

    @Test
    fun emptyNotesProduceNoBlocks() {
        assertTrue(parseReleaseNotes(null).isEmpty())
        assertTrue(parseReleaseNotes("  \n\n ").isEmpty())
    }
}
