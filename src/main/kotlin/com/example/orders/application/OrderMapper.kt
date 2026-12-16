package com.example.orders.application

import com.example.orders.domain.Order

fun Order.toResponse(): OrderResponse {
    return OrderResponse(
        id = id.toString(),
        customerId = customerId.toString(),
        status = status.name,
        total = getTotal(),
        items = items.map { item ->
            OrderItemResponse(
                id = item.id.toString(),
                productId = item.productId.toString(),
                quantity = item.quantity,
                unitPrice = item.unitPrice,
                subtotal = item.getSubtotal()
            )
        },
        createdAt = createdAt.toString()
    )
}