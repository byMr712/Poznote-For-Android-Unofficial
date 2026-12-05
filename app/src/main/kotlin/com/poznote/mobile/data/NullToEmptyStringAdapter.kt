package com.poznote.mobile.data

import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter

/**
 * SQLite columns without a NOT NULL constraint reach the API as JSON null when
 * the row has no value. Gson then writes null into a Kotlin String field
 * without running the constructor default, and the first .split() or
 * .isNotBlank() on it crashes the app. Tags are the common case: a note with
 * no tags can carry `"tags": null` instead of "".
 */
class NullToEmptyStringAdapter : TypeAdapter<String>() {
    override fun write(out: JsonWriter, value: String?) {
        out.value(value ?: "")
    }

    override fun read(input: JsonReader): String = when (input.peek()) {
        JsonToken.NULL -> {
            input.nextNull()
            ""
        }
        else -> input.nextString()
    }
}
