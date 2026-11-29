package com.example.shared.web

import com.example.shared.exceptions.ForbiddenException
import com.example.shared.security.AuthenticatedUser
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class RequireActivatedUserFilter: OncePerRequestFilter() {
    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain
    ) {
        val auth = SecurityContextHolder.getContext().authentication

        if(auth?.principal is AuthenticatedUser){
            val user = auth.principal as AuthenticatedUser
            if(!user.isActive){
                throw ForbiddenException("your user account must be activated to access this resource")
            }
        }

        filterChain.doFilter(request, response)
    }
}