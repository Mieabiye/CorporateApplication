package com.example.orders.application

data class LoginRequest(
    val username: String,
    val password: String
)

data class LoginResponse(
    val token: String
)