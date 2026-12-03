package com.example.ms_auth.features.auth

import java.util.*

data class TokenResponse(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val refreshExpiresIn: Long,
)

data class SessionResponse(
    val authenticated: Boolean,
    val userId: UUID? = null,
    val email: String? = null,
)