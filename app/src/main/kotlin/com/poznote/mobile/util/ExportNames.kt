package com.poznote.mobile.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** File names for exported ZIP archives: Base-DDMMYYYY-HHMMSS.zip */
object ExportNames {
    private val stampFormat = SimpleDateFormat("ddMMyyyy-HHmmss", Locale.US)

    fun stamp(): String = stampFormat.format(Date())

    fun archive(base: String): String {
        val clean = base
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .trimEnd('.')
            .ifBlank { "PozNote" }
        val withoutZip = clean.removeSuffix(".zip")
        return "$withoutZip-${stamp()}.zip"
    }
}
