package com.cst438.team6.project3.config

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.concurrent.TimeUnit

/**
 * Writes one safe, searchable log entry for every HTTP request.
 *
 * Query parameters and headers are intentionally excluded so credentials,
 * authorization tokens, and other sensitive values cannot be logged.
 */
@Component
class RequestLoggingFilter : OncePerRequestFilter() {
    private val log = LoggerFactory.getLogger(RequestLoggingFilter::class.java)

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val startedAt = System.nanoTime()

        try {
            filterChain.doFilter(request, response)
        } finally {
            val durationMs = TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - startedAt
            )

            log.info(
                "HTTP request method={} path={} status={} durationMs={}",
                request.method,
                request.requestURI,
                response.status,
                durationMs
            )
        }
    }
}
