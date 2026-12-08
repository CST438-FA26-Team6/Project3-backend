package com.cst438.team6.project3.auth

import com.cst438.team6.project3.TestcontainersConfiguration
import com.cst438.team6.project3.user.User
import com.cst438.team6.project3.user.UserRepository
import io.restassured.RestAssured
import io.restassured.RestAssured.given
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.notNullValue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("e2e")
@Import(TestcontainersConfiguration::class)
class TestAuthControllerE2eTest {

    @LocalServerPort
    private var port: Int = 0

    @Autowired
    private lateinit var userRepository: UserRepository

    @BeforeEach
    fun setUp() {
        RestAssured.baseURI = "http://localhost"
        RestAssured.port = port

        userRepository.deleteAll()

        userRepository.save(
            User(
                username = "demo",
                email = "demo@example.com"
            )
        )
    }

    @Test
    fun `e2e profile issues JWT for seeded user`() {
        given()
            .queryParam(
                "email",
                "demo@example.com"
            )
            .`when`()
            .post("/test/token")
            .then()
            .statusCode(200)
            .body("token", notNullValue())
            .body(
                "user.username",
                equalTo("demo")
            )
            .body(
                "user.email",
                equalTo("demo@example.com")
            )
            .body(
                "user.role",
                equalTo("USER")
            )
    }
}