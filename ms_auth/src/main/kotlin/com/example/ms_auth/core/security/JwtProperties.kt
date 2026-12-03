package com.example.ms_auth.core.security

enum class TokenType(val value: String) {
    ACCESS("access"),
    REFRESH("refresh"),
}

data class JwtProperties(
    val publicKeyPath: String,
    val privateKeyPath: String,
    val issuer: String,
    val audience: String,
)