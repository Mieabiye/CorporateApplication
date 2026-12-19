package com.example.orders.infrastructure

import com.example.orders.domain.Order
import com.example.orders.domain.OrderItem
import com.example.orders.domain.OrderRepository
import com.example.orders.domain.OrderStatus
import com.example.orders.domain.OptimisticLockException
import org.example.database.Orders
import org.example.database.OrderItems
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.core.and
import org.example.model.OrderStatus as DatabaseOrderStatus
import java.util.UUID

class ExposedOrderRepository : OrderRepository {

    override fun save(order: Order): Order {
        transaction {

            val existingOrder = Orders
                .selectAll()
                .where { Orders.id eq order.id }
                .singleOrNull()

            if (existingOrder == null) {

                Orders.insert {
                    it[Orders.id] = order.id
                    it[Orders.customerId] = order.customerId
                    it[Orders.status] =
                        DatabaseOrderStatus.valueOf(order.status.name)
                    it[Orders.createdAt] = order.createdAt
                    it[Orders.version] = 0
                }

                order.version = 0

            } else {

                val currentVersion = existingOrder[Orders.version]

                if (currentVersion != order.version) {
                    throw OptimisticLockException(
                        "Order ${order.id} was modified by another transaction"
                    )
                }

                val updatedRows = Orders.update({
                    (Orders.id eq order.id) and
                            (Orders.version eq order.version)
                }) {
                    it[Orders.status] =
                        DatabaseOrderStatus.valueOf(order.status.name)
                    it[Orders.version] = order.version + 1
                }

                if (updatedRows == 0) {
                    throw OptimisticLockException(
                        "Order ${order.id} was modified by another transaction"
                    )
                }

                order.version += 1
            }

            order.items.forEach { item ->

                val existingItem = OrderItems
                    .selectAll()
                    .where { OrderItems.id eq item.id }
                    .singleOrNull()

                if (existingItem == null) {
                    OrderItems.insert {
                        it[OrderItems.id] = item.id
                        it[OrderItems.orderId] = order.id
                        it[OrderItems.productId] = item.productId
                        it[OrderItems.quantity] = item.quantity
                        it[OrderItems.unitPrice] = item.unitPrice
                    }
                }
            }
        }

        return order
    }

    override fun findById(id: UUID): Order? {
        return transaction {
            val row = Orders
                .selectAll()
                .where { Orders.id eq id }
                .singleOrNull()

            row?.let { mapToOrder(it) }
        }
    }

    override fun findPendingOrders(): List<Order> {
        return transaction {
            Orders
                .selectAll()
                .where {
                    Orders.status eq DatabaseOrderStatus.PENDING
                }
                .map { row -> mapToOrder(row) }
        }
    }

    override fun findAll(): List<Order> {
        return transaction {
            Orders
                .selectAll()
                .map { row -> mapToOrder(row) }
        }
    }
    override fun findByStatus(status: OrderStatus): List<Order> {
        return transaction {
            Orders
                .selectAll()
                .where {
                    Orders.status eq DatabaseOrderStatus.valueOf(status.name)
                }
                .map { row -> mapToOrder(row) }
        }
    }

    private fun mapToOrder(row: ResultRow): Order {
        val orderId = row[Orders.id]

        val items = OrderItems
            .selectAll()
            .where { OrderItems.orderId eq orderId }
            .map { itemRow ->
                OrderItem(
                    id = itemRow[OrderItems.id],
                    productId = itemRow[OrderItems.productId],
                    quantity = itemRow[OrderItems.quantity],
                    unitPrice = itemRow[OrderItems.unitPrice]
                )
            }

        return Order(
            id = orderId,
            customerId = row[Orders.customerId],
            items = items,
            status = OrderStatus.valueOf(row[Orders.status].name),
            createdAt = row[Orders.createdAt],
            version = row[Orders.version]
        )
    }
}