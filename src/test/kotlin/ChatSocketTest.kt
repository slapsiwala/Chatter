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
            receiveMessage()
            send(Frame.Text("""{"text":"hello"}"""))
            val reply = receiveMessage()

            assertEquals("chat", reply.type)
            assertEquals("Sahil", reply.from)
            assertEquals("hello", reply.text)
        }

        @Test
        fun `user joining sends a system notice`() = testApplication {
            application { rootModule() }
            val client = createClient { install(WebSockets) }

            client.webSocket("/chat?name=Sahil") {
                val notice = receiveMessage()
                assertEquals("system", notice.type)
                assertEquals("Sahil joined the chat", notice.text)
            }
        }
    }
}