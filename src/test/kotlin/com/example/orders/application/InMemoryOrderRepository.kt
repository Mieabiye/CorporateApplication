package com.example.orders.application

import com.example.orders.domain.Order
import com.example.orders.domain.OrderRepository
import com.example.orders.domain.OrderStatus
import java.util.UUID

class InMemoryOrderRepository : OrderRepository {

    private val orders = mutableMapOf<UUID, Order>()

    override fun save(order: Order): Order {
        orders[order.id] = order
        return order
    }

    override fun findById(id: UUID): Order? {
        return orders[id]
    }

    override fun findPendingOrders(): List<Order> {
        return orders.values.filter {
            it.status == OrderStatus.PENDING
        }
    }

    override fun findAll(): List<Order> {
        return orders.values.toList()
    }

    override fun findByStatus(status: OrderStatus): List<Order> {
        return orders.values.filter {
            it.status == status
        }
    }
}