package com.chatter

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File

class UsersTest {

    // create a temporary database file for testing, and connect to it
    @BeforeEach
    fun setUpTestDb() {
        val file = File.createTempFile("chatter-test", ".db")
        file.deleteOnExit()
        connectToDatabase(url = "jdbc:sqlite:" + file.absolutePath, driver = "org.sqlite.JDBC")
    }

    @Test
    fun `User can register themself`() {
        assertTrue(addUser("sahil", "password"))
    }

    @Test
    fun `User can be found after registering`() {
        addUser("sahil", "password")
        val user = findUser("sahil")
        assertEquals("sahil", user?.username)
    }

    @Test
    fun `it returns null when the user doesn't exist`() {
        assertNull(findUser("nobody"))
    }

    @Test
    fun `User can't register with the same username twice`() {
        assertTrue(addUser("sahil", "password"))
        assertFalse(addUser("sahil", "otherpassword"))
    }

    @Test
    fun `Password is hashed and verified correctly`() {
        val password = "password"
        val passwordHash = hashPassword(password)
        assertTrue(verifyPassword(password, passwordHash))
    }

    @Test
    fun `Password verification fails for wrong password`() {
        val password = "password"
        val passwordHash = hashPassword(password)
        assertFalse(verifyPassword("wrongpassword", passwordHash))
    }

    @Test
    fun `Password is not stored in plain text`() {
        val password = "password"
        addUser("sahil", password)
        val user = findUser("sahil")
        assertNotEquals(password, user?.passwordHash)
    }

    @Test
    fun `admin user is recognized correctly`() {
        assertTrue(isAdmin("admin"))
        assertFalse(isAdmin("sahil"))
    }
}