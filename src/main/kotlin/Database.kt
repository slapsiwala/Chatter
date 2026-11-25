package com.chatter

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.Table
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