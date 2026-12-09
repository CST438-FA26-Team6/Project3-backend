
package com.cst438.team6.project3.library

import com.cst438.team6.project3.TestcontainersConfiguration
import com.cst438.team6.project3.service.AppTokenService
import com.cst438.team6.project3.title.MediaType
import com.cst438.team6.project3.title.Title
import com.cst438.team6.project3.title.TitleRepository
import com.cst438.team6.project3.user.User
import com.cst438.team6.project3.user.UserRepository
import io.restassured.RestAssured
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals
import kotlin.test.assertNull

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@Import(TestcontainersConfiguration::class)
class LibraryControllerIntegrationTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var libraryEntryRepository: LibraryEntryRepository

    @Autowired
    private lateinit var userRepository: UserRepository

    @Autowired
    private lateinit var titleRepository: TitleRepository

    @Autowired
    private lateinit var appTokenService: AppTokenService

    private lateinit var user: User
    private lateinit var anime: Title
    private lateinit var token: String

    @BeforeEach
    fun setUp() {
        RestAssured.baseURI = "http://localhost"
        RestAssured.port = port

        libraryEntryRepository.deleteAll()
        userRepository.deleteAll()
        titleRepository.deleteAll()

        user = userRepository.save(
            User(
                username = "emiliano",
                email = "emiliano@example.com"
            )
        )

        anime = titleRepository.save(
            Title(
                title = "Cowboy Bebop",
                mediaType = MediaType.ANIME,
                total = 26
            )
        )

        token = appTokenService.issueFor(user)
    }

    @AfterEach
    fun tearDown() {
        libraryEntryRepository.deleteAll()
    }

    // Create a saved entry for PATCH tests.
    private fun createSavedEntry(): LibraryEntry {
        return libraryEntryRepository.save(
            LibraryEntry(
                user = user,
                title = anime,
                status = LibraryStatus.WATCHING,
                progress = 3,
                rating = null
            )
        )
    }

    // Existing POST tests.

    // New GET status-filter tests for Issue #18.

    @Test
    fun `filtering library returns only entries with selected status`() {
        val watchingEntry = createSavedEntry()

        val completedTitle = titleRepository.save(
            Title(
                title = "Death Note",
                mediaType = MediaType.ANIME,
                total = 37
            )
        )

        libraryEntryRepository.save(
            LibraryEntry(
                user = user,
                title = completedTitle,
                status = LibraryStatus.COMPLETED,
                progress = 37,
                rating = 9
            )
        )

        given()
            .auth()
            .oauth2(token)
            .queryParam("status", "WATCHING")
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(1))
            .body("content[0].id", equalTo(watchingEntry.id.toInt()))
            .body("content[0].status", equalTo("WATCHING"))
            .body("content[0].title", equalTo("Cowboy Bebop"))
    }

    @Test
    fun `filtering library returns empty list when no entries match`() {
        createSavedEntry()

        given()
            .auth()
            .oauth2(token)
            .queryParam("status", "COMPLETED")
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(0))
    }

    @Test
    fun `status filtering never returns another users entries`() {
        val otherUser = userRepository.save(
            User(
                username = "another-user",
                email = "another@example.com"
            )
        )

        libraryEntryRepository.save(
            LibraryEntry(
                user = otherUser,
                title = anime,
                status = LibraryStatus.COMPLETED,
                progress = 26,
                rating = 10
            )
        )

        given()
            .auth()
            .oauth2(token)
            .queryParam("status", "COMPLETED")
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(0))
    }

    @Test
    fun `invalid library status filter returns bad request`() {
        given()
            .auth()
            .oauth2(token)
            .queryParam("status", "INVALID")
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(400)
    }

    @Test
    fun `status filtering requires authentication`() {
        given()
            .queryParam("status", "WATCHING")
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(401)
    }



    @Test
    fun `authenticated user gets only their library entries`() {
        val ownEntry = createSavedEntry()
        val otherUser = userRepository.save(
            User(
                username = "another-user",
                email = "another@example.com"
            )
        )
        libraryEntryRepository.save(
            LibraryEntry(
                user = otherUser,
                title = anime,
                status = LibraryStatus.COMPLETED,
                progress = 26,
                rating = 10
            )
        )

        given()
            .auth()
            .oauth2(token)
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(1))
            .body("content[0].id", equalTo(ownEntry.id.toInt()))
            .body("content[0].titleId", equalTo(anime.id.toInt()))
            .body("content[0].title", equalTo("Cowboy Bebop"))
            .body("content[0].status", equalTo("WATCHING"))
            .body("content[0].progress", equalTo(3))
    }

    @Test
    fun `library entries are returned one requested page at a time`() {
        createSavedEntry()

        listOf("Death Note", "Fullmetal Alchemist").forEach { titleName ->
            val title = titleRepository.save(
                Title(
                    title = titleName,
                    mediaType = MediaType.ANIME,
                    total = 37
                )
            )
            libraryEntryRepository.save(
                LibraryEntry(
                    user = user,
                    title = title,
                    status = LibraryStatus.COMPLETED,
                    progress = 37,
                    rating = 9
                )
            )
        }

        given()
            .auth()
            .oauth2(token)
            .queryParam("page", 0)
            .queryParam("size", 2)
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(2))
            .body("content[0].title", equalTo("Fullmetal Alchemist"))
            .body("page", equalTo(0))
            .body("size", equalTo(2))
            .body("totalElements", equalTo(3))
            .body("totalPages", equalTo(2))
            .body("first", equalTo(true))
            .body("last", equalTo(false))

        given()
            .auth()
            .oauth2(token)
            .queryParam("page", 1)
            .queryParam("size", 2)
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(1))
            .body("content[0].title", equalTo("Cowboy Bebop"))
            .body("page", equalTo(1))
            .body("last", equalTo(true))
    }

    @Test
    fun `invalid pagination parameters return bad request`() {
        given()
            .auth()
            .oauth2(token)
            .queryParam("page", -1)
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(400)

        given()
            .auth()
            .oauth2(token)
            .queryParam("size", 101)
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(400)
    }

    @Test
    fun `authenticated user with no entries gets an empty library`() {
        given()
            .auth()
            .oauth2(token)
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(200)
            .body("content.size()", equalTo(0))
    }

    @Test
    fun `reading a library requires authentication`() {
        given()
            .`when`()
            .get("/api/library")
            .then()
            .statusCode(401)
    }

    @Test
    fun `authenticated user adds a title to their library`() {
        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "titleId": ${anime.id},
                  "status": "WATCHING"
                }
                """.trimIndent()
            )
            .`when`()
            .post("/api/library")
            .then()
            .statusCode(201)
            .body("titleId", equalTo(anime.id.toInt()))
            .body("title", equalTo("Cowboy Bebop"))
            .body("mediaType", equalTo("ANIME"))
            .body("status", equalTo("WATCHING"))
            .body("progress", equalTo(0))
            .body("total", equalTo(26))

        val savedEntry = libraryEntryRepository.findAll().single()

        assertEquals(user.id, savedEntry.user.id)
        assertEquals(anime.id, savedEntry.title.id)
        assertEquals(0, savedEntry.progress)
    }

    @Test
    fun `same user cannot add the same title twice`() {
        val requestBody =
            """
            {
              "titleId": ${anime.id},
              "status": "WATCHING"
            }
            """.trimIndent()

        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(requestBody)
            .`when`()
            .post("/api/library")
            .then()
            .statusCode(201)

        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(requestBody)
            .`when`()
            .post("/api/library")
            .then()
            .statusCode(409)
    }

    @Test
    fun `anime cannot be added with a manga-only status`() {
        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "titleId": ${anime.id},
                  "status": "READING"
                }
                """.trimIndent()
            )
            .`when`()
            .post("/api/library")
            .then()
            .statusCode(400)
    }

    @Test
    fun `unknown title returns not found`() {
        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "titleId": 999999,
                  "status": "WATCHING"
                }
                """.trimIndent()
            )
            .`when`()
            .post("/api/library")
            .then()
            .statusCode(404)
    }

    @Test
    fun `library creation requires authentication`() {
        given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "titleId": ${anime.id},
                  "status": "WATCHING"
                }
                """.trimIndent()
            )
            .`when`()
            .post("/api/library")
            .then()
            .statusCode(401)
    }

    // New PATCH tests for Issue #17.

    @Test
    fun `authenticated user updates and saves library entry`() {
        val entry = createSavedEntry()

        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "status": "COMPLETED",
                  "progress": 26,
                  "rating": 9
                }
                """.trimIndent()
            )
            .`when`()
            .patch("/api/library/${entry.id}")
            .then()
            .statusCode(200)
            .body("id", equalTo(entry.id.toInt()))
            .body("status", equalTo("COMPLETED"))
            .body("progress", equalTo(26))
            .body("rating", equalTo(9))
            .body("title", equalTo("Cowboy Bebop"))

        // Read the entry again to verify database persistence.
        val saved = libraryEntryRepository.findById(entry.id).orElseThrow()

        assertEquals(LibraryStatus.COMPLETED, saved.status)
        assertEquals(26, saved.progress)
        assertEquals(9, saved.rating)
    }

    @Test
    fun `user cannot update another users library entry`() {
        val entry = createSavedEntry()

        val otherUser = userRepository.save(
            User(
                username = "another-user",
                email = "another@example.com"
            )
        )

        val otherToken = appTokenService.issueFor(otherUser)

        given()
            .auth()
            .oauth2(otherToken)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "status": "COMPLETED",
                  "progress": 26,
                  "rating": 10
                }
                """.trimIndent()
            )
            .`when`()
            .patch("/api/library/${entry.id}")
            .then()
            .statusCode(404)

        // An unauthorized request must not change the saved data.
        val saved = libraryEntryRepository.findById(entry.id).orElseThrow()

        assertEquals(LibraryStatus.WATCHING, saved.status)
        assertEquals(3, saved.progress)
        assertNull(saved.rating)
    }

    @Test
    fun `library updates require authentication`() {
        val entry = createSavedEntry()

        given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "status": "COMPLETED",
                  "progress": 26,
                  "rating": 9
                }
                """.trimIndent()
            )
            .`when`()
            .patch("/api/library/${entry.id}")
            .then()
            .statusCode(401)
    }

    @Test
    fun `updating an unknown entry returns not found`() {
        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "status": "WATCHING",
                  "progress": 5,
                  "rating": 8
                }
                """.trimIndent()
            )
            .`when`()
            .patch("/api/library/999999")
            .then()
            .statusCode(404)
    }

    @Test
    fun `progress above episode total is rejected`() {
        val entry = createSavedEntry()

        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "status": "WATCHING",
                  "progress": 30,
                  "rating": 8
                }
                """.trimIndent()
            )
            .`when`()
            .patch("/api/library/${entry.id}")
            .then()
            .statusCode(400)

        val saved = libraryEntryRepository.findById(entry.id).orElseThrow()
        assertEquals(3, saved.progress)
    }

    @Test
    fun `invalid rating is rejected`() {
        val entry = createSavedEntry()

        given()
            .auth()
            .oauth2(token)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "status": "WATCHING",
                  "progress": 10,
                  "rating": 15
                }
                """.trimIndent()
            )
            .`when`()
            .patch("/api/library/${entry.id}")
            .then()
            .statusCode(400)

        val saved = libraryEntryRepository.findById(entry.id).orElseThrow()

        assertEquals(3, saved.progress)
        assertNull(saved.rating)
    }

    @Test
    fun `authenticated user removes their library entry`() {
        val entry = createSavedEntry()

        given()
            .auth()
            .oauth2(token)
            .`when`()
            .delete("/api/library/${entry.id}")
            .then()
            .statusCode(204)

        assertEquals(false, libraryEntryRepository.existsById(entry.id))
    }

    @Test
    fun `user cannot remove another users library entry`() {
        val entry = createSavedEntry()
        val otherUser = userRepository.save(
            User(
                username = "another-user",
                email = "another@example.com"
            )
        )
        val otherToken = appTokenService.issueFor(otherUser)

        given()
            .auth()
            .oauth2(otherToken)
            .`when`()
            .delete("/api/library/${entry.id}")
            .then()
            .statusCode(404)

        assertEquals(true, libraryEntryRepository.existsById(entry.id))
    }

    @Test
    fun `removing a library entry requires authentication`() {
        val entry = createSavedEntry()

        given()
            .`when`()
            .delete("/api/library/${entry.id}")
            .then()
            .statusCode(401)

        assertEquals(true, libraryEntryRepository.existsById(entry.id))
    }
}
