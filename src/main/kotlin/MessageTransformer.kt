package com.chatter

import kotlinx.serialization.json.Json

// Converts messages between Kotlin objects and JSON text.
object MessageTransformer {

    private val json = Json { ignoreUnknownKeys = true }

    fun serialize(message: ServerMessage): String =
        json.encodeToString(message)

    fun deserialize(text: String): ClientMessage? =
        runCatching { json.decodeFromString<ClientMessage>(text) }.getOrNull()
}