package org.example.repository

import org.example.database.Customers
import org.example.database.Orders
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object CustomerOrderRepository {

    // READ: Retrieve customer information together with their orders
    fun findCustomerOrders() {
        transaction {
            val query = Customers.join(
                otherTable = Orders,
                joinType = JoinType.INNER,
                onColumn = Customers.id,
                otherColumn = Orders.customerId
            )

            query.selectAll().forEach { row ->
                println("Customer Name: ${row[Customers.name]}")
                println("Customer Email: ${row[Customers.email]}")
                println("Order ID: ${row[Orders.id]}")
                println("Order Status: ${row[Orders.status]}")
                println("Order Created At: ${row[Orders.createdAt]}")
                println("--------------------------------")
            }
        }
    }
}