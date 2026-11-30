package com.bymr712.poznote.util

import com.bymr712.poznote.data.DiarySettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DiaryDates {
    private val ymd = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val dmySlash = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val mdySlash = DateTimeFormatter.ofPattern("MM/dd/yyyy")
    private val dmyDot = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val ymdSlash = DateTimeFormatter.ofPattern("yyyy/MM/dd")

    private val parseFormatters = listOf(
        ymd, dmySlash, mdySlash, dmyDot, ymdSlash,
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru")),
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("ru")),
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale("ru")),
        DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH),
    )

    fun titleFor(date: LocalDate, settings: DiarySettings): String = when (settings.dateFormat) {
        "dmy_slash" -> date.format(dmySlash)
        "mdy_slash" -> date.format(mdySlash)
        "dmy_dot" -> date.format(dmyDot)
        "ymd_slash" -> date.format(ymdSlash)
        "long" -> date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", languageLocale(settings.language)))
        else -> date.format(ymd)
    }

    fun parseTitle(title: String): LocalDate? {
        val clean = title.trim()
        if (clean.isEmpty()) return null
        for (formatter in parseFormatters) {
            runCatching { return LocalDate.parse(clean, formatter) }
        }
        return null
    }

    fun displayDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru")))

    fun displayDateShort(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

    fun serverDate(value: String?): LocalDate? {
        val raw = value?.trim()?.takeIf { it.length >= 10 } ?: return null
        return runCatching { LocalDate.parse(raw.take(10), ymd) }.getOrNull()
    }

    fun toIsoUtc(epochMillis: Long): String = Instant.ofEpochMilli(epochMillis).toString()

    fun parseReminderMillis(value: String?): Long? {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching { Instant.parse(raw).toEpochMilli() }
            .recoverCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }
            .recoverCatching {
                LocalDateTime.parse(raw.replace(' ', 'T'), DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
                    .toInstant(ZoneOffset.UTC).toEpochMilli()
            }
            .getOrNull()
    }

    fun formatReminderTime(value: String?): String {
        val millis = parseReminderMillis(value) ?: return value ?: ""
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
    }

    fun formatReminderTime(millis: Long): String =
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))

    fun entryFolderPath(rootName: String, date: LocalDate): String =
        "$rootName/${date.year}/${"%02d".format(date.monthValue)}"

    fun languageLocale(language: String): Locale = when (language.lowercase().substringBefore('-')) {
        "ru" -> Locale("ru")
        "uk" -> Locale("uk")
        "de" -> Locale.GERMAN
        "fr" -> Locale.FRENCH
        "es" -> Locale.forLanguageTag("es")
        "pt" -> Locale.forLanguageTag("pt")
        "it" -> Locale.ITALIAN
        else -> Locale.ENGLISH
    }
}
