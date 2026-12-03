package com.example.ms_auth.core.security

import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie

object AuthCookies {
    const val ACCESS_TOKEN_NAME = "access_token"
    const val REFRESH_TOKEN_NAME = "refresh_token"

    fun setAccessToken(response: HttpServletResponse, token: String, maxAgeSeconds: Long) {
        response.addHeader(
            HttpHeaders.SET_COOKIE,
            ResponseCookie.from(ACCESS_TOKEN_NAME, token)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build()
                .toString(),
        )
    }

    fun setRefreshToken(response: HttpServletResponse, token: String, maxAgeSeconds: Long) {
        response.addHeader(
            HttpHeaders.SET_COOKIE,
            ResponseCookie.from(REFRESH_TOKEN_NAME, token)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(maxAgeSeconds)
                .build()
                .toString(),
        )
    }

    fun clearAuth(response: HttpServletResponse) {
        for (name in listOf(ACCESS_TOKEN_NAME, REFRESH_TOKEN_NAME)) {
            response.addHeader(
                HttpHeaders.SET_COOKIE,
                ResponseCookie.from(name, "")
                    .httpOnly(true)
                    .secure(true)
                    .path("/")
                    .maxAge(0)
                    .build()
                    .toString(),
            )
        }
    }
}