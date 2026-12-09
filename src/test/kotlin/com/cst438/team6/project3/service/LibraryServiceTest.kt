
package com.cst438.team6.project3.service

import com.cst438.team6.project3.library.CreateLibraryEntryRequest
import com.cst438.team6.project3.library.LibraryEntry
import com.cst438.team6.project3.library.LibraryEntryRepository
import com.cst438.team6.project3.library.LibraryStatus
import com.cst438.team6.project3.library.UpdateLibraryEntryRequest
import com.cst438.team6.project3.title.MediaType
import com.cst438.team6.project3.title.Title
import com.cst438.team6.project3.title.TitleRepository
import com.cst438.team6.project3.user.User
import com.cst438.team6.project3.user.UserRepository
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.util.Optional
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LibraryServiceTest {
    private val libraryEntryRepository =
        mock(LibraryEntryRepository::class.java)
    private val userRepository = mock(UserRepository::class.java)
    private val titleRepository = mock(TitleRepository::class.java)

    private val libraryService = LibraryService(
        libraryEntryRepository,
        userRepository,
        titleRepository
    )

    private val userId = UUID.randomUUID()

    private val user = User(
        username = "emiliano",
        email = "emiliano@example.com",
        id = userId
    )

    private val anime = Title(
        title = "Cowboy Bebop",
        mediaType = MediaType.ANIME,
        id = 7,
        total = 26
    )

    // Create an existing library entry for update tests.
    private fun existingEntry(): LibraryEntry {
        return LibraryEntry(
            user = user,
            title = anime,
            status = LibraryStatus.WATCHING,
            progress = 3,
            rating = null,
            id = 12
        )
    }

    // Make the mock repository return an entry owned by this user.
    private fun mockOwnedEntry(entry: LibraryEntry) {
        `when`(
            libraryEntryRepository.findByIdAndUser_Id(
                entry.id,
                userId
            )
        ).thenReturn(entry)

        `when`(
            libraryEntryRepository.save(
                any(LibraryEntry::class.java)
            )
        ).thenAnswer { invocation ->
            invocation.getArgument<LibraryEntry>(0)
        }
    }

    // Existing create tests.

    @Test
    fun `find all returns the signed in users library entries`() {
        val entry = existingEntry()
        val pageable = PageRequest.of(
            0,
            5,
            Sort.by(Sort.Direction.DESC, "id")
        )
        `when`(
            libraryEntryRepository
                .findAllByUser_Id(userId, pageable)
        ).thenReturn(PageImpl(listOf(entry), pageable, 1))

        val result = libraryService.findAllForUser(userId)

        assertEquals(1, result.content.size)
        assertEquals(entry.id, result.content.single().id)
        assertEquals(anime.id, result.content.single().titleId)
        assertEquals("Cowboy Bebop", result.content.single().title)
        assertEquals(0, result.page)
        assertEquals(5, result.size)
        assertEquals(1, result.totalElements)
        assertEquals(1, result.totalPages)
        assertEquals(true, result.first)
        assertEquals(true, result.last)
        verify(libraryEntryRepository)
            .findAllByUser_Id(userId, pageable)
    }

    @Test
    fun `find all rejects a negative page`() {
        val exception = assertThrows<ResponseStatusException> {
            libraryService.findAllForUser(userId, page = -1)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(libraryEntryRepository)
    }

    @Test
    fun `find all rejects a size above the maximum`() {
        val exception = assertThrows<ResponseStatusException> {
            libraryService.findAllForUser(userId, size = 101)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifyNoInteractions(libraryEntryRepository)
    }

    @Test
    fun `create saves an owned entry with progress zero`() {
        `when`(userRepository.findById(userId))
            .thenReturn(Optional.of(user))
        `when`(titleRepository.findById(anime.id))
            .thenReturn(Optional.of(anime))
        `when`(
            libraryEntryRepository.existsByUser_IdAndTitle_Id(
                userId,
                anime.id
            )
        ).thenReturn(false)

        `when`(
            libraryEntryRepository.save(
                any(LibraryEntry::class.java)
            )
        ).thenAnswer { invocation ->
            invocation.getArgument<LibraryEntry>(0).apply {
                id = 12
            }
        }

        val result = libraryService.create(
            userId,
            CreateLibraryEntryRequest(
                titleId = anime.id,
                status = LibraryStatus.WATCHING
            )
        )

        assertEquals(12, result.id)
        assertEquals(anime.id, result.titleId)
        assertEquals("Cowboy Bebop", result.title)
        assertEquals(MediaType.ANIME, result.mediaType)
        assertEquals(LibraryStatus.WATCHING, result.status)
        assertEquals(0, result.progress)
        assertEquals(26, result.total)
        assertNull(result.rating)
    }

    @Test
    fun `create rejects a token for a missing user`() {
        `when`(userRepository.findById(userId))
            .thenReturn(Optional.empty())

        val exception = assertThrows<ResponseStatusException> {
            libraryService.create(
                userId,
                CreateLibraryEntryRequest(
                    7,
                    LibraryStatus.WATCHING
                )
            )
        }

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            exception.statusCode
        )
        verify(titleRepository, never()).findById(7)
    }

    @Test
    fun `create rejects an unknown title`() {
        `when`(userRepository.findById(userId))
            .thenReturn(Optional.of(user))
        `when`(titleRepository.findById(99))
            .thenReturn(Optional.empty())

        val exception = assertThrows<ResponseStatusException> {
            libraryService.create(
                userId,
                CreateLibraryEntryRequest(
                    99,
                    LibraryStatus.WATCHING
                )
            )
        }

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.statusCode
        )
    }

    @Test
    fun `create rejects an anime reading status`() {
        `when`(userRepository.findById(userId))
            .thenReturn(Optional.of(user))
        `when`(titleRepository.findById(anime.id))
            .thenReturn(Optional.of(anime))

        val exception = assertThrows<ResponseStatusException> {
            libraryService.create(
                userId,
                CreateLibraryEntryRequest(
                    anime.id,
                    LibraryStatus.READING
                )
            )
        }

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.statusCode
        )
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    @Test
    fun `create rejects a duplicate title for the same user`() {
        `when`(userRepository.findById(userId))
            .thenReturn(Optional.of(user))
        `when`(titleRepository.findById(anime.id))
            .thenReturn(Optional.of(anime))
        `when`(
            libraryEntryRepository.existsByUser_IdAndTitle_Id(
                userId,
                anime.id
            )
        ).thenReturn(true)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.create(
                userId,
                CreateLibraryEntryRequest(
                    anime.id,
                    LibraryStatus.WATCHING
                )
            )
        }

        assertEquals(
            HttpStatus.CONFLICT,
            exception.statusCode
        )
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    // New update tests for Issue #17.

    @Test
    fun `update saves status progress and rating`() {
        val entry = existingEntry()
        mockOwnedEntry(entry)

        val result = libraryService.update(
            userId,
            entry.id,
            UpdateLibraryEntryRequest(
                status = LibraryStatus.COMPLETED,
                progress = 26,
                rating = 9
            )
        )

        assertEquals(LibraryStatus.COMPLETED, result.status)
        assertEquals(26, result.progress)
        assertEquals(9, result.rating)
        assertEquals(entry.id, result.id)

        verify(libraryEntryRepository).save(entry)
    }

    @Test
    fun `update accepts a null rating`() {
        val entry = existingEntry()
        entry.rating = 8
        mockOwnedEntry(entry)

        val result = libraryService.update(
            userId,
            entry.id,
            UpdateLibraryEntryRequest(
                status = LibraryStatus.WATCHING,
                progress = 10,
                rating = null
            )
        )

        assertEquals(10, result.progress)
        assertNull(result.rating)
    }

    @Test
    fun `update rejects negative progress`() {
        val entry = existingEntry()
        mockOwnedEntry(entry)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.update(
                userId,
                entry.id,
                UpdateLibraryEntryRequest(
                    LibraryStatus.WATCHING,
                    -1,
                    5
                )
            )
        }

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.statusCode
        )
        assertEquals(3, entry.progress)
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    @Test
    fun `update rejects progress above total`() {
        val entry = existingEntry()
        mockOwnedEntry(entry)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.update(
                userId,
                entry.id,
                UpdateLibraryEntryRequest(
                    LibraryStatus.WATCHING,
                    27,
                    5
                )
            )
        }

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.statusCode
        )
        assertEquals(3, entry.progress)
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    @Test
    fun `update rejects rating outside zero to ten`() {
        val entry = existingEntry()
        mockOwnedEntry(entry)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.update(
                userId,
                entry.id,
                UpdateLibraryEntryRequest(
                    LibraryStatus.WATCHING,
                    12,
                    11
                )
            )
        }

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.statusCode
        )
        assertNull(entry.rating)
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    @Test
    fun `update rejects anime with manga only status`() {
        val entry = existingEntry()
        mockOwnedEntry(entry)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.update(
                userId,
                entry.id,
                UpdateLibraryEntryRequest(
                    LibraryStatus.READING,
                    12,
                    8
                )
            )
        }

        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.statusCode
        )
        assertEquals(LibraryStatus.WATCHING, entry.status)
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    @Test
    fun `update cannot change another users entry`() {
        val otherUserId = UUID.randomUUID()

        // The repository does not return an entry owned by someone else.
        `when`(
            libraryEntryRepository.findByIdAndUser_Id(
                12,
                otherUserId
            )
        ).thenReturn(null)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.update(
                otherUserId,
                12,
                UpdateLibraryEntryRequest(
                    LibraryStatus.COMPLETED,
                    26,
                    10
                )
            )
        }

        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.statusCode
        )
        verify(libraryEntryRepository, never())
            .save(any(LibraryEntry::class.java))
    }

    @Test
    fun `delete removes an entry owned by the signed in user`() {
        val entry = existingEntry()
        `when`(
            libraryEntryRepository.findByIdAndUser_Id(entry.id, userId)
        ).thenReturn(entry)

        libraryService.delete(userId, entry.id)

        verify(libraryEntryRepository).delete(entry)
    }

    @Test
    fun `delete cannot remove another users entry`() {
        val otherUserId = UUID.randomUUID()
        `when`(
            libraryEntryRepository.findByIdAndUser_Id(12, otherUserId)
        ).thenReturn(null)

        val exception = assertThrows<ResponseStatusException> {
            libraryService.delete(otherUserId, 12)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        verify(libraryEntryRepository, never())
            .delete(any(LibraryEntry::class.java))
    }
}
