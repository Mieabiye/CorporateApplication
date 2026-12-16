package org.example.database

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object DatabaseSchema {

    // Create tables using the default database connection
    fun createTables() {
        transaction {
            SchemaUtils.create(
                Customers,
                Products,
                Orders,
                OrderItems,
                DaoCustomers
            )
        }
    }

    // Create tables using a specifically supplied database connection
    fun createTables(database: Database) {
        transaction(database) {
            SchemaUtils.create(
                Customers,
                Products,
                Orders,
                OrderItems,
                DaoCustomers
            )
        }
    }
}