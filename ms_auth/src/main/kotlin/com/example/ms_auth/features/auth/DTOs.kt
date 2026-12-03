package com.example.ms_auth.features.auth

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import java.util.*

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val refreshExpiresIn: Long,
)

data class LoginRequest(
    @field:Email(message = "must be a valid email address")
    @field:NotBlank(message = "must be provided")
    val email: String,

    @field:NotBlank(message = "must be provided")
    val password: String,
)

data class OkResponse(val ok: Boolean = true)

data class SessionResponse(
    val authenticated: Boolean,
    val userId: UUID? = null,
    val email: String? = null,
)