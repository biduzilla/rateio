# 📄 `BACKEND.md` (v2) — Guia Completo Kotlin + Spring Boot + Gradle Multimódulo

```markdown
# Backend Kotlin + Spring Boot — Guia Completo de Replicação do Splitwise

> Tradução do backend Go (biduzilla/splitwise) para **Kotlin 2.0 / Spring Boot 3.3 / Gradle 8.x (Kotlin DSL) / JVM 21**, com monorepo multimódulo onde `shared` e `messaging` são bibliotecas JAR reutilizáveis como dependências internas.

---

## 1. Visão geral

O **Rateio** é um divisor de despesas multi‑usuário. Grupos registram despesas compartilhadas, o sistema calcula saldos individuais e sugere o **mínimo de transferências** para zerar as dívidas.

O backend é composto por:

| Módulo | Tipo | Responsabilidade |
|---|---|---|
| `shared` | JAR (biblioteca) | Exceptions, JWT, cache Redis, JDBC, validação, transações, observabilidade, filtros web |
| `messaging` | JAR (biblioteca) | Abstração Kafka: envelope de evento, producer, DLQ, tópicos |
| `ms-auth` | Spring Boot app | Usuários, JWT RS256, refresh tokens, login/logout |
| `ms-group` | Spring Boot app | Grupos, memberships, invitations |
| `ms-expense` | Spring Boot app | Despesas, shares, modos de divisão, idempotência |
| `ms-balance` | Spring Boot app | Saldos, settlements, transferências mínimas |

**Comunicação:**
- **Síncrona** (REST via `RestClient`) — validações pontuais (`ms-expense → ms-group`, `ms-balance → ms-expense`).
- **Assíncrona** (Kafka) — recálculo derivado (`ms-expense → ms-balance`).

**Idioma do código:** Kotlin 2.0.
**Build:** Gradle 8.10+ com **Kotlin DSL**, **version catalog** e **convention plugins**.
**Testes:** MockK + MockMvc + Testcontainers.

---

## 2. Estrutura completa do monorepo

```text
splitwise-backend/
├── settings.gradle.kts                      # modules + plugin management
├── build.gradle.kts                         # root build (config compartilhada)
├── gradle.properties                        # JVM args, propriedades
├── gradle/
│   ├── libs.versions.toml                   # version catalog (BOM central)
│   └── wrapper/
│       └── gradle-wrapper.properties
├── gradlew, gradlew.bat
│
├── build-logic/                             # convention plugins
│   ├── settings.gradle.kts
│   └── convention/
│       ├── build.gradle.kts
│       └── src/main/kotlin/
│           ├── kotlin-spring-conventions.gradle.kts
│           └── spring-boot-service-conventions.gradle.kts
│
├── shared/                                  # ← biblioteca transversal
│   ├── build.gradle.kts                     # só `plugins { id("kotlin-spring-conventions") }`
│   └── src/main/kotlin/com/splitwise/shared/
│       ├── exception/
│       │   ├── ApiException.kt
│       │   ├── ValidationException.kt
│       │   ├── NotFoundException.kt
│       │   ├── ForbiddenException.kt
│       │   ├── ConflictException.kt
│       │   ├── UnauthorizedException.kt
│       │   ├── ApiError.kt
│       │   └── GlobalExceptionHandler.kt
│       ├── security/
│       │   ├── JwtService.kt
│       │   ├── JwtServiceImpl.kt
│       │   ├── JwtProperties.kt
│       │   ├── Claims.kt
│       │   ├── JwtAuthenticationFilter.kt
│       │   ├── RequireActivatedUserFilter.kt
│       │   └── SecurityAutoConfig.kt
│       ├── cache/
│       │   ├── CacheService.kt
│       │   ├── RedisCacheService.kt
│       │   ├── CacheUtils.kt
│       │   └── CacheAutoConfig.kt
│       ├── persistence/
│       │   ├── JdbcAutoConfig.kt
│       │   ├── BaseEntity.kt
│       │   └── PageRequest.kt
│       ├── web/
│       │   ├── CorsConfig.kt
│       │   ├── RateLimitFilter.kt
│       │   ├── RequestIdFilter.kt
│       │   ├── IdempotencyFilter.kt
│       │   ├── IdempotencyRepository.kt
│       │   ├── Idempotent.kt
│       │   └── WebAutoConfig.kt
│       ├── validation/
│       │   ├── DomainValidator.kt
│       │   └── Validatable.kt
│       ├── transaction/
│       │   ├── WriteExecutor.kt
│       │   └── TransactionAutoConfig.kt
│       └── observability/
│           ├── ObservabilityAutoConfig.kt
│           ├── MetricsFilter.kt
│           ├── LoggingFilter.kt
│           └── RecoverPanicFilter.kt
│
├── messaging/                               # ← biblioteca Kafka
│   ├── build.gradle.kts
│   └── src/main/kotlin/com/splitwise/messaging/
│       ├── EventEnvelope.kt
│       ├── EventPublisher.kt
│       ├── KafkaTopics.kt
│       ├── DlqPublisher.kt
│       ├── PoisonPillException.kt
│       └── MessagingAutoConfig.kt
│
├── ms-auth/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── kotlin/com/splitwise/auth/
│       │   ├── AuthApplication.kt
│       │   ├── config/
│       │   │   ├── SecurityConfig.kt
│       │   │   └── WebConfig.kt
│       │   └── feature/
│       │       ├── user/
│       │       │   ├── UserController.kt
│       │       │   ├── UserService.kt
│       │       │   ├── UserRepository.kt
│       │       │   ├── User.kt
│       │       │   └── dto/
│       │       │       ├── RegisterUserRequest.kt
│       │       │       ├── LoginRequest.kt
│       │       │       ├── LoginResponse.kt
│       │       │       └── UserResponse.kt
│       │       └── auth/
│       │           ├── AuthController.kt
│       │           ├── AuthService.kt
│       │           ├── RefreshTokenRepository.kt
│       │           └── RefreshToken.kt
│       └── resources/
│           ├── application.yml
│           └── db/migration/
│               ├── V1__create_users.sql
│               └── V2__create_refresh_tokens.sql
│
├── ms-group/
├── ms-expense/
├── ms-balance/
├── docker-compose.yml
├── init-db.sql
└── README.md
```

---

## 3. Root do projeto

### `settings.gradle.kts`

```kotlin
rootProject.name = "splitwise-backend"

include(
    "shared",
    "messaging",
    "ms-auth",
    "ms-group",
    "ms-expense",
    "ms-balance",
)

// Habilita os convention plugins (build-logic) para reuso de configuração
includeBuild("build-logic")

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
```

### `gradle.properties`

```properties
org.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=512m -XX:+UseParallelGC
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true

kotlin.code.style=official
```

### `gradle/libs.versions.toml` (version catalog)

```toml
[versions]
kotlin            = "2.0.21"
springBoot        = "3.3.4"
springDepMgmt     = "1.1.6"
jjwt              = "0.12.6"
bucket4j          = "8.10.1"
flyway            = "10.20.1"
postgres          = "42.7.4"
kotlinLogging     = "7.0.0"
otelExporter      = "1.42.1"
testcontainers    = "1.20.2"
mockk             = "1.13.13"
springmockk       = "4.0.2"

[libraries]
# --- Spring Boot starters ---
spring-boot-starter-web           = { module = "org.springframework.boot:spring-boot-starter-web" }
spring-boot-starter-jdbc          = { module = "org.springframework.boot:spring-boot-starter-jdbc" }
spring-boot-starter-security      = { module = "org.springframework.boot:spring-boot-starter-security" }
spring-boot-starter-data-redis    = { module = "org.springframework.boot:spring-boot-starter-data-redis" }
spring-boot-starter-validation    = { module = "org.springframework.boot:spring-boot-starter-validation" }
spring-boot-starter-actuator      = { module = "org.springframework.boot:spring-boot-starter-actuator" }
spring-kafka                      = { module = "org.springframework.kafka:spring-kafka" }

# --- Kotlin ---
kotlin-stdlib-jdk8                = { module = "org.jetbrains.kotlin:kotlin-stdlib-jdk8" }
kotlin-reflect                    = { module = "org.jetbrains.kotlin:kotlin-reflect" }
kotlin-logging                    = { module = "io.github.oshai:kotlin-logging-jvm", version.ref = "kotlinLogging" }
jackson-module-kotlin             = { module = "com.fasterxml.jackson.module:jackson-module-kotlin" }

# --- JWT ---
jjwt-api                          = { module = "io.jsonwebtoken:jjwt-api", version.ref = "jjwt" }
jjwt-impl                         = { module = "io.jsonwebtoken:jjwt-impl", version.ref = "jjwt" }
jjwt-jackson                      = { module = "io.jsonwebtoken:jjwt-jackson", version.ref = "jjwt" }

