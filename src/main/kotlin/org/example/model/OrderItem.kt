package org.example.model

import java.math.BigDecimal
import java.util.UUID

data class OrderItem(
    val id: UUID,
    val orderId: UUID,
    val productId: UUID,
    val quantity: Int,
    val unitPrice: BigDecimal
) {
    init {
        require(quantity > 0) {
            "Quantity must be greater than zero"
        }

        require(unitPrice > BigDecimal.ZERO) {
            "Unit price must be greater than zero"
        }
    }

    fun getSubtotal(): BigDecimal {
        return unitPrice.multiply(BigDecimal.valueOf(quantity.toLong()))
    }
}