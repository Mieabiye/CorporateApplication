package org.example.dao

import org.example.database.DaoCustomers
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object DaoCustomerRepository {

    // CREATE: Add a customer using Exposed DAO
    fun create(name: String, email: String): DaoCustomerEntity {
        return transaction {
            DaoCustomerEntity.new {
                this.name = name
                this.email = email
            }
        }
    }

    // READ: Find a customer by email
    fun findByEmail(email: String): DaoCustomerEntity? {
        return transaction {
            DaoCustomerEntity
                .find { DaoCustomers.email eq email }
                .firstOrNull()
        }
    }
}