package com.chatter

import org.jetbrains.exposed.exceptions.ExposedSQLException
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction


fun connectToDatabase(
    url: String = System.getenv("DB_URL") ?: "jdbc:sqlite:chatter.db",
    driver: String = System.getenv("DB_DRIVER") ?: "org.sqlite.JDBC",
    user: String = System.getenv("DB_USER") ?: "",
    password: String = System.getenv("DB_PASSWORD") ?: ""
) {
    Database.connect(url, driver, user, password)

    transaction {
        SchemaUtils.create(Users)
    }
}

object Users : Table("users") {
    val id = integer("id").autoIncrement()
    val username = varchar("username", 20).uniqueIndex()
    val passwordHash = varchar("password_hash", 64)
    override val primaryKey = PrimaryKey(id)
}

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