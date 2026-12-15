package com.example.customers.domain

import java.util.UUID

data class Customer(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val email: String
) {
    init {
        require(name.isNotBlank()) {
            "Customer name cannot be empty"
        }

        require(email.isNotBlank() && email.contains("@")) {
            "A valid email address is required"
        }
    }
}