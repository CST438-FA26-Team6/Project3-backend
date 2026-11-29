package com.cst438.team6.project3.service

import com.cst438.team6.project3.user.User
import com.cst438.team6.project3.user.UserRepository
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class PasswordAuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) {
    companion object {
        private const val DUMMY_PASSWORD_HASH =
            "\$2y\$10\$7X2uIKaiklHc4LOGLtjWFeRNLYR9kZgJR27Evs6QzZuHKDb/k6/ZG"
    }

    fun authenticate(
        username: String,
        password: String
    ): User {
        val normalizedUsername = username.trim()

        if (normalizedUsername.isBlank() || password.isBlank()) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Username and password are required."
            )
        }

        val user = userRepository
            .findFirstByUsernameIgnoreCaseAndPasswordHashIsNotNull(
                normalizedUsername
            )

        val passwordHash = user?.passwordHash
            ?: DUMMY_PASSWORD_HASH

        if (!passwordEncoder.matches(password, passwordHash) || user == null) {
            throw ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password."
            )
        }

        return user
    }
}
