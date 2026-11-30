package com.bymr712.poznote.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class FileCache(context: Context) {
    private val gson = Gson()
    private val root = File(context.filesDir, "poznote-cache").apply { mkdirs() }
    private val drafts = File(root, "drafts").apply { mkdirs() }
    private val snapshots = File(root, "snapshots").apply { mkdirs() }

    private fun safe(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "default" }

    fun saveNoteList(workspace: String, notes: List<NoteSummary>) {
        File(root, "notes-${safe(workspace)}.json").writeText(gson.toJson(notes))
    }

    fun loadNoteList(workspace: String): List<NoteSummary> = runCatching {
        val type = object : TypeToken<List<NoteSummary>>() {}.type
        gson.fromJson<List<NoteSummary>>(File(root, "notes-${safe(workspace)}.json").readText(), type)
    }.getOrDefault(emptyList())

    fun saveFolders(workspace: String, folders: List<Folder>) {
        File(root, "folders-${safe(workspace)}.json").writeText(gson.toJson(folders))
    }

    fun loadFolders(workspace: String): List<Folder> = runCatching {
        val type = object : TypeToken<List<Folder>>() {}.type
        gson.fromJson<List<Folder>>(File(root, "folders-${safe(workspace)}.json").readText(), type)
    }.getOrDefault(emptyList())

    fun saveTags(workspace: String, tags: List<String>) {
        File(root, "tags-${safe(workspace)}.json").writeText(gson.toJson(tags))
    }

    fun loadTags(workspace: String): List<String> = runCatching {
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson<List<String>>(File(root, "tags-${safe(workspace)}.json").readText(), type)
    }.getOrDefault(emptyList())

    fun saveNote(note: Note) {
        File(snapshots, "note-${note.id}.json").writeText(gson.toJson(note))
    }

    fun loadNote(id: Int): Note? = runCatching {
        gson.fromJson(File(snapshots, "note-$id.json").readText(), Note::class.java)
    }.getOrNull()

    fun saveDraft(noteId: Int, heading: String, content: String, tags: String, folderId: Int?) {
        val obj = Draft(noteId, heading, content, tags, folderId, System.currentTimeMillis())
        File(drafts, "draft-$noteId.json").writeText(gson.toJson(obj))
    }

    fun loadDraft(noteId: Int): Draft? = runCatching {
        gson.fromJson(File(drafts, "draft-$noteId.json").readText(), Draft::class.java)
    }.getOrNull()

    fun clearDraft(noteId: Int) {
        File(drafts, "draft-$noteId.json").delete()
    }

    data class Draft(
        val noteId: Int,
        val heading: String,
        val content: String,
        val tags: String,
        val folderId: Int?,
        val savedAt: Long,
    )
}
