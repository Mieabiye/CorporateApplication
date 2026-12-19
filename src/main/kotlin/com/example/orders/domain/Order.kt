package com.example.orders.domain

import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

data class Order(
    val id: UUID = UUID.randomUUID(),
    val customerId: UUID,
    val items: List<OrderItem>,
    var status: OrderStatus = OrderStatus.PENDING,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    var version: Int = 0
) {
    init {
        require(items.isNotEmpty()) {
            "An order must contain at least one item"
        }
    }

    fun getTotal(): BigDecimal {
        return items.fold(BigDecimal.ZERO) { total, item ->
            total.add(item.getSubtotal())
        }
    }

    fun confirm() {
        require(status != OrderStatus.CANCELLED) {
            "A cancelled order cannot be confirmed"
        }
        status = OrderStatus.CONFIRMED
    }

    fun cancel() {
        require(status != OrderStatus.SHIPPED) {
            "A shipped order cannot be cancelled"
        }
        status = OrderStatus.CANCELLED
    }
}