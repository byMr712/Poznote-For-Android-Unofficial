package com.poznote.mobile.data

import com.google.gson.Gson
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.poznote.mobile.i18n.I18n
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ApiException(val statusCode: Int, message: String, val otpRequired: Boolean = false) : Exception(message)

class ApiClient(
    serverInput: String,
    private val username: String,
    private val password: String,
    var userId: Int? = null,
    private val otp: String? = null,
    private val sharedWorkspace: String? = null,
) {
    val serverRoot: String = normalizeServer(serverInput)
    private val apiBase: String = if (serverRoot.endsWith("/api/v1")) serverRoot else "$serverRoot/api/v1"
    val serverForImages: String = serverRoot.removeSuffix("/api/v1")

    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /** Set while the app is in offline mode so calls fail without waiting for a timeout. */
    @Volatile
    var offline: Boolean = false

    /** Called when a request fails because the server cannot be reached. */
    var onOffline: (() -> Unit)? = null

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val basicAuth: String = android.util.Base64.encodeToString(
        "$username:$password".toByteArray(StandardCharsets.UTF_8),
        android.util.Base64.NO_WRAP,
    )

    private fun requestBuilder(url: HttpUrl): Request.Builder {
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Basic $basicAuth")
            .header("Accept", "application/json")
        userId?.let { builder.header("X-User-ID", it.toString()) }
        sharedWorkspace?.trim()?.takeIf { it.isNotEmpty() }?.let {
            // The server reads the header as raw percent-encoded UTF-8; a "+"
            // from URLEncoder would stay a plus, so put spaces back as %20.
            val encoded = URLEncoder.encode(it, StandardCharsets.UTF_8.name()).replace("+", "%20")
            builder.header("X-Poznote-Shared-Workspace", encoded)
        }
        otp?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.header("X-Poznote-OTP", it) }
        return builder
    }

    private fun HttpUrl.Builder.addQuery(name: String, value: Any?): HttpUrl.Builder {
        if (value != null && value.toString().isNotEmpty()) addQueryParameter(name, value.toString())
        return this
    }

    private fun apiUrl(path: String, query: Map<String, Any?> = emptyMap()): HttpUrl {
        val base = (apiBase + path).toHttpUrlOrNull() ?: throw ApiException(400, "Некорректный адрес сервера")
        val builder = base.newBuilder()
        query.forEach { (key, value) -> builder.addQuery(key, value) }
        return builder.build()
    }

    private fun execute(request: Request): String {
        if (offline) throw ApiException(0, "Нет связи с сервером")
        return try {
            client.newCall(request).execute().use { response ->
                offline = false
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw ApiException(
                        response.code,
                        extractError(body, response.code),
                        otpRequired = response.header("X-Poznote-OTP") != null,
                    )
                }
                body
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            offline = true
            onOffline?.invoke()
            throw ApiException(0, I18n.tr("Нет связи с сервером: {0}", e.message ?: I18n.translate("проверь адрес и сеть")))
        }
    }

    private fun legacyUrl(path: String, query: Map<String, Any?> = emptyMap()): HttpUrl {
        val base = (serverForImages + path).toHttpUrlOrNull() ?: throw ApiException(400, "Некорректный адрес сервера")
        val builder = base.newBuilder()
        query.forEach { (key, value) ->
            if (value != null && value.toString().isNotEmpty()) builder.addQueryParameter(key, value.toString())
        }
        return builder.build()
    }

    private fun downloadToFile(url: HttpUrl, target: File): File {
        if (offline) throw ApiException(0, "Нет связи с сервером")
        val request = requestBuilder(url)
            .header("Accept", "*/*")
            .get()
            .build()
        try {
            client.newCall(request).execute().use { response ->
                offline = false
                if (!response.isSuccessful) {
                    throw ApiException(response.code, extractError(response.body?.string().orEmpty(), response.code))
                }
                target.parentFile?.mkdirs()
                response.body?.byteStream()?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                } ?: throw ApiException(500, "Сервер вернул пустой файл")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            offline = true
            onOffline?.invoke()
            throw ApiException(0, I18n.tr("Нет связи с сервером: {0}", e.message ?: I18n.translate("проверь адрес и сеть")))
        }
        return target
    }

    private fun extractError(body: String, code: Int): String {
        return try {
            val root = JsonParser.parseString(body)
            val raw = if (root.isJsonObject) {
                val obj = root.asJsonObject
                obj.get("error")?.takeIf { !it.isJsonNull }?.asString
                    ?: obj.get("message")?.takeIf { !it.isJsonNull }?.asString
                    ?: obj.get("detail")?.takeIf { !it.isJsonNull }?.asString
            } else {
                null
            }
            localizeApiError(raw, code)
        } catch (_: Exception) {
            localizeApiError(if (body.isBlank()) null else body.take(240), code)
        }
    }

    /**
     * Server errors are returned in the server administrator's language, which
     * is often English even when the app is set to another language. Map the
     * known messages and status codes to the app's current language.
     */
    private fun localizeApiError(raw: String?, code: Int): String {
        val text = raw?.trim().orEmpty()
        val known = when {
            text.equals("Invalid username or password", ignoreCase = true) ||
                text.equals("Invalid credentials", ignoreCase = true) -> "Неверное имя пользователя или API-ключ"
            text.contains("Invalid two-factor code", ignoreCase = true) -> "Неверный код 2FA"
            text.contains("Two-factor authentication is enabled", ignoreCase = true) ||
                text.contains("Two-factor authentication is required", ignoreCase = true) -> "Требуется код 2FA"
            text.contains("App passwords cannot access administrator endpoints", ignoreCase = true) ->
                "App password не имеет доступа к административным разделам"
            text.contains("Too many failed attempts", ignoreCase = true) ||
                text.contains("Too Many Requests", ignoreCase = true) -> "Слишком много попыток. Попробуйте позже."
            else -> null
        }
        if (known != null) return I18n.translate(known)
        return when (code) {
            401 -> defaultError(401)
            403 -> defaultError(403)
            404 -> defaultError(404)
            409 -> defaultError(409)
            413 -> defaultError(413)
            423 -> defaultError(423)
            429 -> I18n.translate("Слишком много попыток. Попробуйте позже.")
            in 500..599 -> defaultError(code)
            else -> if (text.isBlank()) defaultError(code) else text
        }
    }

    private fun defaultError(code: Int): String = when (code) {
        401 -> I18n.translate("Неверное имя пользователя или API-ключ")
        403 -> I18n.translate("Доступ запрещён")
        404 -> I18n.translate("Не найдено на сервере")
        409 -> I18n.translate("Заметка уже изменена на сервере")
        405, 501 -> I18n.translate("Функция недоступна на этом сервере. Возможно, обновите приложение.")
        413 -> I18n.translate("Файл слишком большой")
        423 -> I18n.translate("Заметка заблокирована другим редактором")
        else -> I18n.tr("Ошибка сервера ({0})", code)
    }

    private inline fun <reified T> parse(body: String): T =
        gson.fromJson(body, T::class.java) ?: throw ApiException(500, "Пустой ответ сервера")

    suspend fun login(): UserProfile = withContext(Dispatchers.IO) {
        val request = requestBuilder(apiUrl("/users/me")).get().build()
        val body = execute(request)
        val user = parse<UserProfile>(body)
        if (user.id <= 0) throw ApiException(401, "Сервер не вернул профиль")
        userId = user.id
        user
    }

    suspend fun version(): VersionResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/system/version")).get().build()))
    }

    suspend fun workspaces(): List<Workspace> = withContext(Dispatchers.IO) {
        val result = parse<WorkspacesResponse>(execute(requestBuilder(apiUrl("/workspaces")).get().build()))
        if (!result.success && result.workspaces.isEmpty()) throw ApiException(400, result.error ?: "Не удалось загрузить пространства")
        result.workspaces
    }

    suspend fun createWorkspace(name: String, tags: String = "", color: String? = null): String = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("name", name)
            if (tags.isNotBlank()) addProperty("tags", tags)
            color?.takeIf { it.isNotBlank() }?.let { addProperty("color", it) }
        }
        val response = execute(requestBuilder(apiUrl("/workspaces")).post(body.toString().toRequestBody(jsonType)).build())
        val root = JsonParser.parseString(response).asJsonObject
        root.get("name")?.takeIf { !it.isJsonNull }?.asString ?: name
    }

    suspend fun updateWorkspace(
        name: String,
        newName: String? = null,
        tags: String? = null,
        color: String? = null,
        clearColor: Boolean = false,
    ): String = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            newName?.takeIf { it.isNotBlank() }?.let { addProperty("new_name", it) }
            tags?.let { addProperty("tags", it) }
            if (clearColor) addProperty("color", "") else color?.let { addProperty("color", it) }
        }
        val response = execute(
            requestBuilder(apiUrl("/workspaces/${encode(name)}")).patch(body.toString().toRequestBody(jsonType)).build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        root.get("name")?.takeIf { !it.isJsonNull }?.asString
            ?: root.get("new_name")?.takeIf { !it.isJsonNull }?.asString
            ?: newName
            ?: name
    }

    suspend fun deleteWorkspace(name: String): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/workspaces/${encode(name)}")).delete().build())
        Unit
    }

    suspend fun workspaceShares(name: String): WorkspaceSharesResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/workspaces/${encode(name)}/shares")).get().build()))
    }

    suspend fun setWorkspaceShares(
        name: String,
        allowedUsers: List<Int>,
        readOnlyUsers: List<Int>? = null,
    ): WorkspaceSharesResponse = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            add("allowed_users", gson.toJsonTree(allowedUsers))
            readOnlyUsers?.let { add("read_only_users", gson.toJsonTree(it)) }
        }
        parse(
            execute(
                requestBuilder(apiUrl("/workspaces/${encode(name)}/shares"))
                    .put(body.toString().toRequestBody(jsonType))
                    .build(),
            ),
        )
    }

    suspend fun clearWorkspaceShares(name: String): WorkspaceSharesResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/workspaces/${encode(name)}/shares")).delete().build()))
    }

    suspend fun folders(workspace: String): List<Folder> = withContext(Dispatchers.IO) {
        val result = parse<FoldersResponse>(
            execute(requestBuilder(apiUrl("/folders", mapOf("workspace" to workspace))).get().build())
        )
        if (!result.success && result.folders.isEmpty()) throw ApiException(400, result.error ?: "Не удалось загрузить папки")
        result.folders
    }

    suspend fun folderCounts(workspace: String): Map<String, Int> = withContext(Dispatchers.IO) {
        val body = execute(requestBuilder(apiUrl("/folders/counts", mapOf("workspace" to workspace))).get().build())
        val root = JsonParser.parseString(body).asJsonObject
        val counts = root.getAsJsonObject("counts") ?: return@withContext emptyMap()
        counts.entrySet().associate { (key, value) -> key to runCatching { value.asInt }.getOrDefault(0) }
    }

    suspend fun notesPage(workspace: String, offset: Int = 0, limit: Int = 500, search: String? = null, sort: String = "updated_desc"): NotesPage = withContext(Dispatchers.IO) {
        val searching = !search.isNullOrBlank()
        val path = if (searching) "/notes/search" else "/notes"
        val query = mutableMapOf<String, Any?>("workspace" to workspace)
        if (searching) {
            query["q"] = search
            query["mode"] = "all"
            query["limit"] = limit.coerceAtMost(100)
        } else {
            query["limit"] = limit
            query["offset"] = offset
            query["sort"] = sort
        }
        parse(execute(requestBuilder(apiUrl(path, query)).get().build()))
    }

    suspend fun allNotes(workspace: String, sort: String = "updated_desc"): List<NoteSummary> = withContext(Dispatchers.IO) {
        val result = mutableListOf<NoteSummary>()
        var offset = 0
        var guard = 0
        while (guard++ < 20) {
            val page = notesPage(workspace, offset, 500, sort = sort)
            result += page.notes
            if (!page.hasMore || page.notes.isEmpty()) break
            offset += page.notes.size
        }
        result
    }

    suspend fun searchNotes(workspace: String, query: String): List<NoteSummary> = withContext(Dispatchers.IO) {
        val page = notesPage(workspace, 0, 100, query)
        page.results.ifEmpty { page.notes }
    }

    suspend fun note(id: Int): Note = withContext(Dispatchers.IO) {
        val result = parse<NoteResponse>(execute(requestBuilder(apiUrl("/notes/$id")).get().build()))
        result.note ?: throw ApiException(404, result.error ?: "Заметка не найдена")
    }

    suspend fun createNote(
        heading: String,
        content: String,
        tags: String,
        folderId: Int?,
        workspace: String,
        type: String,
        folderPath: String? = null,
    ): Int = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("heading", heading)
            addProperty("content", content)
            addProperty("tags", tags)
            addProperty("workspace", workspace)
            addProperty("type", type)
            if (folderId != null) addProperty("folder_id", folderId)
            if (!folderPath.isNullOrBlank()) addProperty("folder", folderPath)
        }
        val response = execute(
            requestBuilder(apiUrl("/notes")).post(body.toString().toRequestBody(jsonType)).build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        val direct = root.get("id")?.takeIf { !it.isJsonNull }?.asInt
        val noteId = root.get("note_id")?.takeIf { !it.isJsonNull }?.asInt
        val nested = root.getAsJsonObject("note")?.get("id")?.takeIf { !it.isJsonNull }?.asInt
        direct ?: noteId ?: nested ?: throw ApiException(500, "Сервер не вернул id новой заметки")
    }

    suspend fun updateNote(
        id: Int,
        heading: String?,
        content: String?,
        tags: String?,
        folderId: Int?,
        workspace: String?,
        ifVersion: String?,
    ): UpdateNoteResult = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            heading?.let { addProperty("heading", it) }
            content?.let { addProperty("content", it) }
            tags?.let { addProperty("tags", it) }
            folderId?.let { addProperty("folder_id", it) }
            workspace?.let { addProperty("workspace", it) }
            ifVersion?.let { addProperty("if_version", it) }
        }
        val response = execute(
            requestBuilder(apiUrl("/notes/$id")).patch(body.toString().toRequestBody(jsonType)).build()
        )
        parse<UpdateNoteResult>(response)
    }

    suspend fun deleteNote(id: Int, permanent: Boolean = false): Unit = withContext(Dispatchers.IO) {
        execute(
            requestBuilder(apiUrl("/notes/$id", mapOf("permanent" to if (permanent) "true" else null))).delete().build()
        )
        Unit
    }

    suspend fun restoreNote(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$id/restore")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun userProfiles(): List<DirectoryProfile> = withContext(Dispatchers.IO) {
        val body = execute(requestBuilder(apiUrl("/users/profiles")).get().build())
        val type = object : TypeToken<List<DirectoryProfile>>() {}.type
        gson.fromJson<List<DirectoryProfile>>(body, type).orEmpty()
    }

    suspend fun transferNote(
        id: Int,
        userId: Int?,
        username: String?,
        mode: String,
    ): TransferResult = transfer("notes", id, userId, username, mode)

    suspend fun transferFolder(
        id: Int,
        userId: Int?,
        username: String?,
        mode: String,
    ): TransferResult = transfer("folders", id, userId, username, mode)

    private suspend fun transfer(
        kind: String,
        id: Int,
        userId: Int?,
        username: String?,
        mode: String,
    ): TransferResult = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            if (userId != null) addProperty("user_id", userId) else addProperty("username", username.orEmpty())
            addProperty("mode", mode)
        }
        val response = execute(
            requestBuilder(apiUrl("/$kind/$id/transfer"))
                .post(body.toString().toRequestBody(jsonType))
                .build(),
        )
        gson.fromJson(response, TransferResult::class.java)
    }

    suspend fun toggleFavorite(id: Int): Boolean = withContext(Dispatchers.IO) {
        val body = execute(requestBuilder(apiUrl("/notes/$id/favorite")).post("{}".toRequestBody(jsonType)).build())
        val root = JsonParser.parseString(body).asJsonObject
        root.get("favorite")?.takeIf { !it.isJsonNull }?.asBoolean ?: true
    }

    suspend fun setFavorite(id: Int, favorite: Boolean): Unit = withContext(Dispatchers.IO) {
        // Toggle endpoint only; callers verify the resulting state from the note/list.
        execute(requestBuilder(apiUrl("/notes/$id/favorite")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun duplicateNote(id: Int): Int = withContext(Dispatchers.IO) {
        val response = execute(requestBuilder(apiUrl("/notes/$id/duplicate")).post("{}".toRequestBody(jsonType)).build())
        val root = JsonParser.parseString(response).asJsonObject
        root.get("id")?.takeIf { !it.isJsonNull }?.asInt
            ?: root.get("note_id")?.takeIf { !it.isJsonNull }?.asInt
            ?: root.getAsJsonObject("note")?.get("id")?.takeIf { !it.isJsonNull }?.asInt
            ?: throw ApiException(500, "Сервер не вернул id копии")
    }

    suspend fun setLocked(id: Int, locked: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("locked", locked) }
        execute(requestBuilder(apiUrl("/notes/$id/locked")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun moveNote(id: Int, folderId: Int?): Unit = withContext(Dispatchers.IO) {
        if (folderId == null) {
            execute(requestBuilder(apiUrl("/notes/$id/remove-folder")).post("{}".toRequestBody(jsonType)).build())
        } else {
            val body = JsonObject().apply { addProperty("folder_id", folderId) }
            execute(requestBuilder(apiUrl("/notes/$id/folder")).post(body.toString().toRequestBody(jsonType)).build())
        }
        Unit
    }

    suspend fun archiveNote(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$id/archive")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun tags(workspace: String): List<String> = withContext(Dispatchers.IO) {
        val result = parse<TagsResponse>(
            execute(requestBuilder(apiUrl("/tags", mapOf("workspace" to workspace))).get().build())
        )
        result.tags
    }

    suspend fun renameTag(tag: String, newName: String, workspace: String?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("new_name", newName)
            workspace?.takeIf { it.isNotBlank() }?.let { addProperty("workspace", it) }
        }
        execute(requestBuilder(apiUrl("/tags/${encode(tag)}")).patch(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun deleteTag(tag: String, workspace: String?): Unit = withContext(Dispatchers.IO) {
        val query = if (workspace.isNullOrBlank()) emptyMap() else mapOf("workspace" to workspace)
        execute(requestBuilder(apiUrl("/tags/${encode(tag)}", query)).delete().build())
        Unit
    }

    suspend fun tagColors(): Map<String, String> = withContext(Dispatchers.IO) {
        val raw = settings(listOf("tag_colors"))["tag_colors"].orEmpty()
        if (raw.isBlank()) return@withContext emptyMap()
        runCatching {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(raw, type)
        }.getOrDefault(emptyMap())
    }

    suspend fun saveTagColors(colors: Map<String, String>): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { add("value", gson.toJsonTree(colors)) }
        execute(requestBuilder(apiUrl("/settings/tag_colors")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun createFolder(
        name: String,
        workspace: String,
        parentId: Int? = null,
        isDiary: Boolean = false,
    ): Folder = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("name", name)
            addProperty("workspace", workspace)
            if (parentId != null) addProperty("parent_id", parentId)
            if (isDiary) addProperty("is_diary", true)
        }
        val response = execute(requestBuilder(apiUrl("/folders")).post(body.toString().toRequestBody(jsonType)).build())
        val root = JsonParser.parseString(response).asJsonObject
        val folder = root.getAsJsonObject("folder") ?: root
        gson.fromJson(folder, Folder::class.java) ?: throw ApiException(500, "Сервер не вернул папку")
    }

    suspend fun renameFolder(id: Int, name: String): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("name", name) }
        execute(requestBuilder(apiUrl("/folders/$id")).patch(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun deleteFolder(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/folders/$id")).delete().build())
        Unit
    }

    suspend fun moveFolder(id: Int, parentId: Int?, targetWorkspace: String?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            if (parentId == null) add("parent_id", com.google.gson.JsonNull.INSTANCE) else addProperty("parent_id", parentId)
            targetWorkspace?.takeIf { it.isNotBlank() }?.let { addProperty("target_workspace", it) }
        }
        execute(requestBuilder(apiUrl("/folders/$id/move")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun moveFolderFiles(
        sourceFolderId: Int,
        targetFolderId: Int,
        workspace: String?,
        targetWorkspace: String? = null,
    ): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("source_folder_id", sourceFolderId)
            addProperty("target_folder_id", targetFolderId)
            workspace?.takeIf { it.isNotBlank() }?.let { addProperty("workspace", it) }
            targetWorkspace?.takeIf { it.isNotBlank() }?.let { addProperty("target_workspace", it) }
        }
        execute(requestBuilder(apiUrl("/folders/move-files")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun duplicateFolder(id: Int, workspace: String): Int = withContext(Dispatchers.IO) {
        val response = execute(
            requestBuilder(apiUrl("/folders/$id/duplicate", mapOf("workspace" to workspace)))
                .post("{}".toRequestBody(jsonType))
                .build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        root.get("folder_id")?.takeIf { !it.isJsonNull }?.asInt
            ?: throw ApiException(500, "Сервер не вернул id копии папки")
    }

    suspend fun setFolderColor(id: Int, color: String?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("color", color.orEmpty()) }
        execute(requestBuilder(apiUrl("/folders/$id/color")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setFolderIcon(id: Int, icon: String?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("icon", icon.orEmpty()) }
        execute(requestBuilder(apiUrl("/folders/$id/icon")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setFolderPinned(id: Int, pinned: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("pinned", pinned) }
        execute(requestBuilder(apiUrl("/folders/$id/pinned")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setFolderFavorite(id: Int, favorite: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("favorite", favorite) }
        execute(requestBuilder(apiUrl("/folders/$id/favorite")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun archiveFolder(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/folders/$id/archive")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun emptyFolder(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/folders/$id/empty")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun reorderFolder(folderId: Int, targetFolderId: Int, position: String, workspace: String?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("folder_id", folderId)
            addProperty("target_folder_id", targetFolderId)
            addProperty("position", position)
            workspace?.takeIf { it.isNotBlank() }?.let { addProperty("workspace", it) }
        }
        execute(requestBuilder(apiUrl("/folders/reorder")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setFolderTreeState(states: Map<Int, Boolean?>): Unit = withContext(Dispatchers.IO) {
        if (states.isEmpty()) return@withContext
        val map = JsonObject()
        states.forEach { (id, open) ->
            if (open == null) map.add("$id", com.google.gson.JsonNull.INSTANCE) else map.addProperty("$id", open)
        }
        val body = JsonObject().apply { add("states", map) }
        execute(requestBuilder(apiUrl("/folders/tree-state")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setFolderOffline(id: Int, offline: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("offline", offline) }
        execute(requestBuilder(apiUrl("/folders/$id/offline")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun folderShare(id: Int): ShareState = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/folders/$id/share")).get().build()))
    }

    suspend fun createFolderShare(
        id: Int,
        theme: String,
        indexable: Boolean,
        password: String,
        customToken: String? = null,
    ): ShareState = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("theme", theme)
            addProperty("indexable", indexable)
            if (password.isNotBlank()) addProperty("password", password)
            customToken?.takeIf { it.isNotBlank() }?.let { addProperty("custom_token", it) }
        }
        parse(execute(requestBuilder(apiUrl("/folders/$id/share")).post(body.toString().toRequestBody(jsonType)).build()))
    }

    suspend fun updateFolderShare(
        id: Int,
        indexable: Boolean? = null,
        password: String? = null,
        customToken: String? = null,
        allowedUsers: List<Int>? = null,
        disabled: Boolean? = null,
    ): ShareState = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            indexable?.let { addProperty("indexable", it) }
            password?.let { addProperty("password", it) }
            customToken?.let { addProperty("custom_token", it) }
            disabled?.let { addProperty("disabled", it) }
            allowedUsers?.let { users ->
                val array = com.google.gson.JsonArray()
                users.forEach { array.add(it) }
                add("allowed_users", array)
            }
        }
        parse(execute(requestBuilder(apiUrl("/folders/$id/share")).patch(body.toString().toRequestBody(jsonType)).build()))
    }

    suspend fun revokeFolderShare(id: Int): ShareState = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/folders/$id/share")).delete().build()))
    }

    suspend fun moveAttachment(noteId: Int, attachmentId: String, targetNoteId: Int, workspace: String?): String = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("target_note_id", targetNoteId)
            workspace?.takeIf { it.isNotBlank() }?.let { addProperty("workspace", it) }
        }
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/attachments/$attachmentId/move"))
                .post(body.toString().toRequestBody(jsonType))
                .build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        root.get("attachment_id")?.takeIf { !it.isJsonNull }?.asString
            ?: root.getAsJsonObject("attachment")?.get("id")?.takeIf { !it.isJsonNull }?.asString
            ?: throw ApiException(500, "Сервер не вернул id вложения")
    }

    suspend fun settings(keys: List<String>): Map<String, String> = withContext(Dispatchers.IO) {
        val response = execute(
            requestBuilder(apiUrl("/settings", mapOf("keys" to keys.joinToString(",")))).get().build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        val settings = root.getAsJsonObject("settings") ?: return@withContext emptyMap()
        settings.entrySet().associate { (key, value) ->
            key to if (value.isJsonNull) "" else runCatching { value.asString }.getOrDefault(value.toString())
        }
    }

    suspend fun saveSetting(key: String, value: String): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("value", value) }
        execute(
            requestBuilder(apiUrl("/settings/$key"))
                .put(body.toString().toRequestBody(jsonType))
                .build()
        )
        Unit
    }

    suspend fun noteReminder(noteId: Int): NoteReminder? = withContext(Dispatchers.IO) {
        val response = execute(requestBuilder(apiUrl("/notes/$noteId/reminder")).get().build())
        val root = JsonParser.parseString(response).asJsonObject
        if (root.get("success")?.asBoolean == true) {
            gson.fromJson(root, NoteReminder::class.java)?.takeIf { !it.reminderAt.isNullOrBlank() }
        } else null
    }

    suspend fun setNoteReminder(
        noteId: Int,
        reminderAtIso: String,
        message: String? = null,
        recurrence: String? = null,
        emailEnabled: Boolean = false,
    ): NoteReminder = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("reminder_at", reminderAtIso)
            if (!message.isNullOrBlank()) addProperty("message", message)
            if (!recurrence.isNullOrBlank()) addProperty("recurrence", recurrence)
            if (emailEnabled) addProperty("email_enabled", true)
        }
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/reminder")).post(body.toString().toRequestBody(jsonType)).build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        if (root.get("success")?.asBoolean == false) {
            throw ApiException(400, root.get("error")?.asString ?: "Не удалось поставить напоминание")
        }
        gson.fromJson(root, NoteReminder::class.java) ?: NoteReminder(noteId, reminderAtIso, message = message)
    }

    suspend fun setTaskReminder(
        noteId: Int,
        taskId: String,
        reminderAtIso: String,
        message: String? = null,
        recurrence: String? = null,
        emailEnabled: Boolean = false,
    ): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("task_id", taskId)
            addProperty("reminder_at", reminderAtIso)
            if (!message.isNullOrBlank()) addProperty("message", message)
            if (!recurrence.isNullOrBlank()) addProperty("recurrence", recurrence)
            if (emailEnabled) addProperty("email_enabled", true)
        }
        execute(requestBuilder(apiUrl("/notes/$noteId/task-reminder")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun removeTaskReminder(noteId: Int, taskId: String): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("task_id", taskId) }
        execute(requestBuilder(apiUrl("/notes/$noteId/task-reminder")).delete(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun removeNoteReminder(noteId: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$noteId/reminder")).delete().build())
        Unit
    }

    suspend fun reminders(scope: String = "all", limit: Int = 100): RemindersResponse = withContext(Dispatchers.IO) {
        parse(
            execute(
                requestBuilder(apiUrl("/reminders", mapOf("scope" to scope, "limit" to limit))).get().build()
            )
        )
    }

    suspend fun reminderCount(): ReminderCountResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/reminders/count")).get().build()))
    }

    suspend fun markReminderRead(notificationId: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/reminders/$notificationId/read")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun dismissReminder(notificationId: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/reminders/$notificationId/dismiss")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun dismissAllReminders(): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/reminders/dismiss-all")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun snapshots(noteId: Int): SnapshotsResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/notes/$noteId/snapshots")).get().build()))
    }

    suspend fun snapshot(noteId: Int, snapshotKey: String): SnapshotResponse = withContext(Dispatchers.IO) {
        parse(
            execute(
                requestBuilder(apiUrl("/notes/$noteId/snapshot", mapOf("snapshot_key" to snapshotKey))).get().build()
            )
        )
    }

    suspend fun createSnapshot(noteId: Int): Unit = withContext(Dispatchers.IO) {
        execute(
            requestBuilder(apiUrl("/notes/$noteId/snapshot", mapOf("manual" to "1"))).post("{}".toRequestBody(jsonType)).build()
        )
        Unit
    }

    suspend fun restoreSnapshot(noteId: Int, snapshotKey: String): Unit = withContext(Dispatchers.IO) {
        execute(
            requestBuilder(
                apiUrl("/notes/$noteId/snapshot/restore", mapOf("snapshot_key" to snapshotKey, "meta" to "1")),
            ).post("{}".toRequestBody(jsonType)).build()
        )
        Unit
    }

    suspend fun deleteSnapshot(noteId: Int, snapshotKey: String): Unit = withContext(Dispatchers.IO) {
        execute(
            requestBuilder(apiUrl("/notes/$noteId/snapshot", mapOf("snapshot_key" to snapshotKey))).delete().build()
        )
        Unit
    }

    suspend fun setNoteIcon(noteId: Int, icon: String, iconColor: String?): String? = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("icon", icon)
            addProperty("icon_color", iconColor.orEmpty())
        }
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/icon")).put(body.toString().toRequestBody(jsonType)).build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        root.get("icon")?.takeIf { !it.isJsonNull }?.asString
    }

    suspend fun setNoteColor(noteId: Int, color: String?): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("color", color.orEmpty()) }
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/color")).put(body.toString().toRequestBody(jsonType)).build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        val stored = root.get("color")?.takeIf { !it.isJsonNull }?.asString
        val hex = root.get("color_hex")?.takeIf { !it.isJsonNull }?.asString
        stored to hex
    }

    suspend fun setNotePinned(noteId: Int, pinned: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("pinned", pinned) }
        execute(requestBuilder(apiUrl("/notes/$noteId/pinned")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setNoteContentWidth(noteId: Int, width: Int?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            if (width == null) add("content_width", com.google.gson.JsonNull.INSTANCE) else addProperty("content_width", width)
        }
        execute(requestBuilder(apiUrl("/notes/$noteId/content-width")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setNoteTitleStyle(noteId: Int, color: String?, size: Int?): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            if (color == null) add("title_color", com.google.gson.JsonNull.INSTANCE) else addProperty("title_color", color)
            if (size == null) add("title_size", com.google.gson.JsonNull.INSTANCE) else addProperty("title_size", size)
        }
        execute(requestBuilder(apiUrl("/notes/$noteId/title-style")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun applyTitleSizeToAll(size: Int?): Int = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            if (size == null) add("title_size", com.google.gson.JsonNull.INSTANCE) else addProperty("title_size", size)
        }
        val response = execute(requestBuilder(apiUrl("/notes/title-style")).put(body.toString().toRequestBody(jsonType)).build())
        JsonParser.parseString(response).asJsonObject.get("updated")?.asInt ?: 0
    }

    suspend fun markNoteOpened(noteId: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$noteId/opened")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun setNoteOffline(noteId: Int, offline: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("offline", offline) }
        execute(requestBuilder(apiUrl("/notes/$noteId/offline")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun convertNote(noteId: Int, target: String): Note = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("target", target) }
        execute(requestBuilder(apiUrl("/notes/$noteId/convert")).post(body.toString().toRequestBody(jsonType)).build())
        note(noteId)
    }

    suspend fun templates(workspace: String): List<NoteSummary> = withContext(Dispatchers.IO) {
        val query = if (workspace.isBlank()) emptyMap() else mapOf("workspace" to workspace)
        val response = execute(requestBuilder(apiUrl("/notes/templates", query)).get().build())
        val root = JsonParser.parseString(response).asJsonObject
        val array = root.getAsJsonArray("notes") ?: return@withContext emptyList()
        val type = object : TypeToken<List<NoteSummary>>() {}.type
        gson.fromJson<List<NoteSummary>>(array, type).orEmpty()
    }

    suspend fun setKanbanCompleted(noteId: Int, completed: Boolean): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("completed", completed) }
        execute(requestBuilder(apiUrl("/notes/$noteId/kanban-completed")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun reorderNote(
        noteId: Int,
        targetNoteId: Int,
        position: String,
        workspace: String? = null,
        scope: String = "sidebar",
        visibleOrder: List<Int>? = null,
    ): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("note_id", noteId)
            addProperty("target_note_id", targetNoteId)
            addProperty("position", position)
            workspace?.takeIf { it.isNotBlank() }?.let { addProperty("workspace", it) }
            addProperty("scope", scope)
            if (visibleOrder != null) {
                val array = com.google.gson.JsonArray()
                visibleOrder.forEach { array.add(it) }
                add("visible_order", array)
            }
        }
        execute(requestBuilder(apiUrl("/notes/reorder")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun noteShare(noteId: Int): ShareState = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/notes/$noteId/share")).get().build()))
    }

    suspend fun createNoteShare(
        noteId: Int,
        theme: String,
        indexable: Boolean,
        password: String,
        accessMode: String,
        customToken: String? = null,
    ): ShareState = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("theme", theme)
            addProperty("indexable", indexable)
            addProperty("password", password)
            addProperty("access_mode", accessMode)
            customToken?.takeIf { it.isNotBlank() }?.let { addProperty("custom_token", it) }
        }
        parse(
            execute(
                requestBuilder(apiUrl("/notes/$noteId/share")).post(body.toString().toRequestBody(jsonType)).build()
            )
        )
    }

    suspend fun updateNoteShare(
        noteId: Int,
        indexable: Boolean? = null,
        password: String? = null,
        accessMode: String? = null,
        disabled: Boolean? = null,
        customToken: String? = null,
        allowedUsers: List<Int>? = null,
        setAllowedUsers: Boolean = false,
    ): ShareState = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            indexable?.let { addProperty("indexable", it) }
            password?.let { addProperty("password", it) }
            accessMode?.let { addProperty("access_mode", it) }
            disabled?.let { addProperty("disabled", it) }
            customToken?.let { addProperty("custom_token", it) }
            if (setAllowedUsers) {
                if (allowedUsers.isNullOrEmpty()) {
                    add("allowed_users", JsonNull.INSTANCE)
                } else {
                    add("allowed_users", gson.toJsonTree(allowedUsers))
                }
            }
        }
        parse(
            execute(
                requestBuilder(apiUrl("/notes/$noteId/share")).patch(body.toString().toRequestBody(jsonType)).build()
            )
        )
    }

    suspend fun revokeNoteShare(noteId: Int): ShareState = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/notes/$noteId/share")).delete().build()))
    }

    suspend fun backlinks(noteId: Int, workspace: String?): BacklinksResponse = withContext(Dispatchers.IO) {
        val query = mutableMapOf<String, Any?>("context" to "1")
        if (!workspace.isNullOrBlank()) query["workspace"] = workspace
        parse(execute(requestBuilder(apiUrl("/notes/$noteId/backlinks", query)).get().build()))
    }

    suspend fun graph(workspace: String, limit: Int = 150): GraphResponse = withContext(Dispatchers.IO) {
        parse(
            execute(
                requestBuilder(apiUrl("/graph", mapOf("workspace" to workspace, "limit" to limit))).get().build()
            )
        )
    }

    suspend fun notesByTag(workspace: String, tag: String): List<NoteSummary> = withContext(Dispatchers.IO) {
        val result = mutableListOf<NoteSummary>()
        var offset = 0
        var guard = 0
        while (guard++ < 20) {
            val page: NotesPage = parse(
                execute(
                    requestBuilder(
                        apiUrl(
                            "/notes",
                            mapOf("workspace" to workspace, "tags" to tag, "limit" to 500, "offset" to offset),
                        )
                    ).get().build()
                )
            )
            result += page.notes
            if (!page.hasMore || page.notes.isEmpty()) break
            offset += page.notes.size
        }
        result
    }

    suspend fun mentions(): MentionsResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/mentions", mapOf("include_handled" to "1"))).get().build()))
    }

    suspend fun setMentionHandled(ownerId: Int, noteId: Int, handled: Boolean): MentionHandledResponse =
        withContext(Dispatchers.IO) {
            val builder = requestBuilder(apiUrl("/mentions/$ownerId/$noteId/handled"))
            val request = if (handled) {
                builder.post("{}".toRequestBody(jsonType)).build()
            } else {
                builder.delete().build()
            }
            parse(execute(request))
        }

    suspend fun sharedWithMe(): SharedWithMeResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/shared/with-me")).get().build()))
    }

    suspend fun sharedWithMeNote(token: String): SharedNoteResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/shared/with-me/notes/${encode(token)}")).get().build()))
    }

    suspend fun sharedWithMeFolder(token: String): SharedFolderResponse = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/shared/with-me/folders/${encode(token)}")).get().build()))
    }

    suspend fun sharedWithMeFolderNote(token: String, noteId: Int): SharedNoteResponse = withContext(Dispatchers.IO) {
        parse(
            execute(
                requestBuilder(apiUrl("/shared/with-me/folders/${encode(token)}/notes/$noteId")).get().build(),
            ),
        )
    }

    suspend fun sharedLinks(workspace: String?): SharedLinksResponse = withContext(Dispatchers.IO) {
        val query = if (workspace.isNullOrBlank()) emptyMap() else mapOf("workspace" to workspace)
        parse(execute(requestBuilder(apiUrl("/shared", query)).get().build()))
    }

    suspend fun tasks(workspace: String?): TasksResponse = withContext(Dispatchers.IO) {
        val query = if (workspace.isNullOrBlank()) emptyMap() else mapOf("workspace" to workspace)
        parse(execute(requestBuilder(apiUrl("/tasks", query)).get().build()))
    }

    suspend fun noteTasks(noteId: Int): List<TaskItem> = withContext(Dispatchers.IO) {
        val result = parse<NoteTasksResponse>(
            execute(requestBuilder(apiUrl("/notes/$noteId/tasks")).get().build())
        )
        result.tasks
    }

    suspend fun addTask(
        noteId: Int,
        text: String,
        dueAt: String? = null,
        reminder: Boolean = false,
        reminderEmail: Boolean = false,
        recurrence: String? = null,
        priority: String? = null,
        important: Boolean? = null,
    ): TaskItem = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("text", text)
            dueAt?.takeIf { it.isNotBlank() }?.let { addProperty("due_at", it) }
            if (reminder) addProperty("reminder", true)
            if (reminderEmail) addProperty("reminder_email", true)
            recurrence?.takeIf { it.isNotBlank() }?.let { addProperty("recurrence", it) }
            priority?.let { addProperty("priority", it) }
            important?.let { addProperty("important", it) }
        }
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/tasks")).post(body.toString().toRequestBody(jsonType)).build()
        )
        val result = parse<TaskActionResponse>(response)
        result.task ?: throw ApiException(500, "Сервер не вернул задачу")
    }

    suspend fun updateTask(
        noteId: Int,
        taskId: String,
        completed: Boolean? = null,
        text: String? = null,
        priority: String? = null,
        dueAt: String? = null,
        clearDue: Boolean = false,
        reminder: Boolean? = null,
        reminderEmail: Boolean? = null,
        recurrence: String? = null,
        clearRecurrence: Boolean = false,
    ): TaskItem = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            completed?.let { addProperty("completed", it) }
            text?.let { addProperty("text", it) }
            priority?.let {
                if (it == "none") add("priority", com.google.gson.JsonNull.INSTANCE) else addProperty("priority", it)
            }
            if (clearDue) add("due_at", com.google.gson.JsonNull.INSTANCE) else dueAt?.let { addProperty("due_at", it) }
            reminder?.let { addProperty("reminder", it) }
            reminderEmail?.let { addProperty("reminder_email", it) }
            if (clearRecurrence) add("recurrence", com.google.gson.JsonNull.INSTANCE) else recurrence?.let { addProperty("recurrence", it) }
        }
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/tasks/$taskId")).patch(body.toString().toRequestBody(jsonType)).build()
        )
        parse<TaskActionResponse>(response).task ?: throw ApiException(500, "Сервер не вернул задачу")
    }

    suspend fun addSubtask(noteId: Int, taskId: String, text: String): TaskItem? = withContext(Dispatchers.IO) {
        val body = JsonObject().apply { addProperty("text", text) }
        execute(requestBuilder(apiUrl("/notes/$noteId/tasks/$taskId/subtasks")).post(body.toString().toRequestBody(jsonType)).build())
        noteTasks(noteId).firstOrNull { it.idText == taskId }
    }

    suspend fun updateSubtask(noteId: Int, taskId: String, subtaskId: String, completed: Boolean? = null, text: String? = null): TaskItem? = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            completed?.let { addProperty("completed", it) }
            text?.let { addProperty("text", it) }
        }
        execute(requestBuilder(apiUrl("/notes/$noteId/tasks/$taskId/subtasks/$subtaskId")).patch(body.toString().toRequestBody(jsonType)).build())
        noteTasks(noteId).firstOrNull { it.idText == taskId }
    }

    suspend fun deleteSubtask(noteId: Int, taskId: String, subtaskId: String): TaskItem? = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$noteId/tasks/$taskId/subtasks/$subtaskId")).delete().build())
        noteTasks(noteId).firstOrNull { it.idText == taskId }
    }

    suspend fun deleteTask(noteId: Int, taskId: String): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$noteId/tasks/$taskId")).delete().build())
        Unit
    }

    suspend fun attachments(noteId: Int): List<Attachment> = withContext(Dispatchers.IO) {
        val result = parse<AttachmentListResponse>(
            execute(requestBuilder(apiUrl("/notes/$noteId/attachments")).get().build())
        )
        result.attachments
    }

    suspend fun uploadAttachment(noteId: Int, file: File, mime: String): String = withContext(Dispatchers.IO) {
        val media = (mime.ifBlank { "application/octet-stream" }).toMediaType()
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody(media))
            .build()
        val response = execute(
            requestBuilder(apiUrl("/notes/$noteId/attachments")).post(body).build()
        )
        val result = parse<UploadAttachmentResponse>(response)
        result.attachmentId ?: throw ApiException(500, result.message ?: "Не удалось загрузить файл")
    }

    suspend fun deleteAttachment(noteId: Int, attachmentId: String): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/notes/$noteId/attachments/$attachmentId")).delete().build())
        Unit
    }

    fun attachmentUrl(noteId: Int, attachmentId: String): String =
        "$serverForImages/api/v1/notes/$noteId/attachments/$attachmentId"

    suspend fun downloadAttachment(noteId: Int, attachmentId: String, target: File): File = withContext(Dispatchers.IO) {
        val request = requestBuilder(apiUrl("/notes/$noteId/attachments/$attachmentId")).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw ApiException(response.code, defaultError(response.code))
            target.parentFile?.mkdirs()
            response.body?.byteStream()?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: throw ApiException(500, "Пустой файл")
        }
        target
    }

    suspend fun trash(workspace: String?): List<TrashNote> = withContext(Dispatchers.IO) {
        val query = if (workspace.isNullOrBlank()) emptyMap() else mapOf("workspace" to workspace)
        parse<TrashResponse>(execute(requestBuilder(apiUrl("/trash", query)).get().build())).notes
    }

    suspend fun emptyTrash(workspace: String?): Unit = withContext(Dispatchers.IO) {
        val query = if (workspace.isNullOrBlank()) emptyMap() else mapOf("workspace" to workspace)
        execute(requestBuilder(apiUrl("/trash", query)).delete().build())
        Unit
    }

    suspend fun deleteTrashNote(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/trash/$id")).delete().build())
        Unit
    }

    suspend fun shareNote(id: Int): ShareResult = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/notes/$id/share")).post("{}".toRequestBody(jsonType)).build()))
    }

    suspend fun createShareLink(id: Int): ShareResult = withContext(Dispatchers.IO) {
        parse(execute(requestBuilder(apiUrl("/notes/$id/share")).post("{}".toRequestBody(jsonType)).build()))
    }

    suspend fun backups(): List<BackupFile> = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(execute(requestBuilder(apiUrl("/backups")).get().build())).asJsonObject
        if (root.get("success")?.asBoolean == false) {
            throw ApiException(400, root.get("error")?.asString ?: "Не удалось загрузить резервные копии")
        }
        val array = root.getAsJsonArray("backups") ?: return@withContext emptyList()
        val type = object : TypeToken<List<BackupFile>>() {}.type
        gson.fromJson<List<BackupFile>>(array, type).orEmpty()
    }

    suspend fun createBackup(): String = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(
            execute(requestBuilder(apiUrl("/backups")).post("{}".toRequestBody(jsonType)).build())
        ).asJsonObject
        if (root.get("success")?.asBoolean == false) {
            throw ApiException(400, root.get("error")?.asString ?: "Не удалось создать резервную копию")
        }
        root.get("backup_file")?.takeIf { !it.isJsonNull }?.asString
            ?: throw ApiException(500, "Сервер не вернул имя резервной копии")
    }

    suspend fun restoreBackup(filename: String): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/backups/${encode(filename)}/restore")).post("{}".toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun deleteBackup(filename: String): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/backups/${encode(filename)}")).delete().build())
        Unit
    }

    suspend fun downloadBackup(filename: String, target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(apiUrl("/backups/${encode(filename)}"), target)
    }

    suspend fun uploadBackup(file: File): String = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", file.name, file.asRequestBody("application/zip".toMediaType()))
            .build()
        val response = execute(requestBuilder(apiUrl("/backups/upload")).post(body).build())
        val root = JsonParser.parseString(response).asJsonObject
        root.get("filename")?.takeIf { !it.isJsonNull }?.asString
            ?: throw ApiException(500, "Сервер не вернул имя загруженной копии")
    }

    suspend fun exportNoteToFile(noteId: Int, format: String, target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(
            legacyUrl(
                "/api_export_note.php",
                mapOf("id" to noteId, "format" to format, "disposition" to "attachment"),
            ),
            target,
        )
    }

    suspend fun exportFolderToFile(folderId: Int, workspace: String?, target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(
            legacyUrl("/api_export_folder.php", mapOf("folder_id" to folderId, "workspace" to workspace)),
            target,
        )
    }

    suspend fun exportAllNotesToFile(workspace: String?, target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(legacyUrl("/api_export_entries.php", mapOf("workspace" to workspace)), target)
    }

    suspend fun exportStructuredToFile(workspace: String?, target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(legacyUrl("/api_export_structured.php", mapOf("workspace" to workspace)), target)
    }

    suspend fun exportAttachmentsToFile(target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(legacyUrl("/api_export_attachments.php"), target)
    }

    suspend fun downloadNoteHtml(noteId: Int, target: File): File = withContext(Dispatchers.IO) {
        downloadToFile(legacyUrl("/api_download_note.php", mapOf("id" to noteId)), target)
    }

    suspend fun gitStatus(): GitSyncStatus = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(execute(requestBuilder(apiUrl("/git-sync/status")).get().build())).asJsonObject
        val config = root.getAsJsonObject("config")
        val lastSync = root.get("lastSync")?.let { element ->
            when {
                element.isJsonNull -> null
                element.isJsonPrimitive -> element.asString
                else -> element.toString()
            }
        }
        GitSyncStatus(
            success = root.get("success")?.asBoolean ?: true,
            enabled = root.get("enabled")?.asBoolean ?: false,
            provider = config?.get("provider")?.takeIf { !it.isJsonNull }?.asString,
            repo = config?.get("repo")?.takeIf { !it.isJsonNull }?.asString,
            branch = config?.get("branch")?.takeIf { !it.isJsonNull }?.asString,
            lastSync = lastSync,
            message = root.get("message")?.takeIf { !it.isJsonNull }?.asString,
            error = root.get("error")?.takeIf { !it.isJsonNull }?.asString,
        )
    }

    suspend fun gitTest(): String = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(
            execute(requestBuilder(apiUrl("/git-sync/test")).post("{}".toRequestBody(jsonType)).build())
        ).asJsonObject
        root.get("message")?.takeIf { !it.isJsonNull }?.asString
            ?: if (root.get("success")?.asBoolean == true) "Соединение работает" else "Проверка не удалась"
    }

    suspend fun gitPush(): String = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(
            execute(requestBuilder(apiUrl("/git-sync/push")).post("{\"async\":false}".toRequestBody(jsonType)).build())
        ).asJsonObject
        root.get("message")?.takeIf { !it.isJsonNull }?.asString ?: "Push завершён"
    }

    suspend fun gitPull(): String = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(
            execute(requestBuilder(apiUrl("/git-sync/pull")).post("{\"async\":false}".toRequestBody(jsonType)).build())
        ).asJsonObject
        root.get("message")?.takeIf { !it.isJsonNull }?.asString ?: "Pull завершён"
    }

    suspend fun gitProgress(): String = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(execute(requestBuilder(apiUrl("/git-sync/progress")).get().build())).asJsonObject
        val progress = root.get("progress")
        when {
            progress == null || progress.isJsonNull -> ""
            progress.isJsonPrimitive -> progress.asString
            else -> progress.toString()
        }
    }

    suspend fun saveGitConfig(
        provider: String,
        repo: String,
        token: String,
        branch: String,
        authorName: String,
        authorEmail: String,
    ): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("provider", provider)
            addProperty("repo", repo)
            addProperty("token", token)
            addProperty("branch", branch.ifBlank { "main" })
            if (authorName.isNotBlank()) addProperty("author_name", authorName)
            if (authorEmail.isNotBlank()) addProperty("author_email", authorEmail)
        }
        execute(requestBuilder(apiUrl("/git-sync/config")).put(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun updateProfile(username: String?, firstName: String?, lastName: String?): UserProfile = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            username?.let { addProperty("username", it) }
            firstName?.let { addProperty("first_name", it) }
            lastName?.let { addProperty("last_name", it) }
        }
        val root = JsonParser.parseString(
            execute(requestBuilder(apiUrl("/users/me")).patch(body.toString().toRequestBody(jsonType)).build())
        ).asJsonObject
        gson.fromJson(root, UserProfile::class.java) ?: throw ApiException(500, "Сервер не вернул профиль")
    }

    suspend fun hasCustomPassword(): Boolean = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(execute(requestBuilder(apiUrl("/users/me/password-status")).get().build())).asJsonObject
        root.get("has_custom_password")?.asBoolean ?: false
    }

    suspend fun changePassword(current: String, newPassword: String, confirm: String): Unit = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("current_password", current)
            addProperty("new_password", newPassword)
            addProperty("confirm_password", confirm)
        }
        execute(requestBuilder(apiUrl("/users/me/password")).post(body.toString().toRequestBody(jsonType)).build())
        Unit
    }

    suspend fun appPasswords(): List<AppPasswordEntry> = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(execute(requestBuilder(apiUrl("/users/me/app-passwords")).get().build())).asJsonObject
        val array = root.getAsJsonArray("app_passwords") ?: return@withContext emptyList()
        val type = object : TypeToken<List<AppPasswordEntry>>() {}.type
        gson.fromJson<List<AppPasswordEntry>>(array, type).orEmpty()
    }

    suspend fun createAppPassword(label: String, expiresInDays: Int? = null): CreatedAppPassword = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("label", label)
            expiresInDays?.let { addProperty("expires_in_days", it) }
        }
        parse(execute(requestBuilder(apiUrl("/users/me/app-passwords")).post(body.toString().toRequestBody(jsonType)).build()))
    }

    suspend fun revokeAppPassword(id: Int): Unit = withContext(Dispatchers.IO) {
        execute(requestBuilder(apiUrl("/users/me/app-passwords/$id")).delete().build())
        Unit
    }

    suspend fun offlineOverview(workspace: String): Pair<Set<Int>, Set<Int>> = withContext(Dispatchers.IO) {
        val response = execute(
            requestBuilder(apiUrl("/offline/list", mapOf("workspace" to workspace))).get().build()
        )
        val root = JsonParser.parseString(response).asJsonObject
        val noteIds = root.getAsJsonArray("notes")?.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.asJsonObject?.get("note_id")?.takeIf { !it.isJsonNull }?.asInt
        }?.toSet().orEmpty()
        val folderIds = root.getAsJsonArray("folders")?.mapNotNull { element ->
            element.takeIf { it.isJsonObject }?.asJsonObject?.get("folder_id")?.takeIf { !it.isJsonNull }?.asInt
        }?.toSet().orEmpty()
        noteIds to folderIds
    }

    suspend fun latestUpdate(): String = withContext(Dispatchers.IO) {
        val root = JsonParser.parseString(execute(requestBuilder(apiUrl("/system/updates")).get().build())).asJsonObject
        val success = root.get("success")?.takeIf { !it.isJsonNull }?.asBoolean != false
        val error = root.get("error")?.takeIf { !it.isJsonNull }?.asString
        if (!success) {
            throw ApiException(400, error ?: I18n.translate("Не удалось проверить обновления"))
        }
        val current = root.get("current_version")?.takeIf { !it.isJsonNull }?.asString
        val remote = root.get("remote_version")?.takeIf { !it.isJsonNull }?.asString
        val available = root.get("has_updates")?.asBoolean == true
        when {
            remote.isNullOrBlank() -> I18n.translate("Сервер не сообщил последнюю версию")
            available -> I18n.tr("Доступно обновление {0}", remote) +
                (current?.takeIf { it.isNotBlank() }?.let { I18n.tr(" (сейчас {0})", it) } ?: "")
            else -> I18n.tr("Установлена последняя версия ({0})", current ?: remote)
        }
    }

    companion object {
        fun normalizeServer(input: String): String {
            var value = input.trim()
            if (value.isEmpty()) throw ApiException(400, "Укажи адрес сервера")
            if (!value.startsWith("http://", true) && !value.startsWith("https://", true)) {
                value = "http://$value"
            }
            value = value.trimEnd('/')
            if (value.toHttpUrlOrNull() == null) throw ApiException(400, "Некорректный адрес сервера")
            return value
        }

        fun encode(value: String): String =
            URLEncoder.encode(value, "UTF-8").replace("+", "%20")
    }
}
