package com.poznote.mobile.data

import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter

/**
 * Some server endpoints return booleans from SQL expressions as 0/1 numbers
 * (for example `hasPassword` in the shared links list). Gson refuses to map a
 * NUMBER onto a Boolean, so these fields use this adapter instead.
 */
class FlexibleBooleanAdapter : TypeAdapter<Boolean>() {
    override fun write(out: JsonWriter, value: Boolean?) {
        out.value(value ?: false)
    }

    override fun read(input: JsonReader): Boolean = when (input.peek()) {
        JsonToken.BOOLEAN -> input.nextBoolean()
        JsonToken.NUMBER -> input.nextDouble() != 0.0
        JsonToken.STRING -> input.nextString().let { it == "1" || it.equals("true", ignoreCase = true) }
        JsonToken.NULL -> {
            input.nextNull()
            false
        }
        else -> {
            input.skipValue()
            false
        }
    }
}
