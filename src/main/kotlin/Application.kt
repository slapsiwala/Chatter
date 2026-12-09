package com.chatter

import io.ktor.server.application.*

//it starts the server and calls the rootModule function to configure the application
fun Application.rootModule() {
    configureRouting()
    configureSockets()
    connectToDatabase()
}
