package com.example.orders.domain

import java.math.BigDecimal
import java.util.UUID

data class OrderItem(
    val id: UUID = UUID.randomUUID(),
    val productId: UUID,
    val quantity: Int,
    val unitPrice: BigDecimal
) {
    init {
        require(quantity > 0) {
            "Order item quantity must be greater than zero"
        }

        require(unitPrice > BigDecimal.ZERO) {
            "Order item price must be greater than zero"
        }
    }

    fun getSubtotal(): BigDecimal {
        return unitPrice.multiply(BigDecimal(quantity))
    }
}