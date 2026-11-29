package com.example.shared.security

import com.example.shared.exceptions.UnauthorizedException
import io.jsonwebtoken.Jwts
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyFactory
import java.security.PublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.*
import kotlin.io.encoding.Base64

interface JwtService {
    fun validate(token: String): Claims
}

@Service
class JwtServiceImpl(private val props: JwtProperties) : JwtService {

    private val publicKey: PublicKey by lazy {
        loadPublic(props.publicKeyPath)
    }

    override fun validate(token: String): Claims {
        val payload = try {
            Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer(props.issuer)
                .requireAudience(props.audience)
                .build()
                .parseSignedClaims(token)
                .payload
        } catch (e: Exception) {
            throw UnauthorizedException("Invalid JWT token")
        }

        val roles = (payload["roles"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()

        return Claims(
            userId = UUID.fromString(payload.subject),
            email = payload["email"] as? String ?: "",
            roles = roles,
            isActive = (payload["is_ativo"] as? Boolean) ?: true,
            type = payload["type"] as String,
            expiresAt = payload.expiration.toInstant(),
        )
    }

    private fun loadPublic(path: String): PublicKey {
        val pem = Files.readString(Path.of(path))
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("\\s".toRegex(), "")
        val keyBytes = Base64.decode(pem)
        return KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(keyBytes))
    }

}