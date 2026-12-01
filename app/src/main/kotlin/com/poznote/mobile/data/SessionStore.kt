package com.poznote.mobile.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.poznote.mobile.ui.theme.AppTheme
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecretCrypto {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "poznote.session.key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val bytes = cipher.iv + encrypted
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decrypt(value: String): String? = runCatching {
        val bytes = Base64.decode(value, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val encrypted = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrNull()
}

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("poznote.session", Context.MODE_PRIVATE)

    fun save(session: Session) {
        prefs.edit()
            .putString("server", session.server)
            .putString("username", session.username)
            .putInt("user_id", session.userId)
            .putString("secret", SecretCrypto.encrypt(session.password))
            .putString("last_server", session.server)
            .putString("last_username", session.username)
            .apply()
    }

    fun load(): Session? {
        val server = prefs.getString("server", null) ?: return null
        val username = prefs.getString("username", null) ?: return null
        val encrypted = prefs.getString("secret", null) ?: return null
        val password = SecretCrypto.decrypt(encrypted) ?: return null
        val userId = prefs.getInt("user_id", 0)
        if (userId <= 0) return null
        return Session(server, username, password, userId)
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    var theme: AppTheme
        get() = AppTheme.fromName(prefs.getString("theme", null))
        set(value) = prefs.edit().putString("theme", value.name).apply()

    var dayTheme: AppTheme
        get() = AppTheme.concreteFromName(prefs.getString("day_theme", null), AppTheme.LIGHT)
        set(value) = prefs.edit().putString("day_theme", value.name).apply()

    var nightTheme: AppTheme
        get() = AppTheme.concreteFromName(prefs.getString("night_theme", null), AppTheme.DARK)
        set(value) = prefs.edit().putString("night_theme", value.name).apply()

    var serverTheme: AppTheme
        get() = AppTheme.entries.firstOrNull {
            it != AppTheme.SERVER && it.name.equals(prefs.getString("server_theme", null), ignoreCase = true)
        } ?: AppTheme.SEPIA
        set(value) = prefs.edit().putString("server_theme", value.name).apply()

    var noteSort: String
        get() = prefs.getString("note_sort", null) ?: "updated_desc"
        set(value) = prefs.edit().putString("note_sort", value).apply()

    var languageMode: String
        get() = prefs.getString("language_mode", null) ?: "auto"
        set(value) = prefs.edit().putString("language_mode", value).apply()

    var manualLanguage: String?
        get() = prefs.getString("manual_language", null)
        set(value) = prefs.edit().putString("manual_language", value).apply()

    var serverLanguage: String?
        get() = prefs.getString("server_language", null)
        set(value) = prefs.edit().putString("server_language", value).apply()

    var lastServer: String?
        get() = prefs.getString("last_server", null)
        set(value) = prefs.edit().putString("last_server", value).apply()

    var lastUsername: String?
        get() = prefs.getString("last_username", null)
        set(value) = prefs.edit().putString("last_username", value).apply()

    var kanbanCompleted: Set<Int>
        get() = prefs.getStringSet("kanban_completed", emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        set(value) = prefs.edit()
            .putStringSet("kanban_completed", value.map { it.toString() }.toSet())
            .apply()

    var pinnedFolders: Set<Int>
        get() = prefs.getStringSet("pinned_folders", emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        set(value) = prefs.edit()
            .putStringSet("pinned_folders", value.map { it.toString() }.toSet())
            .apply()

    var favoriteFolders: Set<Int>
        get() = prefs.getStringSet("favorite_folders", emptySet())
            .orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .toSet()
        set(value) = prefs.edit()
            .putStringSet("favorite_folders", value.map { it.toString() }.toSet())
            .apply()

    var lastWorkspace: String?
        get() = prefs.getString("workspace", null)
        set(value) = prefs.edit().putString("workspace", value).apply()

    var localMode: Boolean
        get() = prefs.getBoolean("local_mode", false)
        set(value) = prefs.edit().putBoolean("local_mode", value).apply()
}
