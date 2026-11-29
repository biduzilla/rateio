package com.example.shared.web

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingResponseWrapper
import java.time.Duration

@Component
@Order(3)
class LoggingFilter : OncePerRequestFilter() {
    companion object {
        private val log = LoggerFactory.getLogger(LoggingFilter::class.java)
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val start = System.currentTimeMillis()
        val wrapper = ContentCachingResponseWrapper(response)

        try {
            filterChain.doFilter(request, wrapper)
        } finally {
            val duration = Duration.ofMillis(System.currentTimeMillis() - start)
            val requestId = request.getHeader("X-Request-Id") ?: "unknown"

            log.info(
                "request_processed method=${request.method} path=${request.requestURI} " +
                        "status=${wrapper.status} duration=${duration}ms request_id=$requestId"
            )
            wrapper.copyBodyToResponse()
        }
    }


}