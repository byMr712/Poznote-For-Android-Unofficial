package com.poznote.mobile.util

/**
 * Names of the folders Poznote creates when another account transfers a note
 * or a folder. The server uses the recipient's language, so match every name
 * the web interface can produce.
 */
object ReceivedTransfers {
    private val prefixes = listOf(
        "Received from ",
        "Получено от ",
        "Rebut de ",
        "Erhalten von ",
        "Recibido de ",
        "Reçu de ",
        "Ontvangen van ",
        "Recebido de ",
        "来自 ",
    )

    private val suffixes = listOf(
        " から受信",
        "에게서 받음",
    )

    fun isFolder(folder: String?): Boolean {
        val name = folder?.trim().orEmpty()
        if (name.isEmpty()) return false
        return prefixes.any { name.startsWith(it, ignoreCase = true) } ||
            suffixes.any { name.endsWith(it, ignoreCase = true) }
    }
}
