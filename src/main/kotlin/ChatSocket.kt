package com.chatter

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

fun Application.configureSockets() {
    install(WebSockets) {
        pingPeriod = 15.seconds   // ping clients every 15s to check they're still there
        timeout = 15.seconds      // drop them if they don't answer
    }

    // all active connections
    val connections = ConcurrentHashMap.newKeySet<DefaultWebSocketServerSession>()

    // sends a message to every connected user
    suspend fun sendToAll(message: ServerMessage) {
        val json = MessageTransformer.serialize(message)
        for (connection in connections) {
            try {
                connection.send(json)
            } catch (e: Exception) {
            }
        }
    }

    routing {
        webSocket("/chat") {
            // TODO: replace this with real login later
            var username = call.request.queryParameters["name"] ?: "" //get the username from the query parameter
            username = username.trim()
            if (username.isEmpty()) {
                username = "Guest"
            }

            connections.add(this)
            sendToAll(ServerMessage("system", "", "$username joined the chat", System.currentTimeMillis()))

            try {
                // keep reading messages until the user leaves
                for (frame in incoming) {
                    if (frame is Frame.Text) {

                        val message = MessageTransformer.deserialize(frame.readText())

                        // bad json, just ignore it
                        if (message == null) {
                            continue
                        }

                        sendToAll(ServerMessage("chat", username, message.text, System.currentTimeMillis()))
                    }
                }
            } finally {
                connections.remove(this)
                sendToAll(ServerMessage("system", "", "$username left the chat", System.currentTimeMillis()))
            }
        }
    }
}