package com.example.ms_auth.features.auth

import com.example.ms_auth.core.security.AuthJwtService
import com.example.ms_auth.core.security.TokenType
import com.example.ms_auth.features.user.IUserService
import com.example.ms_auth.features.user.User
import com.example.shared.exceptions.BadRequestException
import com.example.shared.exceptions.UnauthorizedException
import jakarta.transaction.Transactional
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.time.Instant
import java.util.*

@Service
class AuthService(
    private val jwtService: AuthJwtService,
    private val userService: IUserService,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    @Transactional
    fun authenticate(email: String, password: String): TokenResponse {
        val user = userService.findByEmail(email)

        if (!user.activated) {
            throw UnauthorizedException("Inactive account")
        }

        if (!passwordEncoder.matches(password, user.passwordHash)) {
            throw UnauthorizedException("Invalid credentials")
        }

        val accessToken = jwtService.create(user, TokenType.ACCESS)
        val refreshToken = jwtService.create(user, TokenType.REFRESH)
        val family = UUID.randomUUID()

        saveRefreshToken(user, refreshToken, family)

        return tokenResponse(accessToken, refreshToken)
    }

    @Transactional
    fun refresh(refreshToken: String): TokenResponse {
        val claims = jwtService.validate(refreshToken, TokenType.REFRESH)

        val user = userService.findByEmail(claims.email)
        val stored = refreshTokenRepository.findByTokenHash(hashToken(refreshToken))
            ?: throw UnauthorizedException("Refresh token not found")

        if (stored.revoked) {
            revokeFamilyInNewTx(stored.family, user.id!!)
            throw BadRequestException("Refresh token has been revoked")
        }

        if (stored.expiresAt.isBefore(Instant.now())) {
            throw BadRequestException("Refresh token expired")
        }

        stored.revoked = true
        refreshTokenRepository.save(stored)

        val newAccess = jwtService.create(user, TokenType.ACCESS)
        val newRefresh = jwtService.create(user, TokenType.REFRESH)

        saveRefreshToken(user, newRefresh, stored.family)

        return tokenResponse(newAccess, newRefresh)
    }

    @Transactional
    fun logout(refreshToken: String) {
        val stored = refreshTokenRepository.findByTokenHash(hashToken(refreshToken))
            ?: return

        if (!stored.revoked) {
            stored.revoked = true
            refreshTokenRepository.save(stored)
        }
        refreshTokenRepository.revokeAllByFamily(
            stored.family,
            stored.user.id!!,
            Instant.now(),
        )
    }

    fun revokeFamilyInNewTx(family: UUID, userId: UUID) {
        refreshTokenRepository.revokeAllByFamily(family, userId, Instant.now())
    }

    private fun saveRefreshToken(user: User, refreshToken: String, family: UUID) {
        refreshTokenRepository.save(
            RefreshToken().apply {
                this.tokenHash = hashToken(refreshToken)
                this.user = user
                this.expiresAt = Instant.now().plus(jwtService.refreshTokenExpiration)
                this.family = family
                this.revoked = false
            }
        )
    }

    private fun hashToken(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun tokenResponse(access: String, refresh: String): TokenResponse =
        TokenResponse(
            accessToken = access,
            refreshToken = refresh,
            expiresIn = jwtService.accessTokenExpiration.seconds,
            refreshExpiresIn = jwtService.refreshTokenExpiration.seconds,
        )
}