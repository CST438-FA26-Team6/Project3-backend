package com.cst438.team6.project3.config

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RequestLoggingFilterTest {
    private val logger = LoggerFactory.getLogger(
        RequestLoggingFilter::class.java
    ) as Logger

    private lateinit var appender: ListAppender<ILoggingEvent>

    @BeforeEach
    fun setUp() {
        appender = ListAppender()
        appender.start()
        logger.addAppender(appender)
    }

    @AfterEach
    fun tearDown() {
        logger.detachAppender(appender)
        appender.stop()
    }

    @Test
    fun `logs the health request method path status and duration`() {
        val request = MockHttpServletRequest(
            "GET",
            "/actuator/health"
        )
        val response = MockHttpServletResponse()
        val filterChain = FilterChain { _, servletResponse ->
            (servletResponse as HttpServletResponse).status = 200
        }

        RequestLoggingFilter().doFilter(
            request,
            response,
            filterChain
        )

        assertEquals(1, appender.list.size)

        val message = appender.list.single().formattedMessage

        assertContains(message, "method=GET")
        assertContains(message, "path=/actuator/health")
        assertContains(message, "status=200")
        assertTrue(message.contains(Regex("durationMs=\\d+")))
    }

    @Test
    fun `does not log query parameters or authorization headers`() {
        val secretQueryValue = "secret-query-value"
        val secretToken = "secret-bearer-token"
        val request = MockHttpServletRequest(
            "GET",
            "/actuator/health"
        ).apply {
            queryString = "key=$secretQueryValue"
            addHeader(
                HttpHeaders.AUTHORIZATION,
                "Bearer $secretToken"
            )
        }
        val response = MockHttpServletResponse()

        RequestLoggingFilter().doFilter(
            request,
            response,
            FilterChain { _, _ -> }
        )

        val message = appender.list.single().formattedMessage

        assertFalse(message.contains(secretQueryValue))
        assertFalse(message.contains(secretToken))
        assertFalse(message.contains("Authorization"))
    }
}
