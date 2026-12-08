package com.cst438.team6.project3.auth

import com.cst438.team6.project3.TestcontainersConfiguration
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Import
import kotlin.test.assertTrue

@SpringBootTest
@Import(TestcontainersConfiguration::class)
class TestAuthControllerProductionTest(
    @Autowired
    private val context: ApplicationContext
) {

    @Test
    fun `e2e auth controller is absent without e2e profile`() {
        val controllers = context.getBeansOfType(
            TestAuthController::class.java
        )

        assertTrue(controllers.isEmpty())
    }
}