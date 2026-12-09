package com.chatter

import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

val channels = listOf("general", "tech", "games", "COSC3506")

fun Application.configureSockets() {
    install(WebSockets) {
        pingPeriod = 15.seconds   // ping clients every 15s to check they're still there
        timeout = 15.seconds      // drop them if they don't answer
    }

    // all active connections
    val connections = ConcurrentHashMap<DefaultWebSocketServerSession, String>()
    val users = ConcurrentHashMap<DefaultWebSocketServerSession, String>()

    // sends a message to every connected user in that channel
    suspend fun sendToChannel(channel: String, message: ServerMessage) {
        val json = MessageTransformer.serialize(message)
        for ((connection, connectionChannel) in connections) {
            if (connectionChannel == channel) {
                try {
                    connection.send(json)
                } catch (e: Exception) {
                }
            }
        }
    }

    // configure the websocket route
    routing {
        webSocket("/chat") {
            //Only allow users with a valid session to connect
            val sessionID = call.request.queryParameters["sessionID"] ?: ""
            val username = getUsernameFromSession(sessionID) ?: run {
                close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Invalid session, Please log in again"))
                return@webSocket
            }

            connections[this] = "general"
            users[this] = username
            sendToChannel(
                "general",
                ServerMessage("system", "", "$username joined the chat", System.currentTimeMillis())
            )

            try {
                // keep reading messages until the user leaves
                for (frame in incoming) {
                    if (frame is Frame.Text) {
                        val message = MessageTransformer.deserialize(frame.readText())

                        // skip bad json and empty messages
                        var text = message?.text?.trim()
                        if (text.isNullOrEmpty()) {
                            continue
                        }
                        if (text.length > 1000) {
                            text = text.substring(0, 1000)
                        }

                        if (text.startsWith("/join")) {
                            val newChannel = text.substringAfter("/join").trim()
                            val oldChannel = connections[this] ?: "general"

                            if (newChannel !in channels) {
                                send(
                                    MessageTransformer.serialize(
                                        ServerMessage(
                                            "system",
                                            "",
                                            "Channel $newChannel does not exist",
                                            System.currentTimeMillis()
                                        )
                                    )
                                )
                                continue
                            }

                            if (newChannel == oldChannel) {
                                continue
                            }
                            connections[this] = newChannel
                            sendToChannel(
                                oldChannel,
                                ServerMessage("system", "", "$username left the channel", System.currentTimeMillis())
                            )
                            sendToChannel(
                                newChannel,
                                ServerMessage("system", "", "$username joined the channel", System.currentTimeMillis())
                            )
                            continue
                        }

                        if (text.startsWith("/kick")) {

                            val targetUser = text.substringAfter("/kick").trim()

                            if (!isAdmin(username)) {
                                send(
                                    MessageTransformer.serialize(
                                        ServerMessage(
                                            "system",
                                            "",
                                            "You do not have permission to kick users.",
                                            System.currentTimeMillis()
                                        )
                                    )
                                )
                                continue
                            }

                            val targetConnections = users.filter { it.value == targetUser }.keys

                            if (targetConnections.isEmpty()) {
                                send(
                                    MessageTransformer.serialize(
                                        ServerMessage(
                                            "system",
                                            "",
                                            "User $targetUser not found.",
                                            System.currentTimeMillis()
                                        )
                                    )
                                )
                                continue
                            }

                            for (targetConnection in targetConnections) {
                                val targetChannel = connections[targetConnection] ?: "general"
                                sendToChannel(
                                    targetChannel,
                                    ServerMessage(
                                        "system",
                                        "",
                                        "$targetUser has been kicked from the chat by $username.",
                                        System.currentTimeMillis()
                                    )
                                )

                                targetConnection.close(
                                    CloseReason(
                                        CloseReason.Codes.NORMAL,
                                        "You have been kicked from the chat."
                                    )
                                )
                            }
                            continue
                        }
                        val channel = connections[this] ?: "general"
                        sendToChannel(channel, ServerMessage("chat", username, text, System.currentTimeMillis()))
                    }
                }
            } catch (e: Exception) {
            } finally {
                // runs when the user closes the tab, loses wifi, etc.
                val channel = connections[this] ?: "general"
                connections.remove(this)
                users.remove(this)
                sendToChannel(
                    channel,
                    ServerMessage("system", "", "$username left the chat", System.currentTimeMillis())
                )
            }
        }
    }
}