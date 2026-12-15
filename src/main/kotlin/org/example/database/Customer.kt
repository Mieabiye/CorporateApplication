package org.example.database

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID

object Customers : Table("customers") {

    val id = javaUUID("id")

    val name = varchar("name", 100)

    val email = varchar("email", 150).uniqueIndex()

    override val primaryKey = PrimaryKey(id)
}