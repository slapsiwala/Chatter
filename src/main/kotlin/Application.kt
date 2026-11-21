package com.chatter

import io.ktor.server.application.*

fun Application.rootModule() {
    configureRouting()
    configureSockets()
    connectToDatabase()
}
