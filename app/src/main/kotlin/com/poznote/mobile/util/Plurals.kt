package com.poznote.mobile.util

import com.poznote.mobile.i18n.I18n

/**
 * Count labels that use the correct Russian plural form and translated words
 * for every other language.
 */
object Plurals {
    fun tasks(count: Int): String = format(
        count,
        one = "задача",
        few = "задачи",
        many = "задач",
        oneKey = "задача",
        manyKey = "задачи",
    )

    fun words(count: Int): String = format(
        count,
        one = "слово",
        few = "слова",
        many = "слов",
        oneKey = "слово",
        manyKey = "слова",
    )

    fun notes(count: Int): String = format(
        count,
        one = "заметка",
        few = "заметки",
        many = "заметок",
        oneKey = "заметка",
        manyKey = "заметки",
    )

    fun links(count: Int): String = format(
        count,
        one = "связь",
        few = "связи",
        many = "связей",
        oneKey = "ссылка",
        manyKey = "ссылки",
    )

    fun tags(count: Int): String = format(
        count,
        one = "тег",
        few = "тега",
        many = "тегов",
        oneKey = "тег",
        manyKey = "теги",
    )

    fun unread(count: Int): String = format(
        count,
        one = "непрочитанное",
        few = "непрочитанных",
        many = "непрочитанных",
        oneKey = "непрочитанное",
        manyKey = "непрочитанных",
    )

    fun entries(count: Int): String = format(
        count,
        one = "запись",
        few = "записи",
        many = "записей",
        oneKey = "запись",
        manyKey = "записи",
    )

    private fun format(
        count: Int,
        one: String,
        few: String,
        many: String,
        oneKey: String,
        manyKey: String,
    ): String {
        if (I18n.currentLanguage == "ru") {
            val word = when {
                count % 10 == 1 && count % 100 != 11 -> one
                count % 10 in 2..4 && count % 100 !in 12..14 -> few
                else -> many
            }
            return "$count $word"
        }
        val word = I18n.translate(if (count == 1) oneKey else manyKey)
        return "$count $word"
    }
}
