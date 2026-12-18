package org.example.security

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import org.example.repository.UserRecord
import java.util.Date

class JwtService {

    private val algorithm: Algorithm by lazy {
        Algorithm.HMAC256(JwtConfig.secret())
    }

    fun generateToken(user: UserRecord): String {

        val now = System.currentTimeMillis()

        return JWT.create()
            .withIssuer(JwtConfig.ISSUER)
            .withAudience(JwtConfig.AUDIENCE)
            .withClaim("userId", user.id.toString())
            .withClaim("username", user.username)
            .withClaim("role", user.role)
            .withIssuedAt(Date(now))
            .withExpiresAt(
                Date(now + JwtConfig.EXPIRATION_TIME)
            )
            .sign(algorithm)
    }
}