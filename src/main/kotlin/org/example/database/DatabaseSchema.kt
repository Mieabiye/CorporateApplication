package org.example.database

import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object DatabaseSchema {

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
}