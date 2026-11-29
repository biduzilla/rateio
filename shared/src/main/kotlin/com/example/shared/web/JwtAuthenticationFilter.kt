package com.example.shared.web

import com.example.shared.security.AuthenticatedUser
import com.example.shared.security.JwtService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class JwtAuthenticationFilter(
    private val jwtService: JwtService,
) : OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val authHeander = request.getHeader("Authorization")
        val token = authHeander?.takeIf {
            it.startsWith("Bearer ")
        }?.substringAfter("Bearer ")

        if (token != null) {
            try {
                val claims = jwtService.validate(token)

                if (claims.type == "access") {
                    val user = AuthenticatedUser(
                        claims.userId,
                        claims.email,
                        claims.isActive,
                        claims.roles,
                    )
                    val authentication = UsernamePasswordAuthenticationToken(
                        user, null, user.authorities
                    )
                    SecurityContextHolder.getContext().authentication = authentication
                }
            } catch (e: Exception) {
                SecurityContextHolder.clearContext()
            }
        }
        filterChain.doFilter(request, response)
    }
}