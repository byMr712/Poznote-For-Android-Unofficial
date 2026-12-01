package com.poznote.mobile.data

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.subtle.XChaCha20Poly1305
import java.security.SecureRandom

/**
 * Device-bound encryption for local cache and draft files. The 32-byte
 * XChaCha20-Poly1305 key is generated once and wrapped by the Android Keystore
 * key in [SecretCrypto]; the raw key never touches disk.
 */
object LocalCrypto {
    const val PREFIX = "enc:v1:"

    private const val SECURITY_PREFS = "poznote.local.security"
    private const val SESSION_PREFS = "poznote.session"
    private const val KEY_ENTRY = "data_key"
    private const val KEY_LOST = "key_lost"
    private const val ENCRYPT_CACHE = "encrypt_local_cache"

    @Volatile
    private var cachedKey: ByteArray? = null

    private fun security(context: Context) =
        context.applicationContext.getSharedPreferences(SECURITY_PREFS, Context.MODE_PRIVATE)

    private fun session(context: Context) =
        context.applicationContext.getSharedPreferences(SESSION_PREFS, Context.MODE_PRIVATE)

    fun enabled(context: Context): Boolean =
        session(context).getBoolean(ENCRYPT_CACHE, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        session(context).edit().putBoolean(ENCRYPT_CACHE, enabled).apply()
    }

    fun consumeKeyLost(context: Context): Boolean {
        val prefs = security(context)
        val lost = prefs.getBoolean(KEY_LOST, false)
        if (lost) prefs.edit().putBoolean(KEY_LOST, false).apply()
        return lost
    }

    @Synchronized
    private fun key(context: Context): ByteArray? {
        cachedKey?.let { return it }
        return runCatching {
            val prefs = security(context)
            val stored = prefs.getString(KEY_ENTRY, null)
            if (stored != null) {
                val decoded = SecretCrypto.decrypt(stored)
                if (decoded != null) {
                    val bytes = Base64.decode(decoded, Base64.NO_WRAP)
                    if (bytes.size == 32) {
                        cachedKey = bytes
                        return@runCatching bytes
                    }
                }
                prefs.edit().putBoolean(KEY_LOST, true).apply()
            }
            val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            prefs.edit()
                .putString(KEY_ENTRY, SecretCrypto.encrypt(Base64.encodeToString(bytes, Base64.NO_WRAP)))
                .apply()
            bytes.also { cachedKey = it }
        }.getOrNull()
    }

    fun encode(context: Context, plaintext: String): String {
        if (!enabled(context)) return plaintext
        if (plaintext.startsWith(PREFIX)) return plaintext
        val key = key(context) ?: return plaintext
        return runCatching {
            val encrypted = XChaCha20Poly1305(key)
                .encrypt(plaintext.toByteArray(Charsets.UTF_8), ByteArray(0))
            PREFIX + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        }.getOrDefault(plaintext)
    }

    fun decode(context: Context, stored: String): String? {
        if (!stored.startsWith(PREFIX)) return stored
        val key = key(context) ?: return null
        return runCatching {
            val bytes = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
            String(
                XChaCha20Poly1305(key).decrypt(bytes, ByteArray(0)),
                Charsets.UTF_8,
            )
        }.getOrNull()
    }
}
