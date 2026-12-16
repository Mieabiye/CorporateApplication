package com.example.orders.application

import java.util.UUID

fun validateCreateOrder(request: CreateOrderRequest): List<String> {
    val errors = mutableListOf<String>()

    try {
        UUID.fromString(request.customerId)
    } catch (e: IllegalArgumentException) {
        errors.add("Customer ID must be a valid UUID")
    }

    if (request.items.isEmpty()) {
        errors.add("An order must contain at least one item")
    }

    request.items.forEachIndexed { index, item ->

        try {
            UUID.fromString(item.productId)
        } catch (e: IllegalArgumentException) {
            errors.add("Item ${index + 1}: Product ID must be a valid UUID")
        }

        if (item.quantity <= 0) {
            errors.add("Item ${index + 1}: Quantity must be greater than zero")
        }

        if (item.unitPrice <= java.math.BigDecimal.ZERO) {
            errors.add("Item ${index + 1}: Unit price must be greater than zero")
        }
    }

    return errors
}