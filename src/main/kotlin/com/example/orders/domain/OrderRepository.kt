package com.example.orders.domain

import java.util.UUID

interface OrderRepository {

    fun save(order: Order): Order

    fun findById(id: UUID): Order?

    fun findPendingOrders(): List<Order>

    fun findAll(): List<Order>

    fun findByStatus(status: OrderStatus): List<Order>
}