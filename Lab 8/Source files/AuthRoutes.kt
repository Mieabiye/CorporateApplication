package com.exmple.api

import com.example.orders.application.LoginRequest
import com.example.orders.application.LoginResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.example.repository.UserRepository
import org.example.security.AuthService
import org.example.security.JwtService

fun Application.configureAuthRoutes() {

    val authService = AuthService(
        userRepository = UserRepository(),
        jwtService = JwtService()
    )

    routing {
        post("/api/v1/auth/login") {

            val request = call.receive<LoginRequest>()

            if (
                request.username.isBlank() ||
                request.password.isBlank()
            ) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    mapOf("error" to "Username and password are required")
                )
                return@post
            }

            val token = authService.login(
                username = request.username,
                password = request.password
            )

            if (token == null) {
                call.respond(
                    HttpStatusCode.Unauthorized,
                    mapOf("error" to "Invalid username or password")
                )
            } else {
                call.respond(
                    HttpStatusCode.OK,
                    LoginResponse(token)
                )
            }
        }
    }
}