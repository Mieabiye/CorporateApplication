package org.example.database

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object Users : Table("users") {

    val id = javaUUID("id")

    val username = varchar("username", 50).uniqueIndex()

    val passwordHash = varchar("password_hash", 255)

    val role = varchar("role", 20)

    override val primaryKey = PrimaryKey(id)
}