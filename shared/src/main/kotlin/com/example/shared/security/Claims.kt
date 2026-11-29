package com.example.shared.security

import java.time.Instant
import java.util.*

data class Claims(
    val userId: UUID,
    val email: String,
    val roles: List<String>,
    val isActive: Boolean,
    val type: String,
    val expiresAt: Instant,
)
