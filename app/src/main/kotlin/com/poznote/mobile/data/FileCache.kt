package com.poznote.mobile.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

class FileCache(context: Context) {
    private val appContext = context.applicationContext
    private val ioLock = Any()
    private val gson = Gson()
    private val cacheRoot = File(context.cacheDir, "poznote-cache").apply { mkdirs() }
    private val dataRoot = File(context.filesDir, "poznote-cache").apply { mkdirs() }
    private val drafts = File(dataRoot, "drafts").apply { mkdirs() }
    private val snapshots = File(cacheRoot, "snapshots").apply { mkdirs() }
    private val snapshotDetails = File(cacheRoot, "snapshot-details").apply { mkdirs() }
    private val templateNotes = File(cacheRoot, "templates").apply { mkdirs() }

    init {
        migrateLegacyCache()
    }

    /**
     * Notes, folders, tags and note snapshots used to live in filesDir, where
     * Android's "Clear cache" could not reach them. Move them to cacheDir once
     * and leave drafts in filesDir so unsent work survives clearing the cache.
     */
    private fun migrateLegacyCache() {
        dataRoot.listFiles().orEmpty()
            .filter { file ->
                file.isFile && (
                    file.name.startsWith("notes-") ||
                        file.name.startsWith("folders-") ||
                        file.name.startsWith("tags-")
                    )
            }
            .forEach { file ->
                val target = File(cacheRoot, file.name)
                if (runCatching { if (!target.exists()) file.copyTo(target, overwrite = true) }.isSuccess) {
                    file.delete()
                }
            }
        val legacySnapshots = File(dataRoot, "snapshots")
        if (legacySnapshots.isDirectory) {
            legacySnapshots.listFiles().orEmpty().forEach { file ->
                val target = File(snapshots, file.name)
                if (runCatching { if (!target.exists()) file.copyTo(target, overwrite = true) }.isSuccess) {
                    file.delete()
                }
            }
            legacySnapshots.delete()
        }
    }

    private fun File.writeTextSecure(text: String) {
        synchronized(ioLock) {
            writeText(LocalCrypto.encode(appContext, text))
        }
    }

    private fun File.readTextSecure(): String = synchronized(ioLock) {
        LocalCrypto.decode(appContext, readText()).orEmpty()
    }

    /** Encrypt old plaintext cache/draft files once XChaCha20 is enabled. */
    fun migrateEncryption() {
        if (!LocalCrypto.enabled(appContext)) return
        synchronized(ioLock) {
            listOf(cacheRoot, drafts, snapshots, snapshotDetails, templateNotes).forEach { dir ->
                dir.walkTopDown()
                    .filter { it.isFile && it.extension == "json" }
                    .forEach { file ->
                        runCatching {
                            val raw = file.readText()
                            if (!raw.startsWith(LocalCrypto.PREFIX)) {
                                val encrypted = LocalCrypto.encode(appContext, raw)
                                val temp = File(file.parentFile, file.name + ".tmp")
                                temp.writeText(encrypted)
                                if (!temp.renameTo(file)) {
                                    file.writeText(encrypted)
                                    temp.delete()
                                }
                            }
                        }
                    }
            }
        }
    }

    private fun safe(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "default" }

    fun saveNoteList(workspace: String, notes: List<NoteSummary>) {
        File(cacheRoot, "notes-${safe(workspace)}.json").writeTextSecure(gson.toJson(notes))
    }

