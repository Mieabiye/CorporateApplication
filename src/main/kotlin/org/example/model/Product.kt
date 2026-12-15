package org.example.model

import java.math.BigDecimal
import java.util.UUID

data class Product(
    val id: UUID,
    val name: String,
    val price: BigDecimal
) {
    init {
        require(name.isNotBlank()) {
            "Product name cannot be empty"
        }

        require(price > BigDecimal.ZERO) {
            "Product price must be greater than zero"
        }
    }
}