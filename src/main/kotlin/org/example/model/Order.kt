package org.example.model

import java.time.LocalDateTime
import java.util.UUID

data class Order(
    val id: UUID,
    val customerId: UUID,
    val items: List<OrderItem>,
    val status: OrderStatus,
    val createdAt: LocalDateTime = LocalDateTime.now()
) {
    init {
        require(items.isNotEmpty()) {
            "An order must contain at least one item"
        }
    }

    fun getTotal(): java.math.BigDecimal {
        return items.fold(java.math.BigDecimal.ZERO) { total, item ->
            total.add(item.getSubtotal())
        }
    }
}