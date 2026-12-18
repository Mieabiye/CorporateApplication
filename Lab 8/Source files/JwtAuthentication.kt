package org.example.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import java.util.UUID

fun Application.configureJwtAuthentication() {

    install(Authentication) {

        jwt("auth-jwt") {

            realm = JwtConfig.REALM

            verifier(
                JWT.require(
                    Algorithm.HMAC256(JwtConfig.secret())
                )
                    .withIssuer(JwtConfig.ISSUER)
                    .withAudience(JwtConfig.AUDIENCE)
                    .build()
            )

            validate { credential ->

                val userId = credential.payload
                    .getClaim("userId")
                    .asString()

                val username = credential.payload
                    .getClaim("username")
                    .asString()

                val role = credential.payload
                    .getClaim("role")
                    .asString()

                val validUserId = try {
                    UUID.fromString(userId)
                    true
                } catch (e: Exception) {
                    false
                }

                if (
                    validUserId &&
                    !username.isNullOrBlank() &&
                    role in setOf("ADMIN", "CLERK")
                ) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }

            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    mapOf(
                        "error" to "Invalid or expired authentication token"
                    )
                )
            }
        }
    }
}