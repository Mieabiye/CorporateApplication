package com.example.orders.application

import java.math.BigDecimal

data class CreateOrderRequest(
    val customerId: String,
    val items: List<CreateOrderItemRequest>
)

data class CreateOrderItemRequest(
    val productId: String,
    val quantity: Int,
    val unitPrice: BigDecimal
)

data class OrderResponse(
    val id: String,
    val customerId: String,
    val status: String,
    val total: BigDecimal,
    val items: List<OrderItemResponse>,
    val createdAt: String
)

data class OrderItemResponse(
    val id: String,
    val productId: String,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val subtotal: BigDecimal
)

data class ErrorResponse(
    val error: String,
    val details: List<String> = emptyList()
)

data class UpdateOrderStatusRequest(
    val status: String
)