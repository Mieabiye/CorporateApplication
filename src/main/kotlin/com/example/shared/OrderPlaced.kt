package com.example.shared

import java.util.UUID

data class OrderPlaced(
    val orderId: UUID,
    val customerId: UUID
)