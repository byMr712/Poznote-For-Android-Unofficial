package com.poznote.mobile.data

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

    fun clearNote(id: Int) {
        File(snapshots, "note-$id.json").delete()
    }

    fun saveDraft(
        noteId: Int,
        heading: String,
        content: String,
        tags: String,
        folderId: Int?,
        version: String? = null,
        workspace: String? = null,
        type: String? = null,
        baseHeading: String? = null,
        baseContent: String? = null,
        baseTags: String? = null,
        baseFolderId: Int? = null,
        conflict: Boolean = false,
        lastError: String? = null,
        isNew: Boolean = false,
    ) {
        val obj = Draft(
            noteId = noteId,
            heading = heading,
            content = content,
            tags = tags,
            folderId = folderId,
            savedAt = System.currentTimeMillis(),
            version = version,
            workspace = workspace,
            type = type,
            baseHeading = baseHeading,
            baseContent = baseContent,
            baseTags = baseTags,
            baseFolderId = baseFolderId,
            conflict = conflict,
            lastError = lastError,
            isNew = isNew,
        )
        File(drafts, "draft-$noteId.json").writeText(gson.toJson(obj))
    }

    fun saveDraft(draft: Draft) {
        File(drafts, "draft-${draft.noteId}.json").writeText(gson.toJson(draft))
    }

    fun listDrafts(): List<Draft> = runCatching {
        drafts.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.startsWith("draft-") && it.name.endsWith(".json") }
            .mapNotNull { file ->
                runCatching { gson.fromJson(file.readText(), Draft::class.java) }.getOrNull()
            }
            .sortedByDescending { it.savedAt }
    }.getOrDefault(emptyList())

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
        val version: String? = null,
        val workspace: String? = null,
        val type: String? = null,
        val baseHeading: String? = null,
        val baseContent: String? = null,
        val baseTags: String? = null,
        val baseFolderId: Int? = null,
        val conflict: Boolean = false,
        val lastError: String? = null,
        val isNew: Boolean = false,
    )
}
