package com.cst438.team6.project3.library

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.util.UUID

interface LibraryEntryRepository : JpaRepository<LibraryEntry, Long> {

    fun findAllByUser_Id(
        userId: UUID,
        pageable: Pageable
    ): Page<LibraryEntry>

    // Retrieve only the signed-in user's entries matching a tracking status.
    fun findAllByUser_IdAndStatus(
        userId: UUID,
        status: LibraryStatus,
        pageable: Pageable
    ): Page<LibraryEntry>

    fun existsByUser_IdAndTitle_Id(
        userId: UUID,
        titleId: Long
    ): Boolean

    // Find an entry only if it belongs to the signed-in user.
    fun findByIdAndUser_Id(
        id: Long,
        userId: UUID
    ): LibraryEntry?

    fun deleteByUser_Id(userId: UUID)
}
