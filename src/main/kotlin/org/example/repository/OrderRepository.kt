package org.example.repository

import org.example.database.Orders
import org.example.model.Order
import org.example.model.OrderStatus
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.util.UUID
import java.time.LocalDateTime

object OrderRepository {

    // CREATE: Add a new order
    fun create(order: Order): Order {
        transaction {
            Orders.insert {
                it[Orders.id] = order.id
                it[Orders.customerId] = order.customerId
                it[Orders.status] = order.status
                it[Orders.createdAt] = order.createdAt
            }
        }

        return order
    }

    // READ: Retrieve order records belonging to a customer
    fun findByCustomerId(customerId: UUID): List<OrderRecord> {
        return transaction {
            Orders.selectAll()
                .where { Orders.customerId eq customerId }
                .map { row ->
                    OrderRecord(
                        id = row[Orders.id],
                        customerId = row[Orders.customerId],
                        status = row[Orders.status],
                        createdAt = row[Orders.createdAt]
                    )
                }
        }
    }

    // UPDATE: Change the status of an existing order
    fun updateStatus(
        orderId: UUID,
        newStatus: OrderStatus
    ): Boolean {
        return transaction {
            val updatedRows = Orders.update(
                where = { Orders.id eq orderId }
            ) {
                it[Orders.status] = newStatus
            }

            updatedRows > 0
        }
    }
}

// Basic order information retrieved from the database
data class OrderRecord(
    val id: UUID,
    val customerId: UUID,
    val status: OrderStatus,
    val createdAt: LocalDateTime
)