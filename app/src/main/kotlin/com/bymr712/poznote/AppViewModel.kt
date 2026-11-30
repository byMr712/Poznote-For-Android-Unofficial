package com.bymr712.poznote

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bymr712.poznote.data.ApiClient
import com.bymr712.poznote.data.ApiException
import com.bymr712.poznote.data.Attachment
import com.bymr712.poznote.data.Folder
import com.bymr712.poznote.data.Note
import com.bymr712.poznote.data.NoteSummary
import com.bymr712.poznote.data.Session
import com.bymr712.poznote.data.SessionStore
import com.bymr712.poznote.data.TaskItem
import com.bymr712.poznote.data.TaskNote
import com.bymr712.poznote.data.UpdateNoteResult
import com.bymr712.poznote.data.TrashNote
import com.bymr712.poznote.data.FileCache
import com.bymr712.poznote.data.Workspace
import com.bymr712.poznote.ui.theme.AppTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AppUiState(
    val restored: Boolean = false,
    val session: Session? = null,
    val loginBusy: Boolean = false,
    val loginError: String? = null,
    val theme: AppTheme = AppTheme.LIGHT,
    val workspaces: List<Workspace> = emptyList(),
    val workspace: String? = null,
    val folders: List<Folder> = emptyList(),
    val counts: Map<Int, Int> = emptyMap(),
    val notes: List<NoteSummary> = emptyList(),
    val tags: List<String> = emptyList(),
    val tasks: List<TaskNote> = emptyList(),
    val trash: List<TrashNote> = emptyList(),
    val searchResults: List<NoteSummary>? = null,
    val searchQuery: String = "",
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val listError: String? = null,
    val selectedNote: Note? = null,
    val selectedAttachments: List<Attachment> = emptyList(),
    val selectedTasks: List<TaskItem> = emptyList(),
    val noteLoading: Boolean = false,
    val noteError: String? = null,
    val saving: Boolean = false,
    val saveError: String? = null,
    val lastSavedAt: Long? = null,
    val draftNotice: Boolean = false,
    val conflictMessage: String? = null,
    val serverVersion: String? = null,
    val offline: Boolean = false,
    val shareSubject: String? = null,
    val shareText: String? = null,
) {
    val isLoggedIn: Boolean get() = session != null
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SessionStore(application)
    private val cache = FileCache(application)
    private var api: ApiClient? = null
    private var saveJob: kotlinx.coroutines.Job? = null

    private val _state = MutableStateFlow(AppUiState(theme = store.theme, restored = false))
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        restoreSession()
    }

    private fun restoreSession() {
        viewModelScope.launch {
            val saved = store.load()
            if (saved == null) {
                _state.update { it.copy(restored = true) }
                return@launch
            }
            val client = ApiClient(saved.server, saved.username, saved.password, saved.userId)
            api = client
            try {
                client.login()
                val workspaces = client.workspaces()
                val workspace = store.lastWorkspace?.takeIf { name -> workspaces.any { it.name == name } }
                    ?: workspaces.firstOrNull()?.name
                _state.update {
                    it.copy(
                        restored = true,
                        session = saved,
                        workspaces = workspaces,
                        workspace = workspace,
                        loginError = null,
                    )
                }
                if (workspace != null) {
                    loadWorkspace(workspace, initial = true)
                }
                if (_state.value.shareText != null) createShareNote()
            } catch (e: ApiException) {
                if (e.statusCode == 401 || e.statusCode == 403) {
                    store.clear()
                    _state.update { it.copy(restored = true, session = null, loginError = e.message) }
                } else {
                    // Keep the saved session for offline reading.
                    val ws = store.lastWorkspace
                    _state.update {
                        it.copy(
                            restored = true,
                            session = saved,
                            workspace = ws,
                            offline = true,
                            listError = e.message,
                        )
                    }
                    if (ws != null) loadCached(ws)
                }
            } catch (e: Exception) {
                _state.update { it.copy(restored = true, loginError = e.message ?: "Не удалось войти") }
            }
        }
    }

    fun login(server: String, username: String, secret: String) {
        if (_state.value.loginBusy) return
        viewModelScope.launch {
            _state.update { it.copy(loginBusy = true, loginError = null) }
            try {
                val normalized = ApiClient.normalizeServer(server)
                val client = ApiClient(normalized, username.trim(), secret)
                val user = client.login()
                val session = Session(normalized, username.trim(), secret, user.id)
                store.save(session)
                api = client
                val workspaces = client.workspaces()
                val workspace = workspaces.firstOrNull()?.name
                store.lastWorkspace = workspace
                _state.update {
                    it.copy(
                        session = session,
                        loginBusy = false,
                        loginError = null,
                        workspaces = workspaces,
                        workspace = workspace,
                        offline = false,
                    )
                }
                if (workspace != null) loadWorkspace(workspace, initial = true)
                if (_state.value.shareText != null) createShareNote()
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loginBusy = false,
                        loginError = (e as? ApiException)?.message ?: e.message ?: "Не удалось подключиться",
                    )
                }
            }
        }
    }

    fun setSharedText(subject: String?, text: String) {
        _state.update { it.copy(shareSubject = subject, shareText = text) }
        if (_state.value.session != null) createShareNote()
    }

    private fun createShareNote() {
        val text = _state.value.shareText ?: return
        val subject = _state.value.shareSubject
        val workspace = _state.value.workspace ?: return
        val title = subject?.takeIf { it.isNotBlank() }
            ?: text.lineSequence().firstOrNull()?.take(80)?.ifBlank { null }
            ?: "Поделиться"
        viewModelScope.launch {
            try {
                val id = api?.createNote(title, text, "shared", null, workspace, "markdown") ?: return@launch
                _state.update { it.copy(shareSubject = null, shareText = null) }
                refresh()
                openNote(id)
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun logout() {
        store.clear()
        api = null
        _state.value = AppUiState(restored = true, theme = store.theme)
    }

    fun selectWorkspace(name: String) {
        if (_state.value.workspace == name) return
        store.lastWorkspace = name
        _state.update { it.copy(workspace = name, searchResults = null, searchQuery = "") }
        viewModelScope.launch { loadWorkspace(name, initial = false) }
    }

    private suspend fun loadWorkspace(workspace: String, initial: Boolean) {
        val client = api ?: return
        _state.update { it.copy(loading = true, listError = null, offline = false) }
        try {
            coroutineScope {
                val foldersDeferred = async { client.folders(workspace) }
                val countsDeferred = async { client.folderCounts(workspace) }
                val notesDeferred = async { client.allNotes(workspace) }
                val tagsDeferred = async { client.tags(workspace) }
                val folders = foldersDeferred.await()
                val counts = countsDeferred.await()
                val notes = notesDeferred.await()
                val tags = tagsDeferred.await()
                cache.saveFolders(workspace, folders)
                cache.saveNoteList(workspace, notes)
                cache.saveTags(workspace, tags)
                val numericCounts = counts.mapNotNull { (key, value) ->
                    key.toIntOrNull()?.let { it to value }
                }.toMap()
                _state.update {
                    it.copy(
                        folders = folders,
                        counts = numericCounts,
                        notes = notes.sortedByDescending { note -> note.updated ?: "" },
                        tags = tags,
                        loading = false,
                        listError = null,
                    )
                }
            }
            client.version().currentVersion?.let { version ->
                _state.update { it.copy(serverVersion = version) }
            }
        } catch (e: ApiException) {
            if (e.statusCode == 401 || e.statusCode == 403) {
                store.clear()
                _state.update { it.copy(loading = false, session = null, loginError = e.message) }
            } else {
                loadCached(workspace)
                _state.update { it.copy(loading = false, offline = true, listError = e.message) }
            }
        } catch (e: Exception) {
            loadCached(workspace)
            _state.update { it.copy(loading = false, offline = true, listError = e.message ?: "Ошибка загрузки") }
        }
    }

    private fun loadCached(workspace: String) {
        val folders = cache.loadFolders(workspace)
        val notes = cache.loadNoteList(workspace)
        val tags = cache.loadTags(workspace)
        _state.update {
            it.copy(
                folders = folders.ifEmpty { it.folders },
                notes = notes.ifEmpty { it.notes },
                tags = tags.ifEmpty { it.tags },
                workspace = workspace,
                loading = false,
            )
        }
    }

    fun refresh() {
        val workspace = _state.value.workspace ?: return
        if (_state.value.refreshing) return
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            loadWorkspace(workspace, initial = false)
            _state.update { it.copy(refreshing = false) }
        }
    }

    fun search(query: String) {
        _state.update { it.copy(searchQuery = query) }
        val workspace = _state.value.workspace ?: return
        if (query.isBlank()) {
            _state.update { it.copy(searchResults = null) }
            return
        }
        viewModelScope.launch {
            try {
                val results = api?.searchNotes(workspace, query).orEmpty()
                _state.update { it.copy(searchResults = results) }
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun clearSearch() {
        _state.update { it.copy(searchResults = null, searchQuery = "") }
    }

    fun openNote(id: Int) {
        viewModelScope.launch {
            _state.update { it.copy(noteLoading = true, noteError = null, draftNotice = false, conflictMessage = null) }
            val client = api
            if (client == null) {
                _state.update { it.copy(noteLoading = false, noteError = "Нет подключения") }
                return@launch
            }
            try {
                var note = client.note(id)
                cache.saveNote(note)
                val draft = cache.loadDraft(id)
                if (draft != null && draft.savedAt > 0L) {
                    note = note.copy(
                        heading = draft.heading,
                        content = draft.content,
                        tags = draft.tags,
                        folderId = draft.folderId ?: note.folderId,
                    )
                    _state.update { it.copy(draftNotice = true) }
                }
                val attachments = runCatching { client.attachments(id) }.getOrDefault(emptyList())
                val tasks = if (note.type == "tasklist") {
                    runCatching { client.noteTasks(id) }.getOrDefault(emptyList())
                } else emptyList()
                _state.update {
                    it.copy(
                        selectedNote = note,
                        selectedAttachments = attachments,
                        selectedTasks = tasks,
                        noteLoading = false,
                        saveError = null,
                        lastSavedAt = null,
                    )
                }
            } catch (e: Exception) {
                val cached = cache.loadNote(id)
                if (cached != null) {
                    _state.update {
                        it.copy(
                            selectedNote = cached,
                            selectedAttachments = emptyList(),
                            selectedTasks = emptyList(),
                            noteLoading = false,
                            noteError = "Показана офлайн-копия",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(noteLoading = false, noteError = (e as? ApiException)?.message ?: e.message)
                    }
                }
            }
        }
    }

    fun closeNote() {
        _state.update {
            it.copy(selectedNote = null, selectedAttachments = emptyList(), selectedTasks = emptyList(), noteError = null)
        }
    }

    fun saveNote(
        note: Note,
        heading: String,
        content: String,
        tags: String,
        folderId: Int?,
        onDone: (Boolean) -> Unit = {},
    ) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250)
            _state.update { it.copy(saving = true, saveError = null, conflictMessage = null) }
            val client = api
            if (client == null) {
                cache.saveDraft(note.id, heading, content, tags, folderId)
                _state.update { it.copy(saving = false, saveError = "Нет подключения. Черновик сохранён.") }
                onDone(false)
                return@launch
            }
            try {
                val latestVersion = _state.value.selectedNote
                    ?.takeIf { it.id == note.id }
                    ?.version
                    ?: note.version
                val result = client.updateNote(
                    id = note.id,
                    heading = heading,
                    content = if (note.type == "tasklist") null else content,
                    tags = tags,
                    folderId = folderId,
                    workspace = note.workspace,
                    ifVersion = latestVersion,
                )
                applySavedNote(note, heading, content, tags, folderId, result)
                onDone(true)
            } catch (e: ApiException) {
                cache.saveDraft(note.id, heading, content, tags, folderId)
                if (e.statusCode == 409) {
                    try {
                        val result = client.updateNote(
                            id = note.id,
                            heading = heading,
                            content = if (note.type == "tasklist") null else content,
                            tags = tags,
                            folderId = folderId,
                            workspace = note.workspace,
                            ifVersion = null,
                        )
                        applySavedNote(note, heading, content, tags, folderId, result)
                        _state.update {
                            it.copy(
                                conflictMessage = "Заметка была изменена на сервере; твоя версия сохранена поверх.",
                            )
                        }
                        onDone(true)
                    } catch (retry: Exception) {
                        _state.update { it.copy(saving = false, saveError = retry.message) }
                        onDone(false)
                    }
                } else {
                    _state.update { it.copy(saving = false, saveError = e.message) }
                    onDone(false)
                }
            } catch (e: Exception) {
                cache.saveDraft(note.id, heading, content, tags, folderId)
                _state.update { it.copy(saving = false, saveError = e.message) }
                onDone(false)
            }
        }
    }

    private fun applySavedNote(
        note: Note,
        heading: String,
        content: String,
        tags: String,
        folderId: Int?,
        result: UpdateNoteResult,
    ) {
        cache.clearDraft(note.id)
        val updated = note.copy(
            heading = heading,
            content = content,
            tags = tags,
            folderId = folderId,
            version = result.version ?: note.version,
            updated = result.updated ?: note.updated,
        )
        cache.saveNote(updated)
        _state.update { state ->
            state.copy(
                selectedNote = state.selectedNote?.takeIf { it.id == note.id }?.let {
                    it.copy(
                        heading = heading,
                        content = content,
                        tags = tags,
                        folderId = folderId,
                        version = result.version ?: it.version,
                        updated = result.updated ?: it.updated,
                    )
                } ?: state.selectedNote,
                notes = state.notes.map { n ->
                    if (n.id == note.id) {
                        n.copy(heading = heading, tags = tags, folderId = folderId, updated = result.updated ?: n.updated)
                    } else {
                        n
                    }
                },
                saving = false,
                saveError = null,
                lastSavedAt = System.currentTimeMillis(),
            )
        }
    }

    fun createNote(type: String, folderId: Int?, heading: String? = null) {
        val workspace = _state.value.workspace ?: return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, listError = null) }
            try {
                val client = api ?: return@launch
                val defaultHeading = heading ?: when (type) {
                    "markdown" -> "Новая заметка"
                    "tasklist" -> "Новый список"
                    else -> "Новая заметка"
                }
                val content = when (type) {
                    "tasklist" -> "[]"
                    else -> ""
                }
                val id = client.createNote(defaultHeading, content, "", folderId, workspace, type)
                val notes = client.allNotes(workspace)
                cache.saveNoteList(workspace, notes)
                _state.update { it.copy(notes = notes, loading = false) }
                openNote(id)
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, listError = (e as? ApiException)?.message ?: e.message) }
            }
        }
    }

    fun duplicateNote(id: Int) {
        viewModelScope.launch {
            try {
                val newId = api?.duplicateNote(id) ?: return@launch
                refresh()
                openNote(newId)
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun deleteNote(id: Int, permanent: Boolean = false) {
        viewModelScope.launch {
            try {
                api?.deleteNote(id, permanent)
                if (_state.value.selectedNote?.id == id) closeNote()
                _state.update { state ->
                    state.copy(notes = state.notes.filterNot { it.id == id })
                }
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun toggleFavorite(note: Note) {
        viewModelScope.launch {
            try {
                api?.toggleFavorite(note.id)
                val newFavorite = if (note.isFavorite) 0 else 1
                _state.update { state ->
                    state.copy(
                        selectedNote = state.selectedNote?.takeIf { it.id == note.id }?.copy(favorite = newFavorite),
                        notes = state.notes.map { if (it.id == note.id) it.copy(favorite = newFavorite) else it },
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun moveNote(noteId: Int, folderId: Int?) {
        viewModelScope.launch {
            try {
                api?.moveNote(noteId, folderId)
                _state.update { state ->
                    state.copy(selectedNote = state.selectedNote?.takeIf { it.id == noteId }?.copy(folderId = folderId))
                }
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun setLocked(noteId: Int, locked: Boolean) {
        viewModelScope.launch {
            try {
                api?.setLocked(noteId, locked)
                _state.update {
                    it.copy(selectedNote = it.selectedNote?.takeIf { n -> n.id == noteId }?.copy(locked = locked))
                }
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun archiveNote(noteId: Int) {
        viewModelScope.launch {
            try {
                api?.archiveNote(noteId)
                closeNote()
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun createFolder(name: String) {
        val workspace = _state.value.workspace ?: return
        viewModelScope.launch {
            try {
                api?.createFolder(name, workspace)
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun loadTasks() {
        viewModelScope.launch {
            try {
                val response = api?.tasks(_state.value.workspace)
                _state.update { it.copy(tasks = response?.all.orEmpty()) }
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun toggleTask(noteId: Int, task: TaskItem) {
        viewModelScope.launch {
            try {
                val updated = api?.updateTask(noteId, task.idText, completed = !task.completed)
                _state.update { state ->
                    state.copy(
                        selectedTasks = state.selectedTasks.map { if (it.idText == task.idText) updated ?: it else it },
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun addTask(noteId: Int, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            try {
                val task = api?.addTask(noteId, text.trim())
                if (task != null) {
                    _state.update { it.copy(selectedTasks = it.selectedTasks + task) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun deleteTask(noteId: Int, task: TaskItem) {
        viewModelScope.launch {
            try {
                api?.deleteTask(noteId, task.idText)
                _state.update { state ->
                    state.copy(selectedTasks = state.selectedTasks.filterNot { it.idText == task.idText })
                }
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun setTaskPriority(noteId: Int, task: TaskItem, priority: String) {
        viewModelScope.launch {
            try {
                val updated = api?.updateTask(noteId, task.idText, priority = priority)
                _state.update { state ->
                    state.copy(
                        selectedTasks = state.selectedTasks.map { if (it.idText == task.idText) updated ?: it else it },
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
            }
        }
    }

    fun loadTrash() {
        viewModelScope.launch {
            try {
                val notes = api?.trash(_state.value.workspace).orEmpty()
                _state.update { it.copy(trash = notes) }
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun restoreTrashNote(id: Int) {
        viewModelScope.launch {
            try {
                api?.restoreNote(id)
                _state.update { state -> state.copy(trash = state.trash.filterNot { it.id == id }) }
                refresh()
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun deleteTrashNote(id: Int) {
        viewModelScope.launch {
            try {
                api?.deleteTrashNote(id)
                _state.update { state -> state.copy(trash = state.trash.filterNot { it.id == id }) }
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            try {
                api?.emptyTrash(_state.value.workspace)
                _state.update { it.copy(trash = emptyList()) }
            } catch (e: Exception) {
                _state.update { it.copy(listError = e.message) }
            }
        }
    }

    fun uploadAttachment(noteId: Int, file: File, mime: String, onResult: (Attachment?) -> Unit) {
        viewModelScope.launch {
            try {
                val id = api?.uploadAttachment(noteId, file, mime) ?: return@launch
                val attachments = api?.attachments(noteId).orEmpty()
                _state.update { it.copy(selectedAttachments = attachments) }
                onResult(attachments.firstOrNull { it.id == id })
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
                onResult(null)
            }
        }
    }

    fun downloadAttachment(noteId: Int, attachment: Attachment, onDone: (File?) -> Unit) {
        viewModelScope.launch {
            try {
                val target = File(
                    getApplication<Application>().cacheDir,
                    "attachments/${attachment.id}_${attachment.displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")}",
                )
                api?.downloadAttachment(noteId, attachment.id, target)
                onDone(target)
            } catch (e: Exception) {
                _state.update { it.copy(saveError = e.message) }
                onDone(null)
            }
        }
    }

    fun refreshAttachments(noteId: Int) {
        viewModelScope.launch {
            try {
                val attachments = api?.attachments(noteId).orEmpty()
                _state.update { it.copy(selectedAttachments = attachments) }
            } catch (_: Exception) {
            }
        }
    }

    fun setTheme(theme: AppTheme) {
        store.theme = theme
        _state.update { it.copy(theme = theme) }
    }

    fun clearMessages() {
        _state.update { it.copy(saveError = null, conflictMessage = null, listError = null) }
    }

    fun attachmentUrl(noteId: Int, attachmentId: String): String =
        api?.attachmentUrl(noteId, attachmentId) ?: ""

    fun serverRoot(): String = api?.serverForImages ?: ""
}
