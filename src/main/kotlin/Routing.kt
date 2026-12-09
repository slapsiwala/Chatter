package com.chatter

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.content.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Application.configureRouting() {
    routing {
        // Quick check that the server is up
        get("/health") {
            call.respondText("OK")
        }

        // Handle user registration
        post("/register") {

            val request = call.receiveParameters()
            val username = request["username"] ?: ""
            val password = request["password"] ?: ""

            if (username.isBlank() || password.isBlank()) {
                call.respondText("Username and password cannot be empty", status = HttpStatusCode.BadRequest)
                return@post
            }
            if (username.length > 20) {
                call.respondText("Username cannot be longer than 20 characters", status = HttpStatusCode.BadRequest)
                return@post
            }
            if (password.length < 6) {
                call.respondText("Password must be at least 6 characters long", status = HttpStatusCode.BadRequest)
                return@post
            }

            if (addUser(username, password)) {
                call.respondText("User registered successfully", status = HttpStatusCode.Created)
            } else {
                call.respondText("Username already exists", status = HttpStatusCode.Conflict)
            }
        }

        // Handle user login
        post("/login") {
            val request = call.receiveParameters()
            val username = request["username"] ?: ""
            val password = request["password"] ?: ""

            val user = findUser(username)

            if (username.isBlank() || password.isBlank()) {
                call.respondText("Username and password cannot be empty", status = HttpStatusCode.BadRequest)
                return@post
            }

            if (user == null || !verifyPassword(password, user.passwordHash)) {
                call.respondText("Invalid username or password", status = HttpStatusCode.Unauthorized)
            } else {
                val sessionId = createSession(user.username)
                call.respondText(sessionId)
            }
        }

        // Serves the frontend files from resources/static at the root URL
        staticResources("/", "static")
    }
}