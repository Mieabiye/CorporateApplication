package com.example.customers.infrastructure

import com.example.customers.domain.Customer
import com.example.customers.domain.CustomerRepository
import org.example.database.Customers
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.UUID

class ExposedCustomerRepository : CustomerRepository {

    override fun save(customer: Customer): Customer {
        transaction {
            Customers.insert {
                it[id] = customer.id
                it[name] = customer.name
                it[email] = customer.email
            }
        }

        return customer
    }

    override fun findById(id: UUID): Customer? {
        return transaction {
            Customers
                .selectAll()
                .where { Customers.id eq id }
                .map {
                    Customer(
                        id = it[Customers.id],
                        name = it[Customers.name],
                        email = it[Customers.email]
                    )
                }
                .singleOrNull()
        }
    }

    override fun findByEmail(email: String): Customer? {
        return transaction {
            Customers
                .selectAll()
                .where { Customers.email eq email }
                .map {
                    Customer(
                        id = it[Customers.id],
                        name = it[Customers.name],
                        email = it[Customers.email]
                    )
                }
                .singleOrNull()
        }
    }
}