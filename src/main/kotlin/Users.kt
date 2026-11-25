package com.chatter

import org.jetbrains.exposed.exceptions.ExposedSQLException
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction

data class User(val id: Int, val username: String, val passwordHash: String)

fun addUser(username: String, passwordHash: String): Boolean {
    return try {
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