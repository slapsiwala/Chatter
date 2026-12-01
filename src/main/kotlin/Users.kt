package com.chatter

import at.favre.lib.crypto.bcrypt.BCrypt
import org.jetbrains.exposed.exceptions.ExposedSQLException
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.*
import java.util.concurrent.ConcurrentHashMap

data class User(val id: Int, val username: String, val passwordHash: String)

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

fun createSession(username: String): String {
    val sessionId = UUID.randomUUID().toString()
    sessions[sessionId] = username
    return sessionId
}

fun getUsernameFromSession(sessionId: String): String? {
    return sessions[sessionId]
}

fun isAdmin(username: String): Boolean {
    val adminUsername = System.getenv("ADMIN_USERNAME") ?: "admin"
    return username == adminUsername
}