# --- Rate limiting ---
bucket4j-core                     = { module = "com.bucket4j:bucket4j-core", version.ref = "bucket4j" }

# --- Persistência ---
postgresql                        = { module = "org.postgresql:postgresql", version.ref = "postgres" }
flyway-core                       = { module = "org.flywaydb:flyway-core", version.ref = "flyway" }
flyway-postgres                   = { module = "org.flywaydb:flyway-database-postgresql", version.ref = "flyway" }

# --- Observabilidade ---
micrometer-tracing-otel           = { module = "io.micrometer:micrometer-tracing-bridge-otel" }
micrometer-registry-prometheus    = { module = "io.micrometer:micrometer-registry-prometheus" }
otel-exporter-otlp                = { module = "io.opentelemetry:opentelemetry-exporter-otlp", version.ref = "otelExporter" }

# --- Testes ---
spring-boot-starter-test          = { module = "org.springframework.boot:spring-boot-starter-test" }
spring-security-test              = { module = "org.springframework.security:spring-security-test" }
spring-kafka-test                 = { module = "org.springframework.kafka:spring-kafka-test" }
mockk                             = { module = "io.mockk:mockk", version.ref = "mockk" }
springmockk                       = { module = "com.ninja-squad:springmockk", version.ref = "springmockk" }
testcontainers-postgres           = { module = "org.testcontainers:postgresql", version.ref = "testcontainers" }
testcontainers-kafka              = { module = "org.testcontainers:kafka", version.ref = "testcontainers" }
testcontainers-junit              = { module = "org.testcontainers:junit-jupiter", version.ref = "testcontainers" }

[bundles]
jjwt          = ["jjwt-api", "jjwt-impl", "jjwt-jackson"]
observability = ["micrometer-tracing-otel", "micrometer-registry-prometheus", "otel-exporter-otlp"]

[plugins]
kotlin-jvm        = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-spring     = { id = "org.jetbrains.kotlin.plugin.spring", version.ref = "kotlin" }
spring-boot       = { id = "org.springframework.boot", version.ref = "springBoot" }
spring-dep-mgmt   = { id = "io.spring.dependency-management", version.ref = "springDepMgmt" }
```

### `build.gradle.kts` (root)

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dep.mgmt) apply false
}

allprojects {
    group = "com.splitwise"
    version = "1.0.0-SNAPSHOT"
    repositories {
        mavenCentral()
    }
}
```

### `gradle/wrapper/gradle-wrapper.properties`

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.2-bin.zip
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```

---

## 4. `build-logic/` — Convention Plugins

### `build-logic/settings.gradle.kts`

```kotlin
rootProject.name = "build-logic"

dependencyResolutionManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}
```

### `build-logic/convention/build.gradle.kts`

```kotlin
plugins {
    `kotlin-dsl`
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
}

dependencies {
    implementation(libs.kotlin.jvm)
    implementation(libs.kotlin.spring)
    implementation(libs.spring.boot)
    implementation(libs.spring.dep.mgmt)
}
```

### `build-logic/convention/src/main/kotlin/kotlin-spring-conventions.gradle.kts`

```kotlin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.spring")
    id("io.spring.dependency-management")
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.3.4"))

    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("io.github.oshai:kotlin-logging-jvm:7.0.0")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("com.ninja-squad:springmockk:4.0.2")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
```

### `build-logic/convention/src/main/kotlin/spring-boot-service-conventions.gradle.kts`

```kotlin
plugins {
    id("kotlin-spring-conventions")
    id("org.springframework.boot")
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":messaging"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.kafka:spring-kafka")

    runtimeOnly("org.postgresql:postgresql")
    implementation("org.flywaydb:flyway-core")
    implementation("org.flywaydb:flyway-database-postgresql")
}
```

> **Nota:** a partir daqui, cada microserviço `build.gradle.kts` fica com **~5 linhas**. Toda a configuração comum está nos convention plugins.

---

## 5. Módulo `shared`

### `shared/build.gradle.kts`

```kotlin
plugins {
    id("kotlin-spring-conventions")
}

dependencies {
    api("org.springframework.boot:spring-boot-starter-web")
    api("org.springframework.boot:spring-boot-starter-security")
    api("org.springframework.boot:spring-boot-starter-data-redis")
    api("org.springframework.boot:spring-boot-starter-jdbc")
    api("org.springframework.boot:spring-boot-starter-validation")
    api("org.springframework.boot:spring-boot-starter-actuator")

    api("io.jsonwebtoken:jjwt-api:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.6")

    api("com.bucket4j:bucket4j-core:8.10.1")

    implementation("io.micrometer:micrometer-tracing-bridge-otel")
    implementation("io.micrometer:micrometer-registry-prometheus")
    implementation("io.opentelemetry:opentelemetry-exporter-otlp:1.42.1")
}
```

> `api(...)` (em vez de `implementation`) expõe a dependência transitivamente para os serviços — importante porque os serviços também precisam de `spring-boot-starter-web`, JWT, etc.

### `exception/` — erros tipados

`ApiException.kt`:
```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

open class ApiException(
    val status: HttpStatus,
    val code: String,
    val publicMessage: String,
    cause: Throwable? = null,
) : RuntimeException(publicMessage, cause)
```

`ValidationException.kt`:
```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

class ValidationException(
    val fields: Map<String, String>,
) : ApiException(
    status = HttpStatus.UNPROCESSABLE_ENTITY,
    code = "validation_error",
    publicMessage = "dados inválidos",
)
```

`NotFoundException.kt`:
```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

class NotFoundException(resource: String) : ApiException(
    status = HttpStatus.NOT_FOUND,
    code = "not_found",
    publicMessage = "$resource não encontrado",
)
```

`ForbiddenException.kt`:
```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

class ForbiddenException : ApiException(
    status = HttpStatus.FORBIDDEN,
    code = "forbidden",
    publicMessage = "acesso negado",
)
```

`ConflictException.kt`:
```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

class ConflictException(message: String = "conflito de estado") : ApiException(
    status = HttpStatus.CONFLICT,
    code = "conflict",
    publicMessage = message,
)
```

`UnauthorizedException.kt`:
```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

class UnauthorizedException : ApiException(
    status = HttpStatus.UNAUTHORIZED,
    code = "unauthorized",
    publicMessage = "não autenticado",
)
```

`ApiError.kt` (payload público):
```kotlin
package com.splitwise.shared.exception

data class ApiError(
    val code: String,
    val message: String,
    val fields: Map<String, String>? = null,
)
```

`GlobalExceptionHandler.kt`:
```kotlin
package com.splitwise.shared.exception

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest

private val log = KotlinLogging.logger {}

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ApiException::class)
    fun handleApi(ex: ApiException, request: WebRequest): ResponseEntity<ApiError> {
        log.warn { "api_exception code=${ex.code} status=${ex.status} path=${request.getDescription(false)}" }
        return ResponseEntity.status(ex.status).body(ApiError(ex.code, ex.publicMessage))
    }

    @ExceptionHandler(ValidationException::class)
    fun handleValidation(ex: ValidationException): ResponseEntity<ApiError> =
        ResponseEntity.unprocessableEntity()
            .body(ApiError("validation_error", "dados inválidos", ex.fields))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleBeanValidation(ex: MethodArgumentNotValidException): ResponseEntity<ApiError> {
        val fields = ex.bindingResult.fieldErrors
            .associate { it.field to (it.defaultMessage ?: "inválido") }
        return ResponseEntity.unprocessableEntity()
            .body(ApiError("validation_error", "dados inválidos", fields))
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception, request: WebRequest): ResponseEntity<ApiError> {
        log.error(ex) { "unexpected error path=${request.getDescription(false)}" }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiError("internal", "erro interno"))
    }
}
```

### `security/` — JWT RS256

`JwtService.kt` (interface + tipos):
```kotlin
package com.splitwise.shared.security

import java.time.Instant
import java.util.UUID

interface JwtService {
    fun generateAccess(userId: UUID): GeneratedToken
    fun generateRefresh(userId: UUID, family: UUID): GeneratedToken
    fun validate(token: String): Claims
}

data class GeneratedToken(val token: String, val expiresAt: Instant)

data class Claims(
    val userId: UUID,
    val type: String,
    val jti: UUID,
    val expiresAt: Instant,
)
```

`JwtProperties.kt`:
```kotlin
package com.splitwise.shared.security

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "jwt")
data class JwtProperties(
    val privateKeyPath: String,
    val publicKeyPath: String,
    val issuer: String,
    val audience: String,
    val accessTtl: Duration,
    val refreshTtl: Duration,
)
```

`JwtServiceImpl.kt`:
```kotlin
package com.splitwise.shared.security

import io.jsonwebtoken.Jwts
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.time.Instant
import java.util.*

