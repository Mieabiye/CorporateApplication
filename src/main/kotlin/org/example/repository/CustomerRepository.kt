package org.example.repository

import org.example.database.Customers
import org.example.model.Customer
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.deleteWhere

object CustomerRepository {

    // CREATE: Add a new customer
    fun create(customer: Customer): Customer {
        transaction {
            Customers.insert {
                it[Customers.id] = customer.id
                it[Customers.name] = customer.name
                it[Customers.email] = customer.email
            }
        }

        return customer
    }

    // READ: Find a customer by email
    fun findByEmail(email: String): Customer? {
        return transaction {
            Customers.selectAll()
                .where { Customers.email eq email }
                .singleOrNull()
                ?.let { row ->
                    Customer(
                        id = row[Customers.id],
                        name = row[Customers.name],
                        email = row[Customers.email]
                    )
                }
        }
    }

    // UPDATE: Change a customer's name
    fun updateName(email: String, newName: String): Boolean {
        require(newName.isNotBlank()) {
            "Customer name cannot be empty"
        }

        return transaction {
            val updatedRows = Customers.update(
                where = { Customers.email eq email }
            ) {
                it[Customers.name] = newName
            }

            updatedRows > 0
        }
    }

    // DELETE: Remove a customer using their email
    fun deleteByEmail(email: String): Boolean {
        return transaction {
            val deletedRows = Customers.deleteWhere {
                Customers.email eq email
            }

            deletedRows > 0
        }
    }
}