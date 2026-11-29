package com.cst438.team6.project3.user

import java.util.UUID

data class AdminUserResponse(
    val id: UUID,
    val username: String,
    val email: String,
    val role: UserRole
) {
    companion object {
        fun from(user: User): AdminUserResponse {
            return AdminUserResponse(
                id = requireNotNull(user.id),
                username = user.username,
                email = user.email,
                role = user.role
            )
        }
    }
}

data class UpdateUserRoleRequest(val role: UserRole)