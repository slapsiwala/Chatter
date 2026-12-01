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

    @Test
    fun `user can switch channel`() = testApplication {
        val client = createChatTestClient()
        val sessionID = createSession("Sahil")

        client.webSocket("/chat?sessionID=$sessionID") {
            receiveMessage() // skip the join notice

            send(Frame.Text("""{"text":"/join tech"}"""))

            assertEquals("Sahil joined the channel", receiveMessage().text)
        }
    }

    @Test
    fun `user cannot switch to non-existent channel`() = testApplication {
        val client = createChatTestClient()
        val sessionID = createSession("Sahil")

        client.webSocket("/chat?sessionID=$sessionID") {
            receiveMessage()

            send(Frame.Text("""{"text":"/join music"}"""))

            assertEquals("Channel music does not exist", receiveMessage().text)
        }
    }

    @Test
    fun `messages are sent to the correct channel`() = testApplication {
        val client = createChatTestClient()
        val sahilSession = createSession("Sahil")
        val johnSession = createSession("John")

        client.webSocket("/chat?sessionID=$sahilSession") {
            val sahil = this
            sahil.receiveMessage() // Sahil joined the chat

            client.webSocket("/chat?sessionID=$johnSession") {
                val john = this
                john.receiveMessage()  // John joined the chat
                sahil.receiveMessage() // John joined the chat
                
                john.send(Frame.Text("""{"text":"/join COSC3506"}"""))
                assertEquals("John left the channel", sahil.receiveMessage().text)
                assertEquals("John joined the channel", john.receiveMessage().text)

                sahil.send(Frame.Text("""{"text":"hi general"}"""))
                assertEquals("hi general", sahil.receiveMessage().text)

                john.send(Frame.Text("""{"text":"hi COSC3506"}"""))
                assertEquals("hi COSC3506", john.receiveMessage().text)
            }
        }
    }

    @Test
    fun `user can be kicked by admin`() = testApplication {
        val client = createChatTestClient()
        val sahilSession = createSession("Sahil")
        val adminSession = createSession("admin")

        client.webSocket("/chat?sessionID=$sahilSession") {
            val sahil = this
            sahil.receiveMessage()

            client.webSocket("/chat?sessionID=$adminSession") {
                val admin = this
                admin.receiveMessage()
                sahil.receiveMessage()

                admin.send(Frame.Text("""{"text":"/kick Sahil"}"""))
                assertEquals("Sahil has been kicked from the chat by admin", sahil.receiveMessage().text)
            }
        }
    }

    @Test
    fun `non-admin user cannot kick another user`() = testApplication {
        val client = createChatTestClient()
        val sahilSession = createSession("Sahil")
        val johnSession = createSession("John")

        client.webSocket("/chat?sessionID=$sahilSession") {
            val sahil = this
            sahil.receiveMessage()

            client.webSocket("/chat?sessionID=$johnSession") {
                val john = this
                john.receiveMessage()
                sahil.receiveMessage()

                john.send(Frame.Text("""{"text":"/kick Sahil"}"""))
                assertEquals("You do not have permission to kick users.", john.receiveMessage().text)
            }
        }
    }
}
