package com.example.ms_auth.features.user

import com.example.shared.models.BaseModel
import jakarta.persistence.*
import org.hibernate.annotations.SQLDelete
import org.hibernate.annotations.SQLRestriction
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails
import java.util.*

@Entity
@Table(name = "users")
@SQLRestriction("deleted = false")
@SQLDelete(sql = "UPDATE USERS SET deleted = true, updated_at = NOW() WHERE id = ?")
class User : BaseModel(), UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null
    lateinit var email: String
    lateinit var passwordHash: String
    lateinit var name: String
    var activated: Boolean = false
    override fun getAuthorities(): Collection<GrantedAuthority> {
        return listOf(SimpleGrantedAuthority("ROLE_USER"))
    }

    override fun getPassword(): String? {
        return this.passwordHash
    }

    override fun getUsername(): String {
        return this.email.ifEmpty { "anonymous" }
    }

    override fun isAccountNonExpired(): Boolean = true
    override fun isAccountNonLocked(): Boolean = true
    override fun isCredentialsNonExpired(): Boolean = true
    override fun isEnabled(): Boolean = this.activated
}

fun User.toResponse(): UserResponse {
    return UserResponse(
        id = this.id ?: throw IllegalStateException("User ID cannot be null"),
        email = this.email,
        name = this.name,
    )
}