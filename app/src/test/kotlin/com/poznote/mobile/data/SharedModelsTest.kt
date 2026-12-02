package com.poznote.mobile.data

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedModelsTest {
    private val gson = Gson()

    @Test
    fun parsesNotesFoldersAndWorkspaces() {
        val json = """
            {
              "success": true,
              "items": [
                {
                  "_type": "shared_with_me_note",
                  "note_id": 42,
                  "heading": "Общая заметка",
                  "workspace": "Work",
                  "owner_id": 2,
                  "owner_name": "alice",
                  "url": "https://example.test/token"
                },
                {
                  "_type": "shared_with_me_folder",
                  "folder_id": 7,
                  "folder_name": "Общая папка",
                  "workspace": "Work",
                  "owner_id": 2,
                  "owner_name": "alice",
                  "url": "https://example.test/folder/token"
                }
              ],
              "shared_workspaces": [
                {
                  "workspace": "Shared",
                  "owner_id": 3,
                  "owner_name": "bob",
                  "read_only": true
                }
              ]
            }
        """.trimIndent()

        val response = gson.fromJson(json, SharedWithMeResponse::class.java)

        assertTrue(response.success)
        assertEquals(2, response.items.size)
        assertEquals("Общая заметка", response.items[0].heading)
        assertEquals("Общая папка", response.items[1].folderName)
        assertEquals(1, response.sharedWorkspaces.size)
        assertEquals("Shared", response.sharedWorkspaces[0].workspace)
        assertTrue(response.sharedWorkspaces[0].readOnly)
    }

    @Test
    fun parsesOwnLinksForTheLinksTab() {
        val json = """
            {
              "success": true,
              "shared_notes": [
                {
                  "share_id": 11,
                  "note_id": 42,
                  "folder_id": 7,
                  "token": "note-token",
                  "heading": "Новая заметка",
                  "type": "markdown",
                  "workspace": "Work",
                  "access_mode": "read_only",
                  "disabled": 0,
                  "hasPassword": true,
                  "shared_date": "2026-12-01 10:00:00",
                  "updated": "2026-12-02 09:00:00",
                  "folder_path": "Тест папка",
                  "shared_via_folder": false,
                  "url": "https://example.test/note-token"
                }
              ],
              "shared_folders": [
                {
                  "id": 12,
                  "folder_id": 7,
                  "token": "folder-token",
                  "folder_name": "Тест папка",
                  "workspace": "Work",
                  "access_mode": "read_only",
                  "disabled": 1,
                  "password": false,
                  "created": "2026-12-01 09:00:00",
                  "folder_path": "Тест папка",
                  "public_url": "https://example.test/folder/folder-token",
                  "note_count": 1
                }
              ]
            }
        """.trimIndent()

        val response = gson.fromJson(json, SharedLinksResponse::class.java)

        assertTrue(response.success)
        assertEquals(1, response.sharedNotes.size)
        assertEquals(42, response.sharedNotes[0].noteId)
        assertEquals(7, response.sharedNotes[0].folderId)
        assertEquals("note-token", response.sharedNotes[0].token)
        assertEquals("2026-12-02 09:00:00", response.sharedNotes[0].updated)
        assertTrue(response.sharedNotes[0].hasPassword)
        assertEquals(1, response.sharedFolders.size)
        assertEquals("Тест папка", response.sharedFolders[0].folderName)
        assertEquals(1, response.sharedFolders[0].noteCount)
        assertEquals(1, response.sharedFolders[0].disabled)
    }
}
