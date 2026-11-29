package com.cst438.team6.project3.user

import com.cst438.team6.project3.TestcontainersConfiguration
import com.cst438.team6.project3.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import java.util.UUID

@SpringBootTest
@Import(TestcontainersConfiguration::class)
class AdminUserControllerTest(
    @Autowired context: WebApplicationContext
) {

    @MockitoBean
    private lateinit var userService: UserService

    private val mockMvc: MockMvc = MockMvcBuilders
        .webAppContextSetup(context)
        .apply<
                org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
                >(
            springSecurity()
        )
        .build()

    @Test
    fun `admin can retrieve users`() {
        val userId = UUID.randomUUID()

        `when`(
            userService.getAllUsers()
        ).thenReturn(
            listOf(
                AdminUserResponse(
                    id = userId,
                    username = "user",
                    email = "user@example.com",
                    role = UserRole.USER
                )
            )
        )

        mockMvc.perform(
            get("/api/admin/users")
                .with(
                    jwt()
                        .jwt { token ->
                            token.claim(
                                "roles",
                                listOf("ADMIN")
                            )
                        }
                        .authorities {
                            listOf(
                                org.springframework.security.core.authority
                                    .SimpleGrantedAuthority(
                                        "ROLE_ADMIN"
                                    )
                            )
                        }
                )
        )
            .andExpect(status().isOk)
            .andExpect(
                jsonPath("$[0].id").value(userId.toString())
            )
            .andExpect(
                jsonPath("$[0].username").value("user")
            )
            .andExpect(
                jsonPath("$[0].role").value("USER")
            )
        verify(userService).getAllUsers()
    }

    @Test
    fun `retrieving users without authentication returns 401`() {
        mockMvc.perform(
            get("/api/admin/users")
        )
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `regular user cannot retrieve users`() {
        mockMvc.perform(
            get("/api/admin/users")
                .with(
                    jwt()
                        .authorities {
                            listOf(
                                org.springframework.security.core.authority
                                    .SimpleGrantedAuthority("ROLE_USER")
                            )
                        }
                )
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `admin can grant admin role`() {
        val userId = UUID.randomUUID()
        `when`(
            userService.updateUserRole(
                userId,
                UpdateUserRoleRequest(
                    role = UserRole.ADMIN
                )
            )
        ).thenReturn(
            AdminUserResponse(
                id = userId,
                username = "user",
                email = "user@example.com",
                role = UserRole.ADMIN
            )
        )

        mockMvc.perform(
            patch(
                "/api/admin/users/{userId}/role",
                userId
            )
                .with(
                    jwt()
                        .authorities {
                            listOf(
                                org.springframework.security.core.authority
                                    .SimpleGrantedAuthority("ROLE_ADMIN")
                            )
                        }
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"role": "ADMIN"}""".trimIndent())
        )
            .andExpect(status().isOk)
            .andExpect(
                jsonPath("$.id")
                    .value(userId.toString())
            )
            .andExpect(
                jsonPath("$.role")
                    .value("ADMIN")
            )

        verify(userService)
            .updateUserRole(
                userId,
                UpdateUserRoleRequest(
                    role = UserRole.ADMIN
                )
            )
    }

    @Test
    fun `admin can revoke admin role`() {
        val userId = UUID.randomUUID()

        `when`(
            userService.updateUserRole(
                userId,
                UpdateUserRoleRequest(
                    role = UserRole.USER
                )
            )
        ).thenReturn(
            AdminUserResponse(
                id = userId,
                username = "admin-user",
                email = "admin-user@example.com",
                role = UserRole.USER
            )
        )

        mockMvc.perform(
            patch(
                "/api/admin/users/{userId}/role",
                userId
            )
                .with(
                    jwt()
                        .authorities {
                            listOf(
                                org.springframework.security.core.authority
                                    .SimpleGrantedAuthority("ROLE_ADMIN")
                            )
                        }
                )
                .contentType(
                    MediaType.APPLICATION_JSON
                )
                .content("""{"role": "USER"}""".trimIndent())
        )
            .andExpect(status().isOk)
            .andExpect(
                jsonPath("$.role").value("USER")
            )
    }

    @Test
    fun `regular user cannot change another user role`() {
        val userId = UUID.randomUUID()

        mockMvc.perform(
            patch(
                "/api/admin/users/{userId}/role",
                userId
            )
                .with(
                    jwt()
                        .authorities {
                            listOf(
                                org.springframework.security.core.authority
                                    .SimpleGrantedAuthority("ROLE_USER")
                            )
                        }
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"role": "ADMIN"}""".trimIndent()
                )
        )
            .andExpect(status().isForbidden)
    }
}