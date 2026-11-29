package com.chatter

import io.ktor.client.plugins.websocket.*
import io.ktor.server.testing.*
import io.ktor.websocket.*
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ChatSocketTest {

    private fun ApplicationTestBuilder.createChatTestClient() = run {
        application { rootModule() }
        createClient { install(WebSockets) }
    }

    private suspend fun DefaultClientWebSocketSession.receiveMessage(): ServerMessage {
        val frame = incoming.receive() as Frame.Text
        return Json.decodeFromString<ServerMessage>(frame.readText())
    }

    @Test
    fun `chat message is broadcast with sender name`() = testApplication {
        val client = createChatTestClient()
        val session = createSession("Sahil")

        client.webSocket("/chat?sessionID=$session") {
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
            val client = createChatTestClient()
            val session = createSession("Sahil")

            client.webSocket("/chat?sessionID=$session") {
                val notice = receiveMessage()
                assertEquals("system", notice.type)
                assertEquals("Sahil joined the chat", notice.text)
            }
        }

    @Test
    fun `chat message is broadcast to all connected users`() = testApplication {
        val client = createChatTestClient()
        val sahilSession = createSession("Sahil")
        val johnSession = createSession("John")

        client.webSocket("/chat?sessionID=$sahilSession") {
            val sahil = this
            assertEquals("Sahil joined the chat", sahil.receiveMessage().text)

            // connect a second user
            client.webSocket("/chat?sessionID=$johnSession") {
                val john = this

                assertEquals("John joined the chat", john.receiveMessage().text)
                assertEquals("John joined the chat", sahil.receiveMessage().text)

                sahil.send(Frame.Text("""{"text":"hi everyone"}"""))
            }
        }
    }

    @Test
    fun `blank messages are ignored`() = testApplication {
        val client = createChatTestClient()
        val session = createSession("Sahil")

        client.webSocket("/chat?sessionID=$session") {
            receiveMessage()

            send(Frame.Text("""{"text":"   "}"""))
            send(Frame.Text("""{"text":"real message"}"""))

            assertEquals("real message", receiveMessage().text)
        }
    }

    @Test
    fun `connections with invalid session are rejected`() = testApplication {
        val client = createChatTestClient()

        client.webSocket("/chat?sessionID=invalid") {
            val closeReason = closeReason.await()
            assertEquals(CloseReason.Codes.VIOLATED_POLICY.code, closeReason?.code)
            assertEquals("Invalid session, Please log in again", closeReason?.message)
        }
    }
}