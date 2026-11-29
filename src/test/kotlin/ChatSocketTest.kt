package com.chatter

import io.ktor.client.plugins.websocket.*
import io.ktor.server.testing.*
import io.ktor.websocket.*
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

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

    @Test
    fun `chat message is broadcast to all connected users`() = testApplication {
        application { rootModule() }
        val wsClient = createClient { install(WebSockets) }

        wsClient.webSocket("/chat?name=Sahil") {
            val sahil = this
            assertEquals("Sahil joined the chat", sahil.receiveMessage().text)

            // connect a second user
            wsClient.webSocket("/chat?name=John") {
                val john = this

                assertEquals("John joined the chat", john.receiveMessage().text)
                assertEquals("John joined the chat", sahil.receiveMessage().text)

                sahil.send(Frame.Text("""{"text":"hi everyone"}"""))
            }
        }
    }

    @Test
    fun `blank messages are ignored`() = testApplication {
        application { rootModule() }
        val wsClient = createClient { install(WebSockets) }

        wsClient.webSocket("/chat?name=Sahil") {
            receiveMessage()

            send(Frame.Text("""{"text":"   "}"""))
            send(Frame.Text("""{"text":"real message"}"""))

            assertEquals("real message", receiveMessage().text)
        }
    }
}