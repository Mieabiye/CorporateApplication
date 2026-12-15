package org.example.database

import org.jetbrains.exposed.v1.core.dao.id.java.UUIDTable

object DaoCustomers : UUIDTable("dao_customers") {
    val name = varchar("name", 100)
    val email = varchar("email", 150).uniqueIndex()
}