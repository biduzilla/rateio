package com.example.shared.web

import com.example.shared.exceptions.RateLimitExceededException
import io.github.bucket4j.Bucket
import io.github.bucket4j.ConsumptionProbe
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

@Component
@Order(2)
class RateLimitFilter : OncePerRequestFilter() {
    private val caches = ConcurrentHashMap<String, Bucket>()

    private fun resolverBucket(ip: String): Bucket {
        return caches.computeIfAbsent(ip) {
            Bucket.builder()
                .addLimit { limit -> limit.capacity(100).refillGreedy(100, Duration.ofMinutes(1)) }
                .build()
        }
    }

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val ip = request.remoteAddr
        val bucket = resolverBucket(ip)
        val probe: ConsumptionProbe = bucket.tryConsumeAndReturnRemaining(1)

        if (probe.isConsumed) {
            response.addHeader("X-Rate-Limit-Remaining", probe.remainingTokens.toString())
            filterChain.doFilter(request, response)
        } else {
            val waitSeconds = probe.nanosToWaitForRefill / 1_000_000_000
            throw RateLimitExceededException(waitSeconds)
        }
    }
}