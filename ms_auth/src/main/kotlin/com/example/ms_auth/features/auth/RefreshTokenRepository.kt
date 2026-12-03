package com.example.ms_auth.features.auth

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.*

@Repository
interface RefreshTokenRepository : JpaRepository<RefreshToken, UUID> {
    @Modifying
    @Query(
        """
        update RefreshToken t
        set t.revoked   = true,
            t.updatedAt = :now,
            t.updatedBy = :userId
        where t.family  = :family
    """
    )
    fun revokeAllByFamily(
        @Param("family") family: UUID,
        @Param("userId") userId: UUID,
        @Param("now") now: Instant,
    ): Int

    fun findByTokenHash(tokenHash: String): RefreshToken?
}