@Service
class JwtServiceImpl(props: JwtProperties) : JwtService {

    private val privateKey: PrivateKey = loadPrivate(props.privateKeyPath)
    private val publicKey: PublicKey = loadPublic(props.publicKeyPath)
    private val props: JwtProperties = props

    override fun generateAccess(userId: UUID): GeneratedToken {
        val now = Instant.now()
        val exp = now.plus(props.accessTtl)
        val token = Jwts.builder()
            .subject(userId.toString())
            .issuer(props.issuer)
            .audience().add(props.audience).and()
            .claim("type", "access")
            .id(UUID.randomUUID().toString())
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .signWith(privateKey)
            .compact()
        return GeneratedToken(token, exp)
    }

    override fun generateRefresh(userId: UUID, family: UUID): GeneratedToken {
        val now = Instant.now()
        val exp = now.plus(props.refreshTtl)
        val token = Jwts.builder()
            .subject(userId.toString())
            .issuer(props.issuer)
            .audience().add(props.audience).and()
            .claim("type", "refresh")
            .claim("family", family.toString())
            .id(UUID.randomUUID().toString())
            .issuedAt(Date.from(now))
            .expiration(Date.from(exp))
            .signWith(privateKey)
            .compact()
        return GeneratedToken(token, exp)
    }

    override fun validate(token: String): Claims {
        val payload = Jwts.parser()
            .verifyWith(publicKey)
            .requireIssuer(props.issuer)
            .requireAudience(props.audience)
            .build()
            .parseSignedClaims(token)
            .payload
        return Claims(
            userId = UUID.fromString(payload.subject),
            type = payload["type"] as String,
            jti = UUID.fromString(payload.id),
            expiresAt = payload.expiration.toInstant(),
        )
    }

    private fun loadPrivate(path: String): PrivateKey {
        val pem = Files.readString(Path.of(path))
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("\\s".toRegex(), "")
        return KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)))
    }

    private fun loadPublic(path: String): PublicKey {
        val pem = Files.readString(Path.of(path))
            .replace("-----BEGIN PUBLIC KEY-----", "")
            .replace("-----END PUBLIC KEY-----", "")
            .replace("\\s".toRegex(), "")
        return KeyFactory.getInstance("RSA")
            .generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(pem)))
    }
}
```

`JwtAuthenticationFilter.kt`:
```kotlin
package com.splitwise.shared.security

import com.splitwise.shared.exception.UnauthorizedException
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter

class JwtAuthenticationFilter(
    private val jwtService: JwtService,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        req: HttpServletRequest,
        res: HttpServletResponse,
        chain: FilterChain,
    ) {
        val header = req.getHeader("Authorization")
        val token = header?.takeIf { it.startsWith("Bearer ") }?.substring(7)
            ?: req.cookies?.firstOrNull { it.name == "access_token" }?.value
            ?: run { chain.doFilter(req, res); return }

        try {
            val claims = jwtService.validate(token)
            if (claims.type != "access") {
                chain.doFilter(req, res); return
            }
            val auth = UsernamePasswordAuthenticationToken(
                claims.userId, null, listOf(SimpleGrantedAuthority("ROLE_USER")),
            )
            SecurityContextHolder.getContext().authentication = auth
            chain.doFilter(req, res)
        } catch (ex: Exception) {
            throw UnauthorizedException()
        }
    }
}
```

`SecurityAutoConfig.kt`:
```kotlin
package com.splitwise.shared.security

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(JwtProperties::class)
class SecurityAutoConfig {

    @Bean
    fun jwtService(props: JwtProperties): JwtService = JwtServiceImpl(props)

    @Bean
    fun jwtAuthenticationFilter(jwtService: JwtService): JwtAuthenticationFilter =
        JwtAuthenticationFilter(jwtService)
}
```

### `cache/` — Redis com read-through

`CacheService.kt`:
```kotlin
package com.splitwise.shared.cache

import java.time.Duration

interface CacheService {
    fun get(key: String): ByteArray?
    fun set(key: String, value: ByteArray, ttl: Duration)
    fun delete(key: String)
    fun deleteByPrefix(prefix: String)
    fun setIfAbsent(key: String, value: ByteArray, ttl: Duration): Boolean
    fun exists(key: String): Boolean
}
```

`RedisCacheService.kt`:
```kotlin
package com.splitwise.shared.cache

import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

@Service
class RedisCacheService(
    private val redis: RedisTemplate<String, ByteArray>,
) : CacheService {

    override fun get(key: String): ByteArray? = redis.opsForValue().get(key)

    override fun set(key: String, value: ByteArray, ttl: Duration) {
        redis.opsForValue().set(key, value, ttl)
    }

    override fun delete(key: String) {
        redis.delete(key)
    }

    override fun deleteByPrefix(prefix: String) {
        val keys = redis.keys("$prefix*") ?: return
        if (keys.isNotEmpty()) redis.delete(keys)
    }

    override fun setIfAbsent(key: String, value: ByteArray, ttl: Duration): Boolean =
        redis.opsForValue().setIfAbsent(key, value, ttl) == true

    override fun exists(key: String): Boolean = redis.hasKey(key)
}
```

`CacheUtils.kt` — `inline + reified` é a forma idiomática Kotlin de "generic cache":

```kotlin
package com.splitwise.shared.cache

import com.fasterxml.jackson.databind.ObjectMapper
import java.time.Duration

object CacheUtils {

    inline fun <reified T : Any> fetchOrCache(
        cache: CacheService,
        key: String,
        ttl: Duration,
        objectMapper: ObjectMapper,
        crossinline loader: () -> T,
    ): T {
        cache.get(key)?.let { return objectMapper.readValue(it, T::class.java) }
        val value = loader()
        cache.set(key, objectMapper.writeValueAsBytes(value), ttl)
        return value
    }
}
```

### `persistence/` — JDBC

`JdbcAutoConfig.kt`:
```kotlin
package com.splitwise.shared.persistence

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import javax.sql.DataSource

@Configuration
class JdbcAutoConfig {

    @Bean
    fun jdbcTemplate(ds: DataSource): JdbcTemplate = JdbcTemplate(ds)

    @Bean
    fun namedParameterJdbcTemplate(ds: DataSource): NamedParameterJdbcTemplate =
        NamedParameterJdbcTemplate(ds)
}
```

`BaseEntity.kt` — em Kotlin é uma **interface** (não existe abstract class como tipo):

```kotlin
package com.splitwise.shared.persistence

import java.time.Instant
import java.util.UUID

interface BaseEntity {
    val id: UUID
    val createdAt: Instant
    val updatedAt: Instant
    val deleted: Boolean
    val version: Long
}
```

### `validation/`

`DomainValidator.kt`:
```kotlin
package com.splitwise.shared.validation

import java.util.UUID

class DomainValidator {
    private val errors = LinkedHashMap<String, String>()

    fun check(condition: Boolean, field: String, message: String) {
        if (!condition) errors.putIfAbsent(field, message)
    }
    fun checkNotNull(value: Any?, field: String, message: String) =
        check(value != null, field, message)

    fun checkUuidNotNil(value: UUID?, field: String) =
        check(value != null, field, "obrigatório")

    fun checkStringMinLen(value: String?, min: Int, field: String, message: String) =
        check(value != null && value.length >= min, field, message)

    fun checkStringBetween(value: String?, min: Int, max: Int, field: String, message: String) =
        check(value != null && value.length in min..max, field, message)

    fun hasErrors(): Boolean = errors.isNotEmpty()
    fun errors(): Map<String, String> = errors
}
```

`Validatable.kt`:
```kotlin
package com.splitwise.shared.validation

fun interface Validatable {
    fun validate(v: DomainValidator)
}
```

### `transaction/` — `WriteExecutor`

```kotlin
package com.splitwise.shared.transaction

import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.transaction.support.TransactionTemplate

@Component
class WriteExecutor(
    private val tx: TransactionTemplate,
) {
    fun <T> execute(work: () -> T, afterCommit: List<() -> Unit> = emptyList()): T {
        val result = tx.execute { work() }
            ?: error("TransactionTemplate returned null")
        afterCommit.forEach { hook ->
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() = hook()
                },
            )
        }
        return result
    }
}
```

### `web/` — Idempotência, filtros, CORS

`Idempotent.kt` (anotação marcadora):
```kotlin
package com.splitwise.shared.web

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Idempotent
```

`IdempotencyFilter.kt`:
```kotlin
package com.splitwise.shared.web

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.util.ContentCachingResponseWrapper

class IdempotencyFilter(
    private val repo: IdempotencyRepository,
) : OncePerRequestFilter() {

    override fun shouldNotFilter(req: HttpServletRequest) = req.method != "POST"

    override fun doFilterInternal(
        req: HttpServletRequest,
        res: HttpServletResponse,
        chain: FilterChain,
    ) {
        val key = req.getHeader("Idempotency-Key")
        if (key.isNullOrBlank()) {
            res.sendError(400, "Idempotency-Key obrigatório")
            return
        }

        repo.find(key)?.let { cached ->
            res.status = cached.status
            cached.contentType?.let { res.contentType = it }
            res.outputStream.write(cached.body)
            return
        }

        val wrapper = ContentCachingResponseWrapper(res)
        chain.doFilter(req, wrapper)
        repo.save(
            key = key,
            endpoint = req.requestURI,
            status = wrapper.status,
            body = wrapper.contentAsByteArray,
            contentType = wrapper.contentType,
        )
        wrapper.copyBodyToResponse()
    }
}
```

`IdempotencyRepository.kt`:
```kotlin
package com.splitwise.shared.web

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

data class CachedResponse(
    val status: Int,
    val body: ByteArray,
    val contentType: String?,
)

@Repository
class IdempotencyRepository(
    private val jdbc: JdbcTemplate,
) {
    fun find(key: String): CachedResponse? = jdbc.query(
        "SELECT response_status, response_body, content_type FROM idempotency_keys WHERE key = ?",
        { rs, _ ->
            if (!rs.next()) null
            else CachedResponse(
                status = rs.getInt("response_status"),
                body = rs.getBytes("response_body"),
                contentType = rs.getString("content_type"),
            )
        },
        key,
    )

    fun save(key: String, endpoint: String, status: Int, body: ByteArray, contentType: String?) {
        jdbc.update(
            """
            INSERT INTO idempotency_keys (key, endpoint, response_status, response_body, content_type)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (key) DO NOTHING
            """.trimIndent(),
            key, endpoint, status, body, contentType,
        )
    }
}
```

`WebAutoConfig.kt`:
```kotlin
package com.splitwise.shared.web

import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered

@Configuration
class WebAutoConfig {

    @Bean
    fun idempotencyFilterRegistration(repo: IdempotencyRepository): FilterRegistrationBean<IdempotencyFilter> =
        FilterRegistrationBean(IdempotencyFilter(repo)).apply {
            order = Ordered.LOWEST_PRECEDENCE - 10
            addUrlPatterns("/v1/*")
        }
}
```

**DDL Flyway** (cada serviço que usa idempotência):

```sql
CREATE TABLE IF NOT EXISTS idempotency_keys (
    key             TEXT PRIMARY KEY,
    endpoint        TEXT NOT NULL,
    response_status INT NOT NULL,
    response_body   BYTEA NOT NULL,
    content_type    TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

### `observability/` — filtros de log, métricas

`RecoverPanicFilter.kt`:
```kotlin
package com.splitwise.shared.observability

import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.filter.OncePerRequestFilter

private val log = KotlinLogging.logger {}

class RecoverPanicFilter : OncePerRequestFilter() {
    override fun doFilterInternal(req: HttpServletRequest, res: HttpServletResponse, chain: FilterChain) {
        try {
            chain.doFilter(req, res)
        } catch (ex: Exception) {
            log.error(ex) { "unhandled exception path=${req.requestURI}" }
            if (!res.isCommitted) res.sendError(500, "erro interno")
        }
    }
}
```

`ObservabilityAutoConfig.kt`:
```kotlin
package com.splitwise.shared.observability

import org.springframework.boot.web.servlet.FilterRegistrationBean
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered

@Configuration
class ObservabilityAutoConfig {

    @Bean
    fun recoverPanicFilter(): FilterRegistrationBean<RecoverPanicFilter> =
        FilterRegistrationBean(RecoverPanicFilter()).apply {
            order = Ordered.HIGHEST_PRECEDENCE
            addUrlPatterns("/*")
        }
}
```

---

## 6. Módulo `messaging`

### `messaging/build.gradle.kts`

```kotlin
plugins {
    id("kotlin-spring-conventions")
}

dependencies {
    api("org.springframework.kafka:spring-kafka")
    api("org.springframework.boot:spring-boot-starter")
}
```

### `EventEnvelope.kt`

```kotlin
package com.splitwise.messaging

import com.fasterxml.jackson.databind.JsonNode
import java.time.Instant
import java.util.UUID

data class EventEnvelope(
    val eventId: UUID,
    val eventType: String,
    val eventVersion: Int,
    val occurredAt: Instant,
    val producer: String,
    val traceId: String?,
    val payload: JsonNode,
)
```

**Envelope em JSON:**
```json
{
  "eventId": "uuid",
  "eventType": "expense.created",
  "eventVersion": 1,
  "occurredAt": "2026-01-15T10:00:00Z",
  "producer": "ms-expense",
  "traceId": "4bf92f...",
  "payload": { "groupId": "uuid", "amount": 1000 }
}
```

### `EventPublisher.kt`

```kotlin
package com.splitwise.messaging

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component

private val log = KotlinLogging.logger {}

@Component
class EventPublisher(
    private val kafka: KafkaTemplate<String, EventEnvelope>,
) {
    fun publish(topic: String, partitionKey: String, event: EventEnvelope) {
        kafka.send(topic, partitionKey, event).whenComplete { _, err ->
            if (err != null) log.error(err) { "kafka_publish_failed topic=$topic key=$partitionKey" }
        }
    }
}
```

### `KafkaTopics.kt`

```kotlin
package com.splitwise.messaging

object KafkaTopics {
    const val EXPENSES    = "expenses"
    const val BALANCES    = "balances"
    const val SETTLEMENTS = "settlements"
}
```

### `DlqPublisher.kt`

```kotlin
package com.splitwise.messaging

import org.springframework.kafka.core.KafkaTemplate
import org.springframework.stereotype.Component

@Component
class DlqPublisher(
    private val kafka: KafkaTemplate<String, ByteArray>,
) {
    fun send(originalTopic: String, key: String, rawValue: ByteArray) {
        kafka.send("$originalTopic.DLQ", key, rawValue)
    }
}
```

### `PoisonPillException.kt`

```kotlin
package com.splitwise.messaging

class PoisonPillException(message: String, cause: Throwable? = null) :
    RuntimeException(message, cause)
```

### `MessagingAutoConfig.kt`

```kotlin
package com.splitwise.messaging

import org.springframework.context.annotation.Configuration
import org.springframework.kafka.annotation.EnableKafka

@Configuration
@EnableKafka
class MessagingAutoConfig
```

---

## 7. Microserviço `ms-auth` (completo)

### `ms-auth/build.gradle.kts`

```kotlin
plugins {
    id("spring-boot-service-conventions")
}

dependencies {
    implementation("org.springframework.security:spring-security-crypto")
}
```

### `AuthApplication.kt`

```kotlin
package com.splitwise.auth

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = ["com.splitwise.auth", "com.splitwise.shared", "com.splitwise.messaging"],
)
@ConfigurationPropertiesScan
class AuthApplication

fun main(args: Array<String>) {
    runApplication<AuthApplication>(*args)
}
```

### `User.kt` (domínio)

```kotlin
package com.splitwise.auth.feature.user

import com.splitwise.shared.validation.DomainValidator
import com.splitwise.shared.validation.Validatable
import java.time.Instant
import java.util.UUID

data class User(
    val id: UUID,
    val email: String,
    val name: String,
    val passwordHash: ByteArray,
    val activated: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deleted: Boolean,
    val version: Long,
) : Validatable {

    override fun validate(v: DomainValidator) {
        v.checkStringBetween(name, 3, 100, "name", "entre 3 e 100 caracteres")
        v.check(email.contains("@"), "email", "inválido")
    }

    override fun equals(other: Any?): Boolean = other is User && id == other.id
    override fun hashCode(): Int = id.hashCode()
}
```

### `UserRepository.kt`

```kotlin
package com.splitwise.auth.feature.user

import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.*

@Repository
class UserRepository(
    private val jdbc: NamedParameterJdbcTemplate,
) {
    private val row: RowMapper<User> = RowMapper { rs, _ ->
        User(
            id = rs.getObject("id", UUID::class.java),
            email = rs.getString("email"),
            name = rs.getString("name"),
            passwordHash = rs.getBytes("password_hash"),
            activated = rs.getBoolean("activated"),
            createdAt = rs.getTimestamp("created_at").toInstant(),
            updatedAt = rs.getTimestamp("updated_at").toInstant(),
            deleted = rs.getBoolean("deleted"),
            version = rs.getLong("version"),
        )
    }

    fun insert(user: User) {
        jdbc.update(
            """
            INSERT INTO auth.users (id, email, name, password_hash, activated,
                                    created_at, updated_at, deleted, version)
            VALUES (:id, :email, :name, :passwordHash, :activated, now(), now(), false, 0)
            """.trimIndent(),
            mapOf(
                "id" to user.id,
                "email" to user.email,
                "name" to user.name,
                "passwordHash" to user.passwordHash,
                "activated" to user.activated,
            ),
        )
    }

    fun findByEmail(email: String): User? = jdbc.query(
        "SELECT * FROM auth.users WHERE email = :email AND deleted = false",
        mapOf("email" to email.lowercase()),
        row,
    ).firstOrNull()

    fun findById(id: UUID): User? = jdbc.query(
        "SELECT * FROM auth.users WHERE id = :id AND deleted = false",
        mapOf("id" to id),
        row,
    ).firstOrNull()
}
```

### `AuthService.kt` (login + refresh)

```kotlin
package com.splitwise.auth.feature.auth

import com.splitwise.auth.feature.user.UserRepository
import com.splitwise.auth.feature.user.dto.LoginResponse
import com.splitwise.shared.exception.UnauthorizedException
import com.splitwise.shared.security.JwtService
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import java.util.*

@Service
class AuthService(
    private val userRepo: UserRepository,
    private val refreshRepo: RefreshTokenRepository,
    private val jwt: JwtService,
    private val bcrypt: BCryptPasswordEncoder = BCryptPasswordEncoder(12),
) {
    fun login(email: String, password: String): LoginResponse {
        val user = userRepo.findByEmail(email) ?: throw UnauthorizedException()
        if (!user.activated) throw UnauthorizedException()
        if (!bcrypt.matches(password, String(user.passwordHash))) throw UnauthorizedException()

        val access = jwt.generateAccess(user.id)
        val family = UUID.randomUUID()
        val refresh = jwt.generateRefresh(user.id, family)

        refreshRepo.save(
            RefreshToken(
                id = UUID.randomUUID(),
                tokenHash = hash(refresh.token),
                userId = user.id,
                family = family,
                expiresAt = refresh.expiresAt,
                revoked = false,
            ),
        )
        return LoginResponse(access.token, access.expiresAt, refresh.token, refresh.expiresAt)
    }

    fun refresh(rawToken: String): LoginResponse {
        val claims = try { jwt.validate(rawToken) } catch (e: Exception) { throw UnauthorizedException() }
        if (claims.type != "refresh") throw UnauthorizedException()
        val stored = refreshRepo.findByHash(hash(rawToken)) ?: throw UnauthorizedException()
        if (stored.revoked) throw UnauthorizedException()

        // rotação
        refreshRepo.revoke(stored.id)
        val access = jwt.generateAccess(claims.userId)
        val newRefresh = jwt.generateRefresh(claims.userId, stored.family)
        refreshRepo.save(stored.copy(id = UUID.randomUUID(), tokenHash = hash(newRefresh.token), expiresAt = newRefresh.expiresAt))
        return LoginResponse(access.token, access.expiresAt, newRefresh.token, newRefresh.expiresAt)
    }

    private fun hash(token: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray()).joinToString("") { "%02x".format(it) }
}
```

### `AuthController.kt`

```kotlin
package com.splitwise.auth.feature.auth

import com.splitwise.auth.feature.user.dto.LoginRequest
import com.splitwise.auth.feature.user.dto.LoginResponse
import jakarta.validation.Valid
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseCookie
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/v1/auth")
class AuthController(
    private val service: AuthService,
) {
    @PostMapping("/login")
    fun login(@Valid @RequestBody req: LoginRequest): ResponseEntity<LoginResponse> {
        val tokens = service.login(req.email, req.password)
        val accessCookie = ResponseCookie.from("access_token", tokens.accessToken)
            .httpOnly(true).secure(true).path("/").sameSite("Strict").maxAge(900).build()
        val refreshCookie = ResponseCookie.from("refresh_token", tokens.refreshToken)
            .httpOnly(true).secure(true).path("/v1/auth").sameSite("Strict").maxAge(604800).build()
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, accessCookie.toString(), refreshCookie.toString())
            .body(tokens)
    }

    @PostMapping("/refresh")
    fun refresh(@CookieValue("refresh_token") token: String): LoginResponse =
        service.refresh(token)
}
```

### DTOs (`dto/`)

```kotlin
package com.splitwise.auth.feature.user.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class RegisterUserRequest(
    @field:Email @field:NotBlank val email: String,
    @field:Size(min = 3, max = 100) val name: String,
    @field:Size(min = 8) val password: String,
)

data class LoginRequest(
    @field:Email val email: String,
    @field:NotBlank val password: String,
)

data class LoginResponse(
    val accessToken: String,
    val accessExpiresAt: java.time.Instant,
    val refreshToken: String,
    val refreshExpiresAt: java.time.Instant,
)

data class UserResponse(
    val id: java.util.UUID,
    val email: String,
    val name: String,
    val activated: Boolean,
)
```

### `SecurityConfig.kt` (auth)

```kotlin
package com.splitwise.auth.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun bcrypt(): BCryptPasswordEncoder = BCryptPasswordEncoder(12)

    @Bean
    fun chain(http: HttpSecurity): SecurityFilterChain = http {
        csrf { disable() }
        sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
        authorizeHttpRequests {
            authorize("/v1/auth/login", permitAll)
            authorize("/v1/auth/refresh", permitAll)
            authorize("/v1/users/register", permitAll)
            authorize("/actuator/**", permitAll)
            authorize(anyRequest, authenticated)
        }
    }
}
```

### Migrações Flyway

`V1__create_users.sql`:
```sql
CREATE SCHEMA IF NOT EXISTS auth;

CREATE TABLE auth.users (
    id            UUID PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL,
    password_hash BYTEA NOT NULL,
    activated     BOOLEAN NOT NULL DEFAULT true,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted       BOOLEAN NOT NULL DEFAULT false,
    version       BIGINT NOT NULL DEFAULT 0
);
```

`V2__create_refresh_tokens.sql`:
```sql
CREATE TABLE auth.refresh_tokens (
    id         UUID PRIMARY KEY,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    user_id    UUID NOT NULL REFERENCES auth.users(id),
    family     UUID NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked    BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

---

## 8. Microserviço `ms-expense` (completo)

### `ms-expense/build.gradle.kts`

```kotlin
plugins {
    id("spring-boot-service-conventions")
}
```

### `ExpenseApplication.kt`

```kotlin
package com.splitwise.expense

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication(
    scanBasePackages = ["com.splitwise.expense", "com.splitwise.shared", "com.splitwise.messaging"],
)
@ConfigurationPropertiesScan
class ExpenseApplication

fun main(args: Array<String>) {
    runApplication<ExpenseApplication>(*args)
}
```

### `Expense.kt` (domínio)

```kotlin
package com.splitwise.expense.feature.expense

import com.splitwise.shared.validation.DomainValidator
import com.splitwise.shared.validation.Validatable
import java.time.LocalDate
import java.util.UUID

enum class SplitMode { equal, exact }

data class Expense(
    val id: UUID,
    val groupId: UUID,
    val paidBy: UUID,
    val amount: Long,
    val description: String,
    val splitMode: SplitMode,
    val expenseDate: LocalDate,
    val createdBy: UUID,
    val shares: List<ExpenseShare> = emptyList(),
) : Validatable {

    override fun validate(v: DomainValidator) {
        v.check(amount > 0, "amount", "deve ser > 0")
        v.checkStringBetween(description, 3, 100, "description", "entre 3 e 100 caracteres")

        if (splitMode == SplitMode.exact) {
            v.check(shares.isNotEmpty(), "shares", "obrigatório para split exact")
            v.check(shares.none { it.amount < 0 }, "shares", "valor negativo")
            v.check(shares.sumOf { it.amount } == amount, "shares", "soma deve igualar total")
            v.check(shares.any { it.userId == paidBy }, "paid_by", "pagador deve estar entre shares")
        }
    }
}

data class ExpenseShare(
    val userId: UUID,
    val amount: Long,
)
```

### `CreateExpenseRequest.kt` / `ExpenseResponse.kt` (DTOs)

```kotlin
package com.splitwise.expense.feature.expense.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.util.UUID

data class CreateExpenseRequest(
    @field:NotNull val groupId: UUID,
    @field:NotNull val paidBy: UUID,
    @field:Min(1) val amount: Long,
    @field:NotBlank @field:Size(min = 3, max = 100) val description: String,
    @field:NotNull val splitMode: String,
    @field:NotNull val expenseDate: LocalDate,
    @field:Valid val shares: List<ShareRequest> = emptyList(),
)

data class ShareRequest(
    @field:NotNull val userId: UUID,
    @field:Min(0) val amount: Long,
)

data class ExpenseResponse(
    val id: UUID,
    val groupId: UUID,
    val paidBy: UUID,
    val amount: Long,
    val description: String,
    val splitMode: String,
    val expenseDate: LocalDate,
    val shares: List<ShareResponse>,
)

data class ShareResponse(val userId: UUID, val amount: Long)
```

### `ExpenseMapper.kt` (extensions em vez de MapStruct)

```kotlin
package com.splitwise.expense.feature.expense.dto

import com.splitwise.expense.feature.expense.Expense
import com.splitwise.expense.feature.expense.ExpenseShare
import com.splitwise.expense.feature.expense.SplitMode
import java.util.UUID

fun CreateExpenseRequest.toDomain(id: UUID = UUID.randomUUID()): Expense =
    Expense(
        id = id,
        groupId = groupId,
        paidBy = paidBy,
        amount = amount,
        description = description,
        splitMode = SplitMode.valueOf(splitMode.lowercase()),
        expenseDate = expenseDate,
        createdBy = paidBy,
        shares = shares.map { ExpenseShare(it.userId, it.amount) },
    )

fun Expense.toResponse(): ExpenseResponse =
    ExpenseResponse(
        id = id,
        groupId = groupId,
        paidBy = paidBy,
        amount = amount,
        description = description,
        splitMode = splitMode.name,
        expenseDate = expenseDate,
        shares = shares.map { ShareResponse(it.userId, it.amount) },
    )
```

### `ExpenseController.kt`

```kotlin
package com.splitwise.expense.feature.expense

import com.splitwise.expense.feature.expense.dto.CreateExpenseRequest
import com.splitwise.expense.feature.expense.dto.ExpenseResponse
import com.splitwise.shared.web.Idempotent
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/v1/expenses")
class ExpenseController(
    private val service: ExpenseService,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Idempotent
    fun create(@Valid @RequestBody req: CreateExpenseRequest): ExpenseResponse =
        service.create(req)

    @GetMapping("/{id}")
    fun getById(@PathVariable id: UUID): ExpenseResponse = service.getById(id)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) = service.delete(id)
}
```

### `ExpenseService.kt`

```kotlin
package com.splitwise.expense.feature.expense

import com.splitwise.expense.feature.expense.dto.CreateExpenseRequest
import com.splitwise.expense.feature.expense.dto.ExpenseResponse
import com.splitwise.expense.feature.expense.dto.toDomain
import com.splitwise.expense.feature.expense.dto.toResponse
import com.splitwise.expense.infra.GroupClient
import com.splitwise.messaging.EventEnvelope
import com.splitwise.messaging.EventPublisher
import com.splitwise.messaging.KafkaTopics
import com.splitwise.shared.exception.NotFoundException
import com.splitwise.shared.exception.ValidationException
import com.splitwise.shared.transaction.WriteExecutor
import com.splitwise.shared.validation.DomainValidator
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID

@Service
class ExpenseService(
    private val repo: ExpenseRepository,
    private val groupClient: GroupClient,
    private val publisher: EventPublisher,
    private val writeExecutor: WriteExecutor,
    private val objectMapper: ObjectMapper,
) {
    fun create(req: CreateExpenseRequest): ExpenseResponse {
        val expense = req.toDomain()

        val v = DomainValidator()
        expense.validate(v)
        if (v.hasErrors()) throw ValidationException(v.errors())

        val group = groupClient.getGroup(expense.groupId)
        if (expense.paidBy !in group.memberIds) {
            throw ValidationException(mapOf("paid_by" to "não é membro do grupo"))
        }

        val shares = when (expense.splitMode) {
            SplitMode.equal -> ShareCalculator.equal(expense.amount, group.memberIds)
            SplitMode.exact -> expense.shares
        }
        val enriched = expense.copy(shares = shares)

        val v2 = DomainValidator()
        enriched.validate(v2)
        if (v2.hasErrors()) throw ValidationException(v2.errors())

        val created = writeExecutor.execute(
            work = {
                repo.insert(enriched)
                repo.insertShares(enriched.id, shares)
                enriched
            },
            afterCommit = listOf { publishCreated(enriched) },
        )
        return created.toResponse()
    }

    fun getById(id: UUID): ExpenseResponse =
        repo.findById(id)?.toResponse() ?: throw NotFoundException("expense")

    fun delete(id: UUID) {
        if (!repo.softDelete(id)) throw NotFoundException("expense")
    }

    private fun publishCreated(e: Expense) {
        val payloadNode = objectMapper.valueToTree<com.fasterxml.jackson.databind.JsonNode>(
            mapOf("groupId" to e.groupId.toString(), "amount" to e.amount),
        )
        publisher.publish(
            topic = KafkaTopics.EXPENSES,
            partitionKey = e.groupId.toString(),
            event = EventEnvelope(
                eventId = UUID.randomUUID(),
                eventType = "expense.created",
                eventVersion = 1,
                occurredAt = Instant.now(),
                producer = "ms-expense",
                traceId = null,
                payload = payloadNode,
            ),
        )
    }
}
```

### `ExpenseRepository.kt`

```kotlin
package com.splitwise.expense.feature.expense

import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Repository
import java.util.*

@Repository
class ExpenseRepository(
    private val jdbc: NamedParameterJdbcTemplate,
) {
    private val row: RowMapper<Expense> = RowMapper { rs, _ ->
        Expense(
            id = rs.getObject("id", UUID::class.java),
            groupId = rs.getObject("group_id", UUID::class.java),
            paidBy = rs.getObject("paid_by", UUID::class.java),
            amount = rs.getLong("amount"),
            description = rs.getString("description"),
            splitMode = SplitMode.valueOf(rs.getString("split_mode")),
            expenseDate = rs.getDate("expense_date").toLocalDate(),
            createdBy = rs.getObject("created_by", UUID::class.java),
        )
    }

    fun insert(e: Expense) {
        jdbc.update(
            """
            INSERT INTO exp.expenses (id, group_id, paid_by, amount, description, split_mode,
                                      expense_date, created_by, created_at, updated_at, deleted, version)
            VALUES (:id, :groupId, :paidBy, :amount, :description, :splitMode,
                    :expenseDate, :createdBy, now(), now(), false, 0)
            """.trimIndent(),
            mapOf(
                "id" to e.id, "groupId" to e.groupId, "paidBy" to e.paidBy,
                "amount" to e.amount, "description" to e.description,
                "splitMode" to e.splitMode.name, "expenseDate" to e.expenseDate,
                "createdBy" to e.createdBy,
            ),
        )
    }

    fun insertShares(expenseId: UUID, shares: List<ExpenseShare>) {
        val params = shares.map {
            mapOf("id" to UUID.randomUUID(), "expenseId" to expenseId,
                  "userId" to it.userId, "amount" to it.amount)
        }.toTypedArray()
        jdbc.batchUpdate(
            "INSERT INTO exp.expense_shares (id, expense_id, user_id, amount) " +
                "VALUES (:id, :expenseId, :userId, :amount)",
            params,
        )
    }

    fun findById(id: UUID): Expense? = jdbc.query(
        "SELECT * FROM exp.expenses WHERE id = :id AND deleted = false",
        mapOf("id" to id), row,
    ).firstOrNull()

    fun softDelete(id: UUID): Boolean = jdbc.update(
        "UPDATE exp.expenses SET deleted = true, updated_at = now(), version = version + 1 " +
            "WHERE id = :id AND deleted = false",
        mapOf("id" to id),
    ) > 0

    fun findByGroup(groupId: UUID): List<Expense> = jdbc.query(
        "SELECT * FROM exp.expenses WHERE group_id = :gid AND deleted = false",
        mapOf("gid" to groupId), row,
    )
}
```

### `ShareCalculator.kt`

```kotlin
package com.splitwise.expense.feature.expense

import java.util.UUID

object ShareCalculator {

    fun equal(total: Long, users: Collection<UUID>): List<ExpenseShare> {
        val sorted = users.sortedBy { it.toString() }
        val n = sorted.size.toLong()
        val base = total / n
        val residue = total % n
        return sorted.mapIndexed { i, userId ->
            ExpenseShare(userId, base + if (i < residue) 1 else 0)
        }
    }
}
```

### `GroupClient.kt`

```kotlin
package com.splitwise.expense.infra

import com.splitwise.shared.exception.ApiException
import com.splitwise.shared.exception.NotFoundException
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.RestClient
import java.util.UUID

data class GroupDto(
    val id: UUID,
    val name: String,
    val memberIds: Set<UUID>,
)

@Component
class GroupClient(
    builder: RestClient.Builder,
    @Value("\${clients.group.base-url}") baseUrl: String,
) {
    private val http: RestClient = builder.baseUrl(baseUrl).build()

    fun getGroup(id: UUID): GroupDto = try {
        http.get().uri("/v1/groups/{id}", id).retrieve().body(GroupDto::class.java)!!
    } catch (ex: HttpClientErrorException.NotFound) {
        throw NotFoundException("group")
    } catch (ex: HttpServerErrorException) {
        throw ApiException(HttpStatus.SERVICE_UNAVAILABLE, "unavailable", "grupo indisponível", ex)
    }
}
```

### Migração Flyway (`V1__create_expenses.sql`)

```sql
CREATE SCHEMA IF NOT EXISTS exp;

CREATE TABLE exp.expenses (
    id            UUID PRIMARY KEY,
    group_id      UUID NOT NULL,
    paid_by       UUID NOT NULL,
    amount        BIGINT NOT NULL CHECK (amount > 0),
    description   VARCHAR(100) NOT NULL,
    split_mode    VARCHAR(10) NOT NULL CHECK (split_mode IN ('equal','exact')),
    expense_date  DATE NOT NULL,
    created_by    UUID NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    deleted       BOOLEAN NOT NULL DEFAULT false,
    version       BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_expenses_group ON exp.expenses(group_id) WHERE deleted = false;

CREATE TABLE exp.expense_shares (
    id         UUID PRIMARY KEY,
    expense_id UUID NOT NULL REFERENCES exp.expenses(id) ON DELETE CASCADE,
    user_id    UUID NOT NULL,
    amount     BIGINT NOT NULL CHECK (amount >= 0),
    UNIQUE(expense_id, user_id)
);

CREATE TABLE exp.idempotency_keys (
    key             TEXT PRIMARY KEY,
    endpoint        TEXT NOT NULL,
    response_status INT NOT NULL,
    response_body   BYTEA NOT NULL,
    content_type    TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
```

---

## 9. Microserviço `ms-balance` (recálculo via Kafka)

### `ms-balance/build.gradle.kts`

```kotlin
plugins {
    id("spring-boot-service-conventions")
}
```

### `BalanceService.kt`

```kotlin
package com.splitwise.balance.feature.balance

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.*

@Service
class BalanceService(
    private val expenseClient: ExpenseClient,
    private val settlementRepo: SettlementRepository,
    private val balanceRepo: BalanceRepository,
) {
    @Transactional
    fun recalculate(groupId: UUID) {
        val expenses = expenseClient.listByGroup(groupId)
        val settlements = settlementRepo.findByGroupId(groupId)

        val balances = mutableMapOf<UUID, Long>()
        expenses.forEach { e ->
            balances.merge(e.paidBy, e.amount, Long::plus)
            e.shares.forEach { s -> balances.merge(s.userId, -s.amount, Long::plus) }
        }
        settlements.forEach { s ->
            balances.merge(s.fromUserId, s.amount, Long::plus)
            balances.merge(s.toUserId, -s.amount, Long::plus)
        }
        balanceRepo.replaceAll(groupId, balances)
    }
}
```

### `ExpenseCreatedConsumer.kt`

```kotlin
package com.splitwise.balance.feature.balance

import com.splitwise.messaging.DlqPublisher
import com.splitwise.messaging.EventEnvelope
import com.splitwise.messaging.KafkaTopics
import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component
import java.util.UUID

private val log = KotlinLogging.logger {}

@Component
class ExpenseCreatedConsumer(
    private val service: BalanceService,
    private val dlq: DlqPublisher,
) {
    @KafkaListener(topics = [KafkaTopics.EXPENSES], groupId = "ms-balance")
    fun handle(record: ConsumerRecord<String, EventEnvelope>, ack: Acknowledgment) {
        try {
            val groupId = UUID.fromString(record.value().payload.get("groupId").asText())
            service.recalculate(groupId)
            ack.acknowledge()
        } catch (ex: Exception) {
            log.error(ex) { "event_failed event_id=${record.value().eventId}" }
            dlq.send(record.topic(), record.key() ?: "", record.value().toString().toByteArray())
            ack.acknowledge()
        }
    }
}
```

### `Minimizer.kt` (heurística gulosa)

```kotlin
package com.splitwise.balance.feature.balance

import java.util.UUID

data class Transfer(val from: UUID, val to: UUID, val amount: Long)

object Minimizer {
    fun minimize(balances: Map<UUID, Long>): List<Transfer> {
        val creditors = balances.filter { it.value > 0 }
            .map { mutableMapOf("id" to it.key, "amt" to it.value) }
            .sortedByDescending { it["amt"]!! }.toMutableList()
        val debtors = balances.filter { it.value < 0 }
            .map { mutableMapOf("id" to it.key, "amt" to it.value) }
            .sortedBy { it["amt"]!! }.toMutableList()

        val out = mutableListOf<Transfer>()
        var i = 0; var j = 0
        while (i < debtors.size && j < creditors.size) {
            val amt = minOf(-(debtors[i]["amt"] as Long), creditors[j]["amt"] as Long)
            out += Transfer(debtors[i]["id"] as UUID, creditors[j]["id"] as UUID, amt)
            debtors[i]["amt"] = (debtors[i]["amt"] as Long) + amt
            creditors[j]["amt"] = (creditors[j]["amt"] as Long) - amt
            if (debtors[i]["amt"] == 0L) i++
            if (creditors[j]["amt"] == 0L) j++
        }
        return out
    }
}
```

---

## 10. Autenticação/autorização (todos os serviços)

Além do `ms-auth` (que gera tokens), os demais serviços apenas **validam** o JWT com as mesmas chaves RSA. `SecurityConfig` padrão:

```kotlin
package com.splitwise.expense.config

import com.splitwise.shared.security.JwtAuthenticationFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtFilter: JwtAuthenticationFilter,
) {
    @Bean
    fun chain(http: HttpSecurity): SecurityFilterChain = http {
        csrf { disable() }
        sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
        authorizeHttpRequests {
            authorize("/actuator/**", permitAll)
            authorize(anyRequest, authenticated)
        }
        addFilterBefore<UsernamePasswordAuthenticationFilter>(jwtFilter)
        exceptionHandling {
            authenticationEntryPoint = org.springframework.security.web.authentication.HttpStatusEntryPoint(
                org.springframework.http.HttpStatus.UNAUTHORIZED,
            )
        }
    }
}
```

---

## 11. Observabilidade

- **Micrometer + OTel bridge** — cada request HTTP, chamada REST e consumo Kafka instrumentados automaticamente.
- Prometheus em `/actuator/prometheus`.
- Jaeger via OTLP HTTP em `http://localhost:4318/v1/traces`.
- Logs estruturados com `kotlin-logging`.

Configuração em `application.yml` (ver seção 12).

---

## 12. Configuração

### `application.yml` (padrão — copiar e ajustar por serviço)

```yaml
server:
  port: ${SERVER_PORT:8080}

spring:
  application:
    name: ms-expense
  datasource:
    url: ${DB_DSN:jdbc:postgresql://localhost:5432/splitwise?currentSchema=exp}
    username: ${DB_USER:app}
    password: ${DB_PASSWORD:app}
    hikari:
      maximum-pool-size: ${DB_MAX_OPEN_CONNS:25}
      minimum-idle: ${DB_MAX_IDLE_CONNS:25}
      idle-timeout: ${DB_MAX_IDLE_TIME:15m}
  data:
    redis:
      host: ${CACHE_HOST:localhost}
      port: ${CACHE_PORT:6379}
  kafka:
    bootstrap-servers: ${KAFKA_BROKERS:localhost:9092}
    producer:
      acks: all
      properties:
        enable.idempotence: true
        max.in.flight.requests.per.connection: 1
        retries: 5
    consumer:
      enable-auto-commit: false
      auto-offset-reset: earliest
  flyway:
    schemas: ${DB_SCHEMA:exp}
    locations: classpath:db/migration

jwt:
  private-key-path: ${PRIVATE_KEY_PATH:/secrets/jwt_private.pem}
  public-key-path: ${PUBLIC_KEY_PATH:/secrets/jwt_public.pem}
  issuer: ${JWT_ISSUER:splitwise-api}
  audience: ${JWT_AUDIENCE:splitwise-clients}
  access-ttl: PT15M
  refresh-ttl: P7D

clients:
  group:
    base-url: ${GROUP_BASE_URL:http://localhost:8081}
  expense:
    base-url: ${EXPENSE_BASE_URL:http://localhost:8082}

management:
  endpoints.web.exposure.include: health,info,prometheus
  tracing.sampling.probability: ${OTEL_SAMPLING:1.0}
  otlp.tracing.endpoint: ${JAEGER_ENDPOINT:http://localhost:4318/v1/traces}
```

**Portas sugeridas:** `ms-auth=8080`, `ms-group=8081`, `ms-expense=8082`, `ms-balance=8083`.

---

## 13. Testes

### Controller com `MockMvc` + `MockK`

```kotlin
package com.splitwise.expense.feature.expense

import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.util.*

@WebMvcTest(ExpenseController::class)
class ExpenseControllerTest {
    @Autowired lateinit var mvc: MockMvc
    @MockkBean lateinit var service: ExpenseService

    @Test
    fun `creates expense`() {
        every { service.create(any()) } returns com.splitwise.expense.feature.expense.dto.ExpenseResponse(
            id = UUID.randomUUID(),
            groupId = UUID.randomUUID(),
            paidBy = UUID.randomUUID(),
            amount = 1000L,
            description = "almoço",
            splitMode = "equal",
            expenseDate = java.time.LocalDate.now(),
            shares = emptyList(),
        )

        mvc.post("/v1/expenses") {
            header("Idempotency-Key", UUID.randomUUID().toString())
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "groupId": "${UUID.randomUUID()}",
                  "paidBy": "${UUID.randomUUID()}",
                  "amount": 1000,
                  "description": "almoço",
                  "splitMode": "equal",
                  "expenseDate": "${java.time.LocalDate.now()}"
                }
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.amount") { value(1000) }
        }
    }
}
```

### Consumer com `MockK`

```kotlin
@SpringBootTest
class ExpenseCreatedConsumerTest {
    @Autowired lateinit var consumer: ExpenseCreatedConsumer
    @MockkBean lateinit var service: BalanceService

    @Test
    fun `recalculates on expense created`() {
        val envelope = com.splitwise.messaging.EventEnvelope(
            eventId = UUID.randomUUID(),
            eventType = "expense.created",
            eventVersion = 1,
            occurredAt = java.time.Instant.now(),
            producer = "ms-expense",
            traceId = null,
            payload = com.fasterxml.jackson.databind.ObjectMapper()
                .valueToTree(mapOf("groupId" to UUID.randomUUID().toString())),
        )
        consumer.handle(
            org.apache.kafka.clients.consumer.ConsumerRecord("expenses", 0, 0, "k", envelope),
            io.mockk.mockk(relaxed = true),
        )
        io.mockk.verify { service.recalculate(any()) }
    }
}
```

### Integração com Testcontainers

```kotlin
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ExpenseIntegrationTest {
    companion object {
        @Container
        @JvmStatic
        val postgres = org.testcontainers.containers.PostgreSQLContainer("postgres:15-alpine")
            .withDatabaseName("splitwise")
            .withUsername("app").withPassword("app")

        @Container
        @JvmStatic
        val kafka = org.testcontainers.containers.KafkaContainer(
            org.testcontainers.utility.DockerImageName.parse("confluentinc/cp-kafka:7.6.0"),
        )
    }

    @DynamicPropertySource
    @JvmStatic
    fun props(reg: org.springframework.test.context.DynamicPropertyRegistry) {
        reg.add("spring.datasource.url", postgres::getJdbcUrl)
        reg.add("spring.datasource.username", postgres::getUsername)
        reg.add("spring.datasource.password", postgres::getPassword)
        reg.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers)
    }

    @Test fun `pipeline works`() { /* ... */ }
}
```

**Regras:**
- Controllers testados com `@WebMvcTest` + `MockMvc` + `@MockkBean` (springmockk).
- Services com `MockK` (`every { } returns { }`, `verify { }`).
- Idempotência testada reenviando a mesma `Idempotency-Key`.
- Integração ponta a ponta com Testcontainers (Postgres, Kafka).

---

## 14. Docker Compose

```yaml
services:
  postgres:
    image: postgres:15-alpine
    environment: { POSTGRES_USER: app, POSTGRES_PASSWORD: app }
    ports: ["5432:5432"]
    volumes: ["./init-db.sql:/docker-entrypoint-initdb.d/init.sql:ro"]

  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]

  kafka:
    image: apache/kafka:latest
    ports: ["9092:9092"]
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: 'broker,controller'
      KAFKA_CONTROLLER_QUORUM_VOTERS: '1@kafka:9093'
      KAFKA_LISTENERS: 'PLAINTEXT://:9092,CONTROLLER://:9093'

  jaeger:
    image: jaegertracing/all-in-one:latest
    ports: ["16686:16686", "4317:4317", "4318:4318"]

  prometheus:
    image: prom/prometheus
    ports: ["9090:9090"]
```

`init-db.sql`:

```sql
CREATE SCHEMA IF NOT EXISTS auth;
CREATE SCHEMA IF NOT EXISTS grp;
CREATE SCHEMA IF NOT EXISTS exp;
CREATE SCHEMA IF NOT EXISTS bal;
```

---

## 15. Como rodar

```bash
# gerar wrapper se ainda não existir (uma vez)
gradle wrapper --gradle-version 9.9.2

# build completo
./gradlew build

# subir infraestrutura
docker compose up -d

# rodar cada serviço (em terminais separados)
./gradlew :ms-auth:bootRun
./gradlew :ms-group:bootRun
./gradlew :ms-expense:bootRun
./gradlew :ms-balance:bootRun

# testar
./gradlew test

# buildar jar executável (por serviço)
./gradlew :ms-expense:bootJar
java -jar ms-expense/build/libs/ms-expense-1.0.0-SNAPSHOT.jar
```

**Dica de produtividade:** use `--parallel` (já ativo via `gradle.properties`) e `--continuous` para recompilar ao salvar.

---

## 16. Checklist de replicação

| Item | Onde |
|---|---|
| `settings.gradle.kts` com modules + `includeBuild("build-logic")` | raiz |
| `gradle/libs.versions.toml` como version catalog | `gradle/` |
| Convention plugins (`kotlin-spring`, `spring-boot-service`) | `build-logic/convention/src/main/kotlin/` |
| `shared` com exceptions/JWT/cache/JDBC/validator/obs | `shared/` |
| `messaging` com envelope + producer + DLQ | `messaging/` |
| Cada serviço com `feature/<dominio>/` (Kotlin) | `ms-*/src/main/kotlin/.../feature/` |
| Flyway por schema | `ms-*/src/main/resources/db/migration/` |
| Idempotência de POST | `IdempotencyFilter` + tabela `idempotency_keys` |
| JWT RS256 compartilhado | `shared/security/` |
| Kafka producer com `eventId` + `traceId` | `messaging/EventPublisher` |
| Consumer idempotente com DLQ | `ms-balance/...ExpenseCreatedConsumer` |
| Testes MockK + MockMvc + Testcontainers | `src/test/kotlin/` |
| `@ConfigurationPropertiesScan` na Application | cada `*Application.kt` |

---

## 17. Diferenças Kotlin vs Java (referência rápida)

| Conceito Java | Equivalente Kotlin |
|---|---|
| `record` | `data class` |
| Lombok `@Data`/`@RequiredArgsConstructor` | **nativo** (constructor injection, `data class`) |
| `Optional<T>` | tipo nullable (`T?`) |
| `sealed class` para erros | `open class` + subclasses concretas |
| `interface Codec<T>` | `inline fun <reified T>` |
| Mockito `@MockBean` | MockK `@MockkBean` |
| `@Slf4j` | `KotlinLogging.logger {}` |
| `ResponseEntity<T>` | mesmo (com `body<T>()` idiomático) |
| `Supplier<T>` | `() -> T` (lambda) |
| MapStruct | extension functions |
| `@ExceptionHandler` | mesmo (`@RestControllerAdvice`) |
| `@ConfigurationProperties` | mesmo (com `data class` imutável) |

---

**Fim do guia.**
```

---

## 🧭 Resumo do que foi entregue (`BACKEND.md` v2)

| Seção | Conteúdo |
|---|---|
| **1–2** | Visão geral e estrutura completa do monorepo Gradle |
| **3** | Root files: `settings.gradle.kts`, `gradle.properties`, `libs.versions.toml`, `build.gradle.kts` |
| **4** | `build-logic/` completo — convention plugins prontos para copiar |
| **5** | `shared` inteiro em Kotlin (exceptions, JWT, cache, JDBC, validação, transações, idempotência, observabilidade) |
| **6** | `messaging` completo (envelope, producer, DLQ, tópicos) |
| **7** | `ms-auth` **completo** (User, AuthService com login/refresh/rotação, controllers, DTOs, SecurityConfig, Flyway) |
| **8** | `ms-expense` **completo** (domínio, DTOs, mapper via extensions, service, repository JDBC, ShareCalculator, GroupClient, Flyway) |
| **9** | `ms-balance` (BalanceService, consumer Kafka, Minimizer) |
| **10–11** | SecurityConfig por serviço + observabilidade |
| **12** | `application.yml` completo |
| **13** | Testes MockK + MockMvc + Testcontainers |
| **14–15** | Docker Compose + comandos `gradlew` |
| **16–17** | Checklist + tabela de diferenças Kotlin/Java |

Se quiser aprofundar em algum ponto específico, posso detalhar em seguida: **`ms-group` completo** (memberships/invitations), **outbox pattern** com worker `@Scheduled`, ou **setup de CI/CD** com GitHub Actions (Gradle cache, matriz de módulos).