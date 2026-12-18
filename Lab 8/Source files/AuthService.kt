package org.example.security

import org.example.repository.UserRepository
import org.mindrot.jbcrypt.BCrypt

class AuthService(
    private val userRepository: UserRepository,
    private val jwtService: JwtService
) {

    fun login(username: String, password: String): String? {

        val user = userRepository.findByUsername(username)
            ?: return null

        val passwordMatches = BCrypt.checkpw(
            password,
            user.passwordHash
        )

        if (!passwordMatches) {
            return null
        }

        return jwtService.generateToken(user)
    }
}