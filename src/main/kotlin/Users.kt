package com.chatter

import at.favre.lib.crypto.bcrypt.BCrypt
import org.jetbrains.exposed.exceptions.ExposedSQLException
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*
import java.util.concurrent.ConcurrentHashMap

data class User(val id: Int, val username: String, val passwordHash: String)

//add a new user to the database with the given username and password.
fun addUser(username: String, password: String): Boolean {
    return try {
        val passwordHash = hashPassword(password)
        transaction {
            Users.insert {
                it[Users.username] = username
                it[Users.passwordHash] = passwordHash
            }
        }
        true
    } catch (e: ExposedSQLException) {
        // return false if the username already exists
        false
    }
}

//find a user in the database by their username. Returns null if the user doesn't exist.
fun findUser(username: String): User? {
    return transaction {
        val user = Users.selectAll().where { Users.username eq username }.singleOrNull()
        if (user == null) {
            null
        } else {
            User(user[Users.id], user[Users.username], user[Users.passwordHash])
        }
    }
}

//hash the password so that password is not stored in plain text in the database.
fun hashPassword(password: String): String {
    return BCrypt.withDefaults().hashToString(12, password.toCharArray())
}

//verify the password by comparing the hash stored in the database with the hash of the provided password
fun verifyPassword(password: String, passwordHash: String?): Boolean {
    val result = BCrypt.verifyer().verify(password.toCharArray(), passwordHash)
    return result.verified
}

val sessions = ConcurrentHashMap<String, String>()

//create a new session for the given username and return the session ID
fun createSession(username: String): String {
    val sessionId = UUID.randomUUID().toString()
    sessions[sessionId] = username
    return sessionId
}

//get the username associated with the given session ID
fun getUsernameFromSession(sessionId: String): String? {
    return sessions[sessionId]
}

//check if the given username belongs to an admin user
fun isAdmin(username: String): Boolean {
    val adminUsername = System.getenv("ADMIN_USERNAME") ?: "admin"
    return username == adminUsername
}