package com.cst438.team6.project3.user

import com.cst438.team6.project3.TestcontainersConfiguration
import com.cst438.team6.project3.library.LibraryEntryRepository
import com.cst438.team6.project3.service.AppTokenService
import io.restassured.RestAssured
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import kotlin.test.assertEquals

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@Import(TestcontainersConfiguration::class)
class AdminUserApiIntegrationTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var userRepository: UserRepository

    @Autowired
    private lateinit var identityRepository: IdentityRepository

    @Autowired
    private lateinit var libraryEntryRepository: LibraryEntryRepository

    @Autowired
    private lateinit var appTokenService: AppTokenService

    @BeforeEach
    fun setUp() {
        RestAssured.baseURI = "http://localhost"
        RestAssured.port = port
        libraryEntryRepository.deleteAll()
        identityRepository.deleteAll()
        userRepository.deleteAll()
    }

    @Test
    fun `changed role is persisted and enforced on new tokens`() {
        val admin = userRepository.save(
            User(
                username = "admin",
                email = "admin@example.com",
                role = UserRole.ADMIN
            )
        )

        val managedUser = userRepository.save(
            User(
                username = "user",
                email = "user@example.com",
                role = UserRole.USER
            )
        )

        val adminToken =
            appTokenService.issueFor(admin)

        given()
            .auth()
            .oauth2(adminToken)
            .contentType(ContentType.JSON)
            .body("""{"role": "ADMIN"}""".trimIndent())
            .`when`()
            .patch("/api/admin/users/{userId}/role", managedUser.id)
            .then()
            .statusCode(200)
            .body("role", equalTo("ADMIN"))

        val promotedUser = userRepository.findById(managedUser.id!!).orElseThrow()

        assertEquals(UserRole.ADMIN,promotedUser.role)

        val promotedToken = appTokenService.issueFor(promotedUser)

        given()
            .auth()
            .oauth2(promotedToken)
            .`when`()
            .get("/api/admin/users")
            .then()
            .statusCode(200)

        given()
            .auth()
            .oauth2(adminToken)
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "role": "USER"
                }
                """.trimIndent()
            )
            .`when`()
            .patch(
                "/api/admin/users/{userId}/role",
                managedUser.id
            )
            .then()
            .statusCode(200)
            .body("role", equalTo("USER"))

        val revokedUser =
            userRepository.findById(
                managedUser.id!!
            ).orElseThrow()

        assertEquals(
            UserRole.USER,
            revokedUser.role
        )

        val revokedToken =
            appTokenService.issueFor(revokedUser)

        given()
            .auth()
            .oauth2(revokedToken)
            .`when`()
            .get("/api/admin/users")
            .then()
            .statusCode(403)
    }
}