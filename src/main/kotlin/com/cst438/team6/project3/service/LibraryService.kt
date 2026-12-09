
package com.cst438.team6.project3.service

import com.cst438.team6.project3.library.CreateLibraryEntryRequest
import com.cst438.team6.project3.library.LibraryEntry
import com.cst438.team6.project3.library.LibraryEntryRepository
import com.cst438.team6.project3.library.LibraryEntryResponse
import com.cst438.team6.project3.library.LibraryStatus
import com.cst438.team6.project3.library.PaginatedLibraryResponse
import com.cst438.team6.project3.library.UpdateLibraryEntryRequest
import com.cst438.team6.project3.title.TitleRepository
import com.cst438.team6.project3.user.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class LibraryService(
    private val libraryEntryRepository: LibraryEntryRepository,
    private val userRepository: UserRepository,
    private val titleRepository: TitleRepository
) {
    @Transactional(readOnly = true)
    fun findAllForUser(
        authenticatedUserId: UUID,
        status: LibraryStatus? = null,
        page: Int = 0,
        size: Int = 5
    ): PaginatedLibraryResponse {
        if (page < 0) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Page must be zero or greater."
            )
        }
        if (size !in 1..100) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Size must be between 1 and 100."
            )
        }

        val pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Direction.DESC, "id")
        )

        val entries = if (status == null) {
            libraryEntryRepository.findAllByUser_Id(
                authenticatedUserId,
                pageable
            )
        } else {
            libraryEntryRepository.findAllByUser_IdAndStatus(
                authenticatedUserId,
                status,
                pageable
            )
        }

        return PaginatedLibraryResponse(
            content = entries.content.map(LibraryEntryResponse::from),
            page = entries.number,
            size = entries.size,
            totalElements = entries.totalElements,
            totalPages = entries.totalPages,
            first = entries.isFirst,
            last = entries.isLast
        )
    }

    // Keep the existing functionality for adding titles.
    @Transactional
    fun create(
        authenticatedUserId: UUID,
        request: CreateLibraryEntryRequest
    ): LibraryEntryResponse {
        val user = userRepository.findById(authenticatedUserId).orElseThrow {
            ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authenticated user no longer exists."
            )
        }

        val title = titleRepository.findById(request.titleId).orElseThrow {
            ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "title ${request.titleId} was not found"
            )
        }

        if (!request.status.supports(title.mediaType)) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "${request.status} is not valid for ${title.mediaType}"
            )
        }

        if (
            libraryEntryRepository.existsByUser_IdAndTitle_Id(
                authenticatedUserId,
                request.titleId
            )
        ) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "title ${request.titleId} is already in the user's library"
            )
        }

        val entry = libraryEntryRepository.save(
            LibraryEntry(
                user = user,
                title = title,
                status = request.status,
                progress = 0
            )
        )

        return LibraryEntryResponse.from(entry)
    }

    // Update only a library entry owned by the signed-in user.
    @Transactional
    fun update(
        authenticatedUserId: UUID,
        entryId: Long,
        request: UpdateLibraryEntryRequest
    ): LibraryEntryResponse {
        val entry = libraryEntryRepository.findByIdAndUser_Id(
            entryId,
            authenticatedUserId
        ) ?: throw ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Library entry not found."
        )

        // Anime and manga have different allowed statuses.
        if (!request.status.supports(entry.title.mediaType)) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This status is not valid for ${entry.title.mediaType}."
            )
        }

        // Progress cannot be negative.
        if (request.progress < 0) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Progress cannot be negative."
            )
        }

        // Progress cannot exceed the known episode or chapter total.
        val total = entry.title.total
        if (total != null && request.progress > total) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Progress cannot exceed the total of $total."
            )
        }

        // Rating is optional, but must be between 0 and 10.
        if (request.rating != null && request.rating !in 0..10) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Rating must be between 0 and 10."
            )
        }

        entry.status = request.status
        entry.progress = request.progress
        entry.rating = request.rating

        // Save the changes and return the updated entry.
        val savedEntry = libraryEntryRepository.save(entry)
        return LibraryEntryResponse.from(savedEntry)
    }

    @Transactional
    fun delete(
        authenticatedUserId: UUID,
        entryId: Long
    ) {
        val entry = libraryEntryRepository.findByIdAndUser_Id(
            entryId,
            authenticatedUserId
        ) ?: throw ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Library entry not found."
        )

        libraryEntryRepository.delete(entry)
    }
}