    fun loadNoteList(workspace: String): List<NoteSummary> = runCatching {
        val type = object : TypeToken<List<NoteSummary>>() {}.type
        gson.fromJson<List<NoteSummary>>(File(cacheRoot, "notes-${safe(workspace)}.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveFolders(workspace: String, folders: List<Folder>) {
        File(cacheRoot, "folders-${safe(workspace)}.json").writeTextSecure(gson.toJson(folders))
    }

    fun loadFolders(workspace: String): List<Folder> = runCatching {
        val type = object : TypeToken<List<Folder>>() {}.type
        gson.fromJson<List<Folder>>(File(cacheRoot, "folders-${safe(workspace)}.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveTags(workspace: String, tags: List<String>) {
        File(cacheRoot, "tags-${safe(workspace)}.json").writeTextSecure(gson.toJson(tags))
    }

    fun saveTagColors(colors: Map<String, String>) {
        File(cacheRoot, "tag-colors.json").writeTextSecure(gson.toJson(colors))
    }

    fun loadTagColors(): Map<String, String> = runCatching {
        val type = object : TypeToken<Map<String, String>>() {}.type
        gson.fromJson<Map<String, String>>(File(cacheRoot, "tag-colors.json").readTextSecure(), type)
    }.getOrDefault(emptyMap())

    fun loadTags(workspace: String): List<String> = runCatching {
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson<List<String>>(File(cacheRoot, "tags-${safe(workspace)}.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveTemplateList(workspace: String, templates: List<NoteSummary>) {
        File(cacheRoot, "templates-${safe(workspace)}.json").writeTextSecure(gson.toJson(templates))
    }

    fun loadTemplateList(workspace: String): List<NoteSummary> = runCatching {
        val type = object : TypeToken<List<NoteSummary>>() {}.type
        gson.fromJson<List<NoteSummary>>(
            File(cacheRoot, "templates-${safe(workspace)}.json").readTextSecure(),
            type,
        )
    }.getOrDefault(emptyList())

    fun hasTemplateList(workspace: String): Boolean =
        File(cacheRoot, "templates-${safe(workspace)}.json").exists()

    fun saveTemplateNote(note: Note) {
        File(templateNotes, "template-${note.id}.json").writeTextSecure(gson.toJson(note))
    }

    fun loadTemplateNote(id: Int): Note? = runCatching {
        gson.fromJson(File(templateNotes, "template-$id.json").readTextSecure(), Note::class.java)
    }.getOrNull()

    fun saveWorkspaces(workspaces: List<Workspace>) {
        File(cacheRoot, "workspaces.json").writeTextSecure(gson.toJson(workspaces))
    }

    fun loadWorkspaces(): List<Workspace> = runCatching {
        val type = object : TypeToken<List<Workspace>>() {}.type
        gson.fromJson<List<Workspace>>(File(cacheRoot, "workspaces.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveTasks(workspace: String?, tasks: List<TaskNote>) {
        File(cacheRoot, "tasks-${safe(workspace.orEmpty())}.json").writeTextSecure(gson.toJson(tasks))
    }

    fun loadTasks(workspace: String?): List<TaskNote> = runCatching {
        val type = object : TypeToken<List<TaskNote>>() {}.type
        gson.fromJson<List<TaskNote>>(File(cacheRoot, "tasks-${safe(workspace.orEmpty())}.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveReminders(reminders: List<ReminderNotification>) {
        File(cacheRoot, "reminders.json").writeTextSecure(gson.toJson(reminders))
    }

    fun saveDiarySettings(settings: DiarySettings) {
        File(cacheRoot, "diary-settings.json").writeTextSecure(gson.toJson(settings))
    }

    fun loadDiarySettings(): DiarySettings? = runCatching {
        gson.fromJson(File(cacheRoot, "diary-settings.json").readTextSecure(), DiarySettings::class.java)
    }.getOrNull()

    fun loadReminders(): List<ReminderNotification> = runCatching {
        val type = object : TypeToken<List<ReminderNotification>>() {}.type
        gson.fromJson<List<ReminderNotification>>(File(cacheRoot, "reminders.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveMentions(mentions: List<Mention>) {
        File(cacheRoot, "mentions.json").writeTextSecure(gson.toJson(mentions))
    }

    fun loadMentions(): List<Mention> = runCatching {
        val type = object : TypeToken<List<Mention>>() {}.type
        gson.fromJson<List<Mention>>(File(cacheRoot, "mentions.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveShared(items: List<SharedItem>, workspaces: List<SharedWorkspace>) {
        val type = object : TypeToken<List<SharedItem>>() {}.type
        File(cacheRoot, "shared-items.json").writeTextSecure(gson.toJson(items, type))
        val wsType = object : TypeToken<List<SharedWorkspace>>() {}.type
        File(cacheRoot, "shared-workspaces.json").writeTextSecure(gson.toJson(workspaces, wsType))
    }

    fun loadSharedItems(): List<SharedItem> = runCatching {
        val type = object : TypeToken<List<SharedItem>>() {}.type
        gson.fromJson<List<SharedItem>>(File(cacheRoot, "shared-items.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun loadSharedWorkspaces(): List<SharedWorkspace> = runCatching {
        val type = object : TypeToken<List<SharedWorkspace>>() {}.type
        gson.fromJson<List<SharedWorkspace>>(File(cacheRoot, "shared-workspaces.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveTrash(workspace: String?, notes: List<TrashNote>) {
        File(cacheRoot, "trash-${safe(workspace.orEmpty())}.json").writeTextSecure(gson.toJson(notes))
    }

    fun loadTrash(workspace: String?): List<TrashNote> = runCatching {
        val type = object : TypeToken<List<TrashNote>>() {}.type
        gson.fromJson<List<TrashNote>>(File(cacheRoot, "trash-${safe(workspace.orEmpty())}.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveAttachments(noteId: Int, attachments: List<Attachment>) {
        File(cacheRoot, "attachments-$noteId.json").writeTextSecure(gson.toJson(attachments))
    }

    fun loadAttachments(noteId: Int): List<Attachment> = runCatching {
        val type = object : TypeToken<List<Attachment>>() {}.type
        gson.fromJson<List<Attachment>>(File(cacheRoot, "attachments-$noteId.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun saveSnapshots(noteId: Int, snapshots: List<Snapshot>, currentHash: String?) {
        val type = object : TypeToken<List<Snapshot>>() {}.type
        File(cacheRoot, "snapshots-$noteId.json").writeTextSecure(gson.toJson(snapshots, type))
        File(cacheRoot, "snapshots-$noteId-hash.txt").writeTextSecure(currentHash.orEmpty())
    }

    fun loadSnapshots(noteId: Int): List<Snapshot> = runCatching {
        val type = object : TypeToken<List<Snapshot>>() {}.type
        gson.fromJson<List<Snapshot>>(File(cacheRoot, "snapshots-$noteId.json").readTextSecure(), type)
    }.getOrDefault(emptyList())

    fun loadSnapshotsHash(noteId: Int): String? = runCatching {
        File(cacheRoot, "snapshots-$noteId-hash.txt").readTextSecure().ifBlank { null }
    }.getOrNull()

    fun saveSnapshotDetail(noteId: Int, snapshotKey: String, snapshot: Snapshot) {
        File(snapshotDetails, "snapshot-${noteId}-${safe(snapshotKey)}.json")
            .writeTextSecure(gson.toJson(snapshot))
    }

    fun loadSnapshotDetail(noteId: Int, snapshotKey: String): Snapshot? = runCatching {
        gson.fromJson(
            File(snapshotDetails, "snapshot-${noteId}-${safe(snapshotKey)}.json").readTextSecure(),
            Snapshot::class.java,
        )
    }.getOrNull()

    fun saveNote(note: Note) {
        File(snapshots, "note-${note.id}.json").writeTextSecure(gson.toJson(note))
    }

    fun loadNote(id: Int): Note? = runCatching {
        gson.fromJson(File(snapshots, "note-$id.json").readTextSecure(), Note::class.java)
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
        File(drafts, "draft-$noteId.json").writeTextSecure(gson.toJson(obj))
    }

    fun saveDraft(draft: Draft) {
        File(drafts, "draft-${draft.noteId}.json").writeTextSecure(gson.toJson(draft))
    }

    fun listDrafts(): List<Draft> = runCatching {
        drafts.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.startsWith("draft-") && it.name.endsWith(".json") }
            .mapNotNull { file ->
                runCatching { gson.fromJson(file.readTextSecure(), Draft::class.java) }.getOrNull()
            }
            .sortedByDescending { it.savedAt }
    }.getOrDefault(emptyList())

    fun loadDraft(noteId: Int): Draft? = runCatching {
        gson.fromJson(File(drafts, "draft-$noteId.json").readTextSecure(), Draft::class.java)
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
