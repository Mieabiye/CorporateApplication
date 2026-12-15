package org.example.database

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.javatime.datetime

object Products : Table("products") {

    val id = javaUUID("id")

    val name = varchar("name", 150)

    val price = decimal("price", 12, 2)

    override val primaryKey = PrimaryKey(id)
}