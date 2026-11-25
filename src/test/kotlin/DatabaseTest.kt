package com.chatter

import java.io.File
import kotlin.test.*

class DatabaseTest {

    // create a temporary database file for testing, and connect to it
    @BeforeTest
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
        assertEquals("password", user?.passwordHash)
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
}