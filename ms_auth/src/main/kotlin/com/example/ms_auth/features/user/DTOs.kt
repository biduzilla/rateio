package com.example.ms_auth.features.user

import com.example.ms_auth.core.annotations.ValidPassword
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.security.crypto.password.PasswordEncoder
import java.util.*

data class CreateUserRequest(
    @field:Email(message = "must be a valid email address")
    @field:NotBlank(message = "must be provided")
    val email: String,

    @field:NotBlank(message = "must be provided")
    @field:Size(min = 3, max = 100, message = "must be between 3 and 100 characters long")
    val name: String,

    @field:ValidPassword
    val password: String
)

data class UserResponse(
    val id: UUID,
    val email: String,
    val name: String,
)

data class UserUpdateRequest(
    @field:Email(message = "must be a valid email address")
    val email: String? = null,

    @field:Size(min = 3, max = 100, message = "must be between 3 and 100 characters long")
    val name: String? = null,
)

fun CreateUserRequest.toUser(passwordEncoder: PasswordEncoder): User {
    return User().apply {
        this.email = this@toUser.email.lowercase()
        this.name = this@toUser.name
        this.passwordHash = passwordEncoder.encode(this@toUser.password) ?: ""
        this.activated = false
    }
}

fun UserUpdateRequest.toUser(): User {
    return User().apply {
        this.email = this@toUser.email?.lowercase() ?: ""
        this.name = this@toUser.name ?: ""
    }
}