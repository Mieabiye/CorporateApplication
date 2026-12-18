package org.example.security

object JwtConfig {

    const val ISSUER = "corporate-application"
    const val AUDIENCE = "corporate-application-users"
    const val REALM = "Corporate Application API"

    const val EXPIRATION_TIME = 3_600_000L // 1 hour

    fun secret(): String {
        val secret = System.getenv("JWT_SECRET")
            ?: error("JWT_SECRET environment variable is not configured")

        require(secret.length >= 32) {
            "JWT_SECRET must contain at least 32 characters"
        }

        return secret
    }
}