package com.poznote.mobile.data

import com.google.gson.JsonParser
import com.poznote.mobile.BuildConfig
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class AppRelease(
    val version: String,
    val tag: String,
    val name: String?,
    val notes: String?,
    val pageUrl: String,
    val apkUrl: String?,
)

object AppUpdateChecker {
    private const val RELEASES_URL =
        "https://api.github.com/repos/byMr712/Poznote-Mobile/releases/latest"
    private const val SERVER_RELEASES_URL =
        "https://api.github.com/repos/timothepoznanski/Poznote/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun latest(): AppRelease? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "PozNote-Mobile/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (response.code == 404) {
                return@withContext null
            }
            if (!response.isSuccessful) {
                throw IOException("GitHub returned HTTP ${response.code}")
            }
            val root = JsonParser.parseString(body).asJsonObject
            val name = root.get("name")?.takeIf { !it.isJsonNull }?.asString
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val tag = root.get("tag_name")?.takeIf { !it.isJsonNull }?.asString
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val version = versionFrom(name) ?: versionFrom(tag)
                ?: throw IOException("GitHub release has no version")
            val pageUrl = root.get("html_url")?.takeIf { !it.isJsonNull }?.asString
                ?.takeIf { it.isNotBlank() }
                ?: "https://github.com/byMr712/Poznote-Mobile/releases/latest"
            val apkUrl = root.get("assets")
                ?.takeIf { it.isJsonArray }
                ?.asJsonArray
                ?.mapNotNull { element ->
                    element.takeIf { it.isJsonObject }
                        ?.asJsonObject
                        ?.let { asset ->
                            asset.get("name")?.takeIf { !it.isJsonNull }?.asString to
                                asset.get("browser_download_url")?.takeIf { !it.isJsonNull }?.asString
                        }
                }
                ?.firstOrNull { (name, url) ->
                    !url.isNullOrBlank() && name?.endsWith(".apk", ignoreCase = true) == true
                }
                ?.second
            AppRelease(
                version = version,
                tag = tag ?: version,
                name = name,
                notes = root.get("body")?.takeIf { !it.isJsonNull }?.asString,
                pageUrl = pageUrl,
                apkUrl = apkUrl,
            )
        }
    }

    internal fun versionFrom(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val tagged = Regex("""(?i)\bv(\d+(?:\.\d+){0,3})\b""")
            .find(text)
            ?.groupValues
            ?.get(1)
        if (tagged != null) return tagged
        return Regex("""\b(\d+(?:\.\d+){1,3})\b""")
            .find(text)
            ?.groupValues
            ?.get(1)
    }

    /**
     * Reads the version of the latest release of the original Poznote server
     * from GitHub. The check is silent: any failure simply means "unknown".
     */
    suspend fun latestServerVersion(): String? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(SERVER_RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "PozNote-Mobile/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (response.code == 404) {
                return@withContext null
            }
            if (!response.isSuccessful) {
                throw IOException("GitHub returned HTTP ${response.code}")
            }
            versionFromReleaseBody(body)
        }
    }

    internal fun versionFromReleaseBody(body: String): String? = runCatching {
        val root = JsonParser.parseString(body).asJsonObject
        val name = root.get("name")?.takeIf { !it.isJsonNull }?.asString
        val tag = root.get("tag_name")?.takeIf { !it.isJsonNull }?.asString
        versionFrom(name) ?: versionFrom(tag)
    }.getOrNull()

    fun isNewer(candidate: String, current: String): Boolean {
        val candidateParts = numbers(candidate)
        val currentParts = numbers(current)
        if (candidateParts.isEmpty() || currentParts.isEmpty()) return false
        val size = maxOf(candidateParts.size, currentParts.size)
        for (index in 0 until size) {
            val left = candidateParts.getOrElse(index) { 0 }
            val right = currentParts.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    suspend fun download(
        release: AppRelease,
        target: File,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val url = release.apkUrl ?: throw IOException("Release has no APK")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "PozNote-Mobile/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub returned HTTP ${response.code}")
            }
            val body = response.body ?: throw IOException("Empty response")
            val length = body.contentLength()
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, target.name + ".part")
            body.byteStream().use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    var lastPercent = -1
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        total += read
                        if (length > 0) {
                            val percent = ((total * 100) / length).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent / 100f)
                            }
                        }
                    }
                }
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            onProgress(1f)
            target
        }
    }

    private fun numbers(value: String): List<Int> =
        Regex("\\d+")
            .findAll(value)
            .mapNotNull { it.value.toIntOrNull() }
            .toList()
}
