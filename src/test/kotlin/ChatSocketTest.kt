package com.chatter

import io.ktor.client.plugins.websocket.*
import io.ktor.server.testing.*
import io.ktor.websocket.*
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class ChatSocketTest {

    private suspend fun DefaultClientWebSocketSession.receiveMessage(): ServerMessage {
        val frame = incoming.receive() as Frame.Text
        return Json.decodeFromString<ServerMessage>(frame.readText())
    }

    @Test
    fun `chat message is broadcast with sender name`() = testApplication {
        application { rootModule() }
        val wsClient = createClient { install(WebSockets) }

        wsClient.webSocket("/chat?name=Sahil") {
            send(Frame.Text("""{"text":"hello"}"""))
            val reply = receiveMessage()

            assertEquals("chat", reply.type)
            assertEquals("Sahil", reply.from)
            assertEquals("hello", reply.text)
        }
    }
}