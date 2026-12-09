
package com.cst438.team6.project3.library

import com.cst438.team6.project3.service.LibraryService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@RestController
@RequestMapping("/api/library")
class LibraryController(
    private val libraryService: LibraryService
) {
    @GetMapping
    fun getEntries(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestParam(required = false) status: LibraryStatus?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "5") size: Int
    ): PaginatedLibraryResponse {
        return libraryService.findAllForUser(
            getUserId(jwt),
            status,
            page,
            size
        )
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createEntry(
        @AuthenticationPrincipal jwt: Jwt,
        @RequestBody request: CreateLibraryEntryRequest
    ): LibraryEntryResponse {
        return libraryService.create(
            getUserId(jwt),
            request
        )
    }

    // Update an existing entry belonging to the signed-in user.
    @PatchMapping("/{id}")
    fun updateEntry(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: Long,
        @RequestBody request: UpdateLibraryEntryRequest
    ): LibraryEntryResponse {
        return libraryService.update(
            getUserId(jwt),
            id,
            request
        )
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteEntry(
        @AuthenticationPrincipal jwt: Jwt,
        @PathVariable id: Long
    ) {
        libraryService.delete(getUserId(jwt), id)
    }

    // Read the user ID from the authentication token.
    private fun getUserId(jwt: Jwt): UUID {
        return try {
            UUID.fromString(jwt.subject)
        } catch (_: IllegalArgumentException) {
            throw ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Token subject is not a valid user ID."
            )
        }
    }
}
