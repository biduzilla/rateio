package com.example.ms_auth.features.auth

import com.example.ms_auth.core.security.AuthCookies
import com.example.ms_auth.core.security.AuthJwtService
import com.example.ms_auth.core.security.TokenType
import com.example.shared.exceptions.UnauthorizedException
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/auth")
class AuthController(
    private val authService: AuthService,
    private val authJwtService: AuthJwtService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PostMapping
    fun authenticate(
        @Valid @RequestBody request: LoginRequest,
        response: HttpServletResponse,
    ): ResponseEntity<OkResponse> {
        val token = authService.authenticate(request.email, request.password)
        AuthCookies.setAccessToken(response, token.accessToken, token.expiresIn)
        AuthCookies.setRefreshToken(response, token.refreshToken, token.refreshExpiresIn)
        return ResponseEntity.ok(OkResponse())
    }

    @PostMapping("/refresh")
    fun refresh(
        @CookieValue(
            name = AuthCookies.REFRESH_TOKEN_NAME,
            required = false
        ) refreshToken: String?,
        response: HttpServletResponse,
    ): ResponseEntity<OkResponse> {
        if (refreshToken.isNullOrBlank()) {
            throw UnauthorizedException("missing refresh token")
        }
        val token = authService.refresh(refreshToken)
        AuthCookies.setAccessToken(response, token.accessToken, token.expiresIn)
        AuthCookies.setRefreshToken(response, token.refreshToken, token.refreshExpiresIn)
        return ResponseEntity.ok(OkResponse())
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(
        @CookieValue(
            name = AuthCookies.REFRESH_TOKEN_NAME,
            required = false
        ) refreshToken: String?,
        response: HttpServletResponse,
    ) {
        if (!refreshToken.isNullOrBlank()) {
            authService.logout(refreshToken)
        }
        AuthCookies.clearAuth(response)
    }

    @GetMapping("/session")
    fun session(
        @CookieValue(
            name = AuthCookies.ACCESS_TOKEN_NAME,
            required = false,
        ) accessToken: String?,
    ): ResponseEntity<SessionResponse> {
        if (accessToken.isNullOrBlank()) {
            return ResponseEntity.ok(SessionResponse(authenticated = false))
        }

        val claims = runCatching {
            authJwtService.validate(
                accessToken,
                TokenType.ACCESS
            )
        }.getOrNull()
            ?: return ResponseEntity.ok(SessionResponse(authenticated = false))

        return ResponseEntity.ok(
            SessionResponse(
                authenticated = true,
                userId = claims.userId,
                email = claims.email,
            ),
        )
    }
}