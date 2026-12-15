package org.example.model

import java.util.UUID

data class Customer(
    val id: UUID,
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