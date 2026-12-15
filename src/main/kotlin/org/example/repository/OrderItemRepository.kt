package org.example.repository

import org.example.database.OrderItems
import org.example.model.OrderItem
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.util.UUID

object OrderItemRepository {

    // CREATE: Save an order item
    fun create(item: OrderItem): OrderItem {
        transaction {
            OrderItems.insert {
                it[OrderItems.id] = item.id
                it[OrderItems.orderId] = item.orderId
                it[OrderItems.productId] = item.productId
                it[OrderItems.quantity] = item.quantity
                it[OrderItems.unitPrice] = item.unitPrice
            }
        }

        return item
    }

    // READ: Retrieve items belonging to an order
    fun findByOrderId(orderId: UUID): List<OrderItem> {
        return transaction {
            OrderItems.selectAll()
                .where { OrderItems.orderId eq orderId }
                .map { row ->
                    OrderItem(
                        id = row[OrderItems.id],
                        orderId = row[OrderItems.orderId],
                        productId = row[OrderItems.productId],
                        quantity = row[OrderItems.quantity],
                        unitPrice = row[OrderItems.unitPrice]
                    )
                }
        }
    }
}