package com.example.ms_auth.core.security

import com.example.ms_auth.features.user.User
import com.example.shared.exceptions.UnauthorizedException
import com.example.shared.security.Claims
import com.example.shared.security.JwtService
import io.jsonwebtoken.Jwts
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.spec.PKCS8EncodedKeySpec
import java.time.Duration
import java.time.Instant
import java.util.*
import kotlin.io.encoding.Base64

@Service
class AuthJwtService(
    private val shared: JwtService,
    private val props: JwtProperties
) {
    companion object {
        private val ACCESS_EXPIRATION: Duration = Duration.ofHours(3)
        private val REFRESH_EXPIRATION: Duration = Duration.ofDays(7)
    }

    val accessTokenExpiration: Duration = ACCESS_EXPIRATION
    val refreshTokenExpiration: Duration = REFRESH_EXPIRATION

    private val privateKey: PrivateKey by lazy { loadPrivate(props.privateKeyPath) }

    fun create(user: User, type: TokenType): String {
        val now = Instant.now()
        val expiration = when (type) {
            TokenType.ACCESS -> ACCESS_EXPIRATION
            TokenType.REFRESH -> REFRESH_EXPIRATION
        }

        return Jwts.builder()
            .issuer(props.issuer)
            .audience().add(props.audience).and()
            .subject(user.id.toString())
            .id(UUID.randomUUID().toString())
            .issuedAt(Date.from(now))
            .notBefore(Date.from(now))
            .expiration(Date.from(now.plus(expiration)))
            .claim("user_id", user.id.toString())
            .claim("email", user.email)
            .claim("is_ativo", user.activated)
            .claim("type", type.value)
            .claim("roles", listOf("ROLE_USER"))
            .signWith(privateKey, Jwts.SIG.RS256)
            .compact()
    }

    fun validate(token: String, expectedType: TokenType): Claims {
        val claims = shared.validate(token)
        if (claims.type != expectedType.value) {
            throw UnauthorizedException("Invalid token type")
        }
        if (!claims.isActive) {
            throw UnauthorizedException("Inactive account")
        }
        return claims
    }

    private fun loadPrivate(path: String): PrivateKey {
        val pem = Files.readString(Path.of(path))
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")
        return KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(Base64.decode(pem)))
    }
}