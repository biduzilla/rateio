package com.example.ms_auth.features.auth

import com.example.ms_auth.features.user.User
import com.example.shared.models.BaseModel
import jakarta.persistence.*
import org.hibernate.annotations.SQLDelete
import org.hibernate.annotations.SQLRestriction
import java.time.Instant
import java.util.*

@Entity
@Table(
    name = "refresh_tokens",
    indexes = [
        Index(name = "idx_refresh_tokens_token_hash", columnList = "token_hash", unique = true),
        Index(name = "idx_refresh_tokens_user_id", columnList = "user_id"),
        Index(name = "idx_refresh_tokens_family", columnList = "family"),
    ],
)
@SQLRestriction("deleted = false")
@SQLDelete(sql = "UPDATE refresh_tokens SET deleted = true, updated_at = NOW() WHERE id = ?")
class RefreshToken : BaseModel() {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null

    @Column(name = "token_hash", nullable = false, unique = true)
    lateinit var tokenHash: String

    @ManyToOne
    @JoinColumn(name = "user_id")
    lateinit var user: User

    @Column(name = "expires_at", nullable = false)
    lateinit var expiresAt: Instant

    @Column(name = "family", nullable = false)
    lateinit var family: UUID

    @Column(name = "revoked", nullable = false)
    var revoked: Boolean = false

}
