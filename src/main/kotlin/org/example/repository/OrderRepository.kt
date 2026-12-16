package org.example.repository

import org.example.DatabaseFactory
import org.example.database.Orders
import org.example.database.OrderItems
import org.example.model.Order
import org.example.model.OrderItem
import org.example.model.OrderStatus
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.innerJoin
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.util.UUID
import java.time.LocalDateTime

class OptimisticLockException(message: String) :
    RuntimeException(message)

object OrderRepository {

    // CREATE: Save an order and all its items in one transaction
    fun create(
        order: Order,
        database: Database = DatabaseFactory.database
    ): Order {

        require(order.items.all { it.orderId == order.id }) {
            "Every order item must reference the order being created"
        }

        transaction(database) {

            Orders.insert {
                it[Orders.id] = order.id
                it[Orders.customerId] = order.customerId
                it[Orders.status] = order.status
                it[Orders.createdAt] = order.createdAt
                it[Orders.version] = 0
            }

            order.items.forEach { item ->
                OrderItems.insert {
                    it[OrderItems.id] = item.id
                    it[OrderItems.orderId] = item.orderId
                    it[OrderItems.productId] = item.productId
                    it[OrderItems.quantity] = item.quantity
                    it[OrderItems.unitPrice] = item.unitPrice
                }
            }
        }

        return order
    }

    // READ: Retrieve an order together with its items
    fun findWithItems(
        orderId: UUID,
        database: Database = DatabaseFactory.database
    ): Order? {

        return transaction(database) {

            val rows = Orders
                .innerJoin(OrderItems)
                .selectAll()
                .where { Orders.id eq orderId }
                .toList()

            if (rows.isEmpty()) {
                return@transaction null
            }

            val firstRow = rows.first()

            val items = rows.map { row ->
                OrderItem(
                    id = row[OrderItems.id],
                    orderId = row[OrderItems.orderId],
                    productId = row[OrderItems.productId],
                    quantity = row[OrderItems.quantity],
                    unitPrice = row[OrderItems.unitPrice]
                )
            }

            Order(
                id = firstRow[Orders.id],
                customerId = firstRow[Orders.customerId],
                items = items,
                status = firstRow[Orders.status],
                createdAt = firstRow[Orders.createdAt]
            )
        }
    }

    // READ: Retrieve orders belonging to a customer
    fun findByCustomerId(
        customerId: UUID,
        database: Database = DatabaseFactory.database
    ): List<OrderRecord> {

        return transaction(database) {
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

    // UPDATE: Change status using the current version
    fun updateStatus(
        orderId: UUID,
        newStatus: OrderStatus,
        database: Database = DatabaseFactory.database
    ): Boolean {

        return transaction(database) {
            val currentOrder = Orders.selectAll()
                .where { Orders.id eq orderId }
                .singleOrNull()
                ?: return@transaction false

            val currentVersion = currentOrder[Orders.version]

            val updatedRows = Orders.update(
                where = {
                    (Orders.id eq orderId) and
                            (Orders.version eq currentVersion)
                }
            ) {
                it[Orders.status] = newStatus
                it[Orders.version] = currentVersion + 1
            }

            updatedRows > 0
        }
    }

    // UPDATE: Version-aware update for optimistic locking
    fun updateStatus(
        orderId: UUID,
        newStatus: OrderStatus,
        expectedVersion: Int,
        database: Database = DatabaseFactory.database
    ): Boolean {

        return transaction(database) {

            val updatedRows = Orders.update(
                where = {
                    (Orders.id eq orderId) and
                            (Orders.version eq expectedVersion)
                }
            ) {
                it[Orders.status] = newStatus
                it[Orders.version] = expectedVersion + 1
            }

            if (updatedRows == 0) {
                throw OptimisticLockException(
                    "Order $orderId was modified by another transaction or does not exist."
                )
            }

            true
        }
    }

    // READ: Find pending orders older than the specified number of days
    fun findPendingOlderThan(
        days: Long,
        database: Database = DatabaseFactory.database
    ): List<OrderRecord> {

        require(days >= 0) {
            "Days cannot be negative"
        }

        val cutoffDate = LocalDateTime.now().minusDays(days)

        return transaction(database) {
            Orders.selectAll()
                .where {
                    (Orders.status eq OrderStatus.PENDING) and
                            (Orders.createdAt less cutoffDate)
                }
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
}

data class OrderRecord(
    val id: UUID,
    val customerId: UUID,
    val status: OrderStatus,
    val createdAt: LocalDateTime
)