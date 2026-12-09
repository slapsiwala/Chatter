package com.chatter

import kotlinx.serialization.Serializable

// Represents a message sent from the client to the server.
@Serializable
data class ClientMessage(
    val text: String
)

// Represents a message sent from the server to the client.
@Serializable
data class ServerMessage(
    val type: String,   // type of message
    val from: String,   // who sent it
    val text: String,
    val time: Long      // when the server received it
)

