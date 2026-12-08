package com.cst438.team6.project3.auth

import com.cst438.team6.project3.service.AppTokenService
import com.cst438.team6.project3.user.UserRepository
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@Profile("e2e")
class TestAuthController(
    private val userRepository: UserRepository,
    private val appTokenService: AppTokenService
) {

    @PostMapping("/test/token")
    fun tokenFor(
        @RequestParam email: String
    ): AuthResponse {
        val user = userRepository
            .findByEmailIgnoreCase(email)
            ?: throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Seeded E2E user not found."
            )

        return AuthResponse(
            token = appTokenService.issueFor(user),
            user = UserResponse.from(user)
        )
    }
}