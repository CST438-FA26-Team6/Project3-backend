package com.cst438.team6.project3.service

import com.cst438.team6.project3.user.User
import com.cst438.team6.project3.user.UserRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.web.server.ResponseStatusException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class PasswordAuthServiceTest {
    private val userRepository = mock(UserRepository::class.java)
    private val passwordEncoder = BCryptPasswordEncoder()
    private val service = PasswordAuthService(
        userRepository,
        passwordEncoder
    )

    @Test
    fun `valid credentials return the password user`() {
        val user = User(
            username = "demo",
            email = "demo@example.com",
            passwordHash = passwordEncoder.encode("demo-password")
        )

        `when`(
            userRepository
                .findFirstByUsernameIgnoreCaseAndPasswordHashIsNotNull(
                    "demo"
                )
        ).thenReturn(user)

        val authenticated = service.authenticate(
            "  demo  ",
            "demo-password"
        )

        assertSame(user, authenticated)
        verify(userRepository)
            .findFirstByUsernameIgnoreCaseAndPasswordHashIsNotNull(
                "demo"
            )
    }

    @Test
    fun `incorrect password returns unauthorized`() {
        val user = User(
            username = "demo",
            email = "demo@example.com",
            passwordHash = passwordEncoder.encode("demo-password")
        )

        `when`(
            userRepository
                .findFirstByUsernameIgnoreCaseAndPasswordHashIsNotNull(
                    "demo"
                )
        ).thenReturn(user)

        val exception = assertFailsWith<ResponseStatusException> {
            service.authenticate("demo", "wrong-password")
        }

        assertEquals(HttpStatus.UNAUTHORIZED, exception.statusCode)
        assertEquals(
            "Invalid username or password.",
            exception.reason
        )
    }

    @Test
    fun `unknown username returns the same unauthorized response`() {
        `when`(
            userRepository
                .findFirstByUsernameIgnoreCaseAndPasswordHashIsNotNull(
                    "unknown"
                )
        ).thenReturn(null)

        val exception = assertFailsWith<ResponseStatusException> {
            service.authenticate("unknown", "demo-password")
        }

        assertEquals(HttpStatus.UNAUTHORIZED, exception.statusCode)
        assertEquals(
            "Invalid username or password.",
            exception.reason
        )
    }

    @Test
    fun `missing credentials return bad request`() {
        val exception = assertFailsWith<ResponseStatusException> {
            service.authenticate(" ", "")
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals(
            "Username and password are required.",
            exception.reason
        )
    }
}
