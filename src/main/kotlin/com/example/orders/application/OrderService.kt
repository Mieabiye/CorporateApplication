package com.example.orders.application

import com.example.orders.domain.Order
import com.example.orders.domain.OrderItem
import com.example.orders.domain.OrderRepository
import com.example.shared.OrderEventBus
import com.example.shared.OrderPlaced
import java.util.UUID

class OrderService(
    private val orderRepository: OrderRepository
) {

    fun placeOrder(
        customerId: UUID,
        items: List<OrderItem>
    ): Order {
        require(items.isNotEmpty()) {
            "An order must contain at least one item"
        }

        val order = Order(
            customerId = customerId,
            items = items
        )

        val savedOrder = orderRepository.save(order)

        OrderEventBus.publish(
            OrderPlaced(
                orderId = savedOrder.id,
                customerId = savedOrder.customerId
            )
        )

        return savedOrder
    }

    fun confirmOrder(orderId: UUID): Order {
        val order = orderRepository.findById(orderId)
            ?: throw IllegalArgumentException("Order not found")

        order.confirm()

        return orderRepository.save(order)
    }

    fun cancelOrder(orderId: UUID): Order {
        val order = orderRepository.findById(orderId)
            ?: throw IllegalArgumentException("Order not found")

        order.cancel()

        return orderRepository.save(order)
    }
}