package com.chatter

import kotlinx.serialization.Serializable

@Serializable
data class ClientMessage(
    val text: String
)

@Serializable
data class ServerMessage(
    val type: String,   // type of message
    val from: String,   // who sent it
    val text: String,
    val time: Long      // when the server received it
)

