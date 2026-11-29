package com.chatter

import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.File

class ServerTest {

    private fun ApplicationTestBuilder.startAppWithEmptyDatabase() {
        val file = File.createTempFile("chatter-test", ".db")
        file.deleteOnExit()
        application {
            connectToDatabase(url = "jdbc:sqlite:" + file.absolutePath, driver = "org.sqlite.JDBC")
            configureRouting()
        }
    }

    private suspend fun ApplicationTestBuilder.sendForm(
        path: String,
        username: String,
        password: String
    ): HttpResponse {
        return client.submitForm(path, parameters {
            append("username", username)
            append("password", password)
        })
    }

    @Test
    fun healthEndpointReturnsOk() = testApplication {
        application { rootModule() }
        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("OK", response.bodyAsText())
    }

    @Test
    fun `home page is served`() = testApplication {
        application { rootModule() }
        val response = client.get("/")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("Chatter"))
    }

    @Nested
    @DisplayName("Registration Endpoint Tests")
    inner class RegistrationTests {

        @Test
        fun `user can register successfully`() = testApplication {
            startAppWithEmptyDatabase()
            val response = sendForm("/register", "sahil", "password")
            assertEquals(HttpStatusCode.Created, response.status)
            assertEquals("User registered successfully", response.bodyAsText())
        }

        @Test
        fun `user cannot register with existing username`() = testApplication {
            startAppWithEmptyDatabase()
            sendForm("/register", "sahil", "password")
            val response = sendForm("/register", "sahil", "password")
            assertEquals(HttpStatusCode.Conflict, response.status)
            assertEquals("Username already exists", response.bodyAsText())
        }

        @Test
        fun `user cannot register with empty username or password`() = testApplication {
            startAppWithEmptyDatabase()
            val response = sendForm("/register", "", "password")
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals("Username and password cannot be empty", response.bodyAsText())

            val response1 = sendForm("/register", "sahil", "")
            assertEquals(HttpStatusCode.BadRequest, response1.status)
            assertEquals("Username and password cannot be empty", response1.bodyAsText())
        }

        @Test
        fun `user cannot register with username longer than 20 characters`() = testApplication {
            startAppWithEmptyDatabase()
            val invalidUserName = "a".repeat(21)
            val response = sendForm("/register", invalidUserName, "password")
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals("Username cannot be longer than 20 characters", response.bodyAsText())
        }

        @Test
        fun `user cannot register with password shorter than 6 characters`() = testApplication {
            startAppWithEmptyDatabase()
            val response = sendForm("/register", "sahil", "12345")
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals("Password must be at least 6 characters long", response.bodyAsText())
        }
    }

    @Nested
    @DisplayName("Login Endpoint Tests")
    inner class LoginTests {

        @Test
        fun `user can login successfully`() = testApplication {
            startAppWithEmptyDatabase()
            sendForm("/register", "sahil", "password")
            val response = sendForm("/login", "sahil", "password")
            assertEquals(HttpStatusCode.OK, response.status)
            assertTrue(response.bodyAsText().isNotEmpty())
        }

        @Test
        fun `empty credentials are rejected`() = testApplication {
            startAppWithEmptyDatabase()
            val response = sendForm("/login", "", "")
            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertEquals("Username and password cannot be empty", response.bodyAsText())
        }

        @Test
        fun `user cannot login with wrong password`() = testApplication {
            startAppWithEmptyDatabase()
            sendForm("/register", "sahil", "password")
            val response = sendForm("/login", "sahil", "wrongpassword")
            assertEquals(HttpStatusCode.Unauthorized, response.status)
            assertEquals("Invalid username or password", response.bodyAsText())
        }

        @Test
        fun `user cannot login with username that does not exist`() = testApplication {
            startAppWithEmptyDatabase()
            val response = sendForm("/login", "sahil", "password")
            assertEquals(HttpStatusCode.Unauthorized, response.status)
            assertEquals("Invalid username or password", response.bodyAsText())
        }

        @Test
        fun `valid login returns a session ID and links to correct username`() = testApplication {
            startAppWithEmptyDatabase()
            sendForm("/register", "sahil", "password")
            val response = sendForm("/login", "sahil", "password")
            assertEquals(HttpStatusCode.OK, response.status)
            val sessionId = response.bodyAsText()
            val username = getUsernameFromSession(sessionId)
            assertEquals("sahil", username)
        }
    }
}
