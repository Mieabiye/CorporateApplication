package org.example.repository

import org.example.database.Customers
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.UUID

object TransactionCheck {

    fun demonstrateRollback() {

        val testEmail = "rollback.${UUID.randomUUID()}@example.com"

        try {
            transaction {

                // First operation: Insert a new customer
                Customers.insert {
                    it[Customers.id] = UUID.randomUUID()
                    it[Customers.name] = "Rollback Test Customer"
                    it[Customers.email] = testEmail
                }

                println("First customer inserted inside transaction.")

                // Second operation: Insert another customer
                // using the same email, causing a unique constraint error.
                Customers.insert {
                    it[Customers.id] = UUID.randomUUID()
                    it[Customers.name] = "Duplicate Test Customer"
                    it[Customers.email] = testEmail
                }
            }

        } catch (e: ExposedSQLException) {
            println("Database error caught: ${e.message}")
            println("Transaction rolled back.")
        }

        // Verify that the first insertion was also rolled back
        val customer = CustomerRepository.findByEmail(testEmail)

        if (customer == null) {
            println("Rollback verified: No customer was saved.")
        } else {
            println("Rollback verification failed.")
        }
    }
}