# 📄 `SKILL.md` (v2) — Spring Boot + Kotlin + Gradle Multimódulo
```markdown
# springboot-kotlin-splitwise-patterns

| Campo | Valor |
|---|---|
| **name** | `springboot-kotlin-splitwise-patterns` |
| **description** | Padrões para microserviços Kotlin + Spring Boot 3 com Spring MVC, Gradle multimódulo (Kotlin DSL + version catalog), módulo `shared` (erros, JWT, cache, JDBC, validação, transações, observabilidade) e módulo `messaging` (Kafka com OTel). Cobre estrutura de features, controllers, services, repositories, idempotência, transações e eventos. |
| **origin** | biduzilla/splitwise (adaptação Go → Kotlin/Spring Boot) |
| **stack** | Kotlin RECENTE · Spring Boot RECENTE · Gradle 9.9.2 (Kotlin DSL) · JVM 21 · PostgreSQL 15 · Redis 7 · Kafka · OpenTelemetry · Prometheus · Flyway · MockK · Testcontainers · JDBC Template |

---

# Padrões de microserviços Kotlin + Spring Boot (Splitwise-style)

Padrões reutilizáveis para construir e manter microserviços **Kotlin + Spring Boot** com Spring MVC, um módulo `shared` transversal e um módulo `messaging` para Kafka, usando **Gradle multimódulo com Kotlin DSL** e **version catalog**. Extraídos do backend Go do projeto Splitwise e traduzidos para o idioma Kotlin/Spring Boot moderno.

## Quando ativar

- Criar um novo microserviço Kotlin + Spring Boot
- Estruturar features (`controller`/`service`/`repository`/`domain`/`dto`/`config`)
- Integrar o módulo `shared` (exceptions, JWT, cache, JDBC, validação, transações, observabilidade)
- Integrar o módulo `messaging` (Kafka producer/consumer com OTel)
- Implementar idempotência de POST
- Configurar filtros/interceptors (auth, rate limit, CORS, error handler global)
- Publicar/consumir eventos de domínio
- Escrever testes de controllers com `MockMvc` + `MockK`

---

## Estrutura do projeto (Gradle multimódulo)

### Layout do monorepo

```text
splitwise-backend/
├── settings.gradle.kts                     # definição dos módulos
├── build.gradle.kts                        # root: convention + common config
├── gradle.properties                       # JVM args, propriedades globais
├── gradle/
│   └── libs.versions.toml                  # version catalog (BOM central)
├── build-logic/                            # convention plugins (opcional mas recomendado)
│   └── convention/
│       ├── build.gradle.kts
│       └── src/main/kotlin/
│           ├── kotlin-spring-conventions.gradle.kts
│           └── spring-boot-service-conventions.gradle.kts
│
├── shared/                                 # biblioteca transversal (jar)
│   ├── build.gradle.kts
│   └── src/main/kotlin/com/splitwise/shared/...
│
├── messaging/                              # biblioteca Kafka (jar)
│   ├── build.gradle.kts
│   └── src/main/kotlin/com/splitwise/messaging/...
│
├── ms-auth/                                # Spring Boot app
│   ├── build.gradle.kts
│   └── src/main/kotlin/com/splitwise/auth/...
│
├── ms-group/
├── ms-expense/
├── ms-balance/
└── docker-compose.yml
```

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

// Inclui os convention plugins (build-logic) para reuso de configuração
includeBuild("build-logic")

// Plugin management para resolução de plugins
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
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
micrometer        = "1.13.5"
otelExporter      = "1.42.1"
testcontainers    = "1.20.2"
mockk             = "1.13.13"

[libraries]
# --- Spring Boot starters ---
spring-boot-starter-web             = { module = "org.springframework.boot:spring-boot-starter-web" }
spring-boot-starter-jdbc            = { module = "org.springframework.boot:spring-boot-starter-jdbc" }
spring-boot-starter-security        = { module = "org.springframework.boot:spring-boot-starter-security" }
spring-boot-starter-data-redis      = { module = "org.springframework.boot:spring-boot-starter-data-redis" }
spring-boot-starter-validation      = { module = "org.springframework.boot:spring-boot-starter-validation" }
spring-boot-starter-actuator        = { module = "org.springframework.boot:spring-boot-starter-actuator" }
spring-boot-starter-kafka           = { module = "org.springframework.kafka:spring-kafka" }

# --- Kotlin ---
kotlin-stdlib-jdk8                  = { module = "org.jetbrains.kotlin:kotlin-stdlib-jdk8" }
kotlin-reflect                      = { module = "org.jetbrains.kotlin:kotlin-reflect" }
kotlin-logging                      = { module = "io.github.oshai:kotlin-logging-jvm", version.ref = "kotlinLogging" }
jackson-module-kotlin               = { module = "com.fasterxml.jackson.module:jackson-module-kotlin" }

# --- JWT ---
jjwt-api                            = { module = "io.jsonwebtoken:jjwt-api", version.ref = "jjwt" }
jjwt-impl                           = { module = "io.jsonwebtoken:jjwt-impl", version.ref = "jjwt" }
jjwt-jackson                        = { module = "io.jsonwebtoken:jjwt-jackson", version.ref = "jjwt" }

# --- Rate limiting ---
bucket4j-core                       = { module = "com.bucket4j:bucket4j-core", version.ref = "bucket4j" }

# --- Persistência ---
postgresql                          = { module = "org.postgresql:postgresql", version.ref = "postgres" }
flyway-core                         = { module = "org.flywaydb:flyway-core", version.ref = "flyway" }
flyway-postgres                     = { module = "org.flywaydb:flyway-database-postgresql", version.ref = "flyway" }

# --- Observabilidade ---
micrometer-tracing-otel             = { module = "io.micrometer:micrometer-tracing-bridge-otel" }
micrometer-registry-prometheus      = { module = "io.micrometer:micrometer-registry-prometheus" }
otel-exporter-otlp                  = { module = "io.opentelemetry:opentelemetry-exporter-otlp", version.ref = "otelExporter" }

# --- Testes ---
spring-boot-starter-test            = { module = "org.springframework.boot:spring-boot-starter-test" }
spring-security-test                = { module = "org.springframework.security:spring-security-test" }
spring-kafka-test                   = { module = "org.springframework.kafka:spring-kafka-test" }
mockk                               = { module = "io.mockk:mockk", version.ref = "mockk" }
mockk-spring                        = { module = "com.ninja-squad:springmockk", version = "4.0.2" }
testcontainers-postgres             = { module = "org.testcontainers:postgresql", version.ref = "testcontainers" }
testcontainers-kafka                = { module = "org.testcontainers:kafka", version.ref = "testcontainers" }
testcontainers-junit                = { module = "org.testcontainers:junit-jupiter", version.ref = "testcontainers" }

# --- Plugins ---
[bundles]
jjwt = ["jjwt-api", "jjwt-impl", "jjwt-jackson"]
observability = ["micrometer-tracing-otel", "micrometer-registry-prometheus", "otel-exporter-otlp"]

[plugins]
kotlin-jvm              = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-spring           = { id = "org.jetbrains.kotlin.plugin.spring", version.ref = "kotlin" }
kotlin-jpa              = { id = "org.jetbrains.kotlin.plugin.jpa", version.ref = "kotlin" }
spring-boot             = { id = "org.springframework.boot", version.ref = "springBoot" }
spring-dep-mgmt         = { id = "io.spring.dependency-management", version.ref = "springDepMgmt" }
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

subprojects {
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
        compilerOptions {
            freeCompilerArgs.add("-Xjsr305=strict")
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }
    tasks.withType<Test> {
        useJUnitPlatform()
    }
}
```

### `build-logic/convention/kotlin-spring-conventions.gradle.kts`

Convention plugin que **todos** os módulos usam. Aplica Kotlin, Spring plugin, JVM 21, dependências comuns — e evita copiar config em cada módulo.

```kotlin
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.spring")
    id("io.spring.dependency-management")
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
}

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:3.3.4"))
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("com.ninja-squad:springmockk:4.0.2")
}
```

### `build-logic/convention/spring-boot-service-conventions.gradle.kts`

Específico para os `ms-*` (apps executáveis).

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

### Layout de cada microserviço Spring Boot

```text
ms-expense/
├── build.gradle.kts
└── src/main/
    ├── kotlin/com/splitwise/expense/
    │   ├── ExpenseApplication.kt
    │   ├── config/                       # SecurityConfig, KafkaConfig, WebConfig
    │   ├── feature/
    │   │   └── expense/
    │   │       ├── ExpenseController.kt
    │   │       ├── ExpenseService.kt
    │   │       ├── ExpenseRepository.kt
    │   │       ├── Expense.kt            # data class + validate()
    │   │       ├── ExpenseShare.kt
    │   │       ├── dto/
    │   │       │   ├── CreateExpenseRequest.kt
    │   │       │   ├── ExpenseResponse.kt
    │   │       │   └── ExpenseMapper.kt   # extension functions
    │   │       └── event/
    │   │           └── ExpenseCreatedPayload.kt
    │   └── infra/
    │       └── GroupClient.kt
    └── resources/
        ├── application.yml
        └── db/migration/
            └── V1__create_expenses.sql
```

### `ms-expense/build.gradle.kts`

```kotlin
plugins {
    id("spring-boot-service-conventions")
}
```

**Só isso.** Toda a configuração comum vem do convention plugin. Para customizações específicas:

```kotlin
plugins {
    id("spring-boot-service-conventions")
}

dependencies {
    // extras só deste módulo
    implementation("com.bucket4j:bucket4j-core:8.10.1")
}
```

### Entrypoint (`ExpenseApplication.kt`)

```kotlin
@SpringBootApplication(
    scanBasePackages = ["com.splitwise.expense", "com.splitwise.shared", "com.splitwise.messaging"],
)
class ExpenseApplication

fun main(args: Array<String>) {
    runApplication<ExpenseApplication>(*args)
}
```

> **Nota Kotlin:** `runApplication<T>()` é o idiomático (vem do `spring-boot-starter` + Kotlin extensions). O `object` com `@JvmStatic` é desnecessário — use `fun main()` top-level.

---

## Camada HTTP (Spring MVC + Kotlin)

### Controller

```kotlin
@RestController
@RequestMapping("/v1/expenses")
@Validated
class ExpenseController(
    private val service: ExpenseService,
) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Idempotent
    fun create(@Valid @RequestBody req: CreateExpenseRequest): ExpenseResponse =
        service.create(req)

    @GetMapping("/{id}")
    fun getById(@PathVariable id: UUID): ExpenseResponse =
        service.getById(id)

    @GetMapping
    fun list(@Valid filter: ExpenseFilter): Page<ExpenseResponse> =
        service.list(filter)

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody req: UpdateExpenseRequest,
    ): ExpenseResponse = service.update(id, req)

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID) = service.delete(id)
}
```

### Regras (Kotlin-idiomáticas)

- Controllers **só orquestram** — nada de SQL, nada de regra de negócio.
- Body sempre via `@RequestBody @Valid` (Bean Validation aplicado automaticamente).
- Erros **sempre** delegados ao `@RestControllerAdvice` — nada de `ResponseEntity.status(...)` manual fora de handlers de erro.
- Endpoints `POST` de criação marcados com `@Idempotent`.
- **Nunca** use `!!` — deixe o Kotlin type system (nullable types) fazer o trabalho. Se precisar de `!!`, é bug de design.
- Prefira **expression bodies** (`fun x() = ...`) quando o corpo é uma única expressão.
- Não precisa de `@RequiredArgsConstructor` (Lombok): **constructor injection** é nativa em Kotlin.

---

## Módulo `shared`

Estrutura (dentro de `shared/src/main/kotlin/com/splitwise/shared/`):

```text
shared/
├── exception/
│   ├── ApiException.kt
│   ├── ValidationException.kt
│   ├── NotFoundException.kt
│   ├── ForbiddenException.kt
│   ├── ConflictException.kt
│   ├── UnauthorizedException.kt
│   ├── ApiError.kt
│   └── GlobalExceptionHandler.kt       # @RestControllerAdvice
├── security/
│   ├── JwtService.kt
│   ├── JwtServiceImpl.kt
│   ├── JwtProperties.kt                # @ConfigurationProperties
│   ├── Claims.kt
│   ├── JwtAuthenticationFilter.kt
│   ├── RequireActivatedUserFilter.kt
│   └── SecurityAutoConfig.kt
├── cache/
│   ├── CacheService.kt                 # interface
│   ├── RedisCacheService.kt
│   ├── CacheUtils.kt                   # fetchOrCache (inline + reified)
│   └── CacheAutoConfig.kt
├── persistence/
│   ├── JdbcAutoConfig.kt
│   ├── BaseEntity.kt                   # interface (não data class!)
│   └── PageRequest.kt
├── web/
│   ├── ApiResponse.kt
│   ├── CorsConfig.kt
│   ├── RateLimitFilter.kt
│   ├── RequestIdFilter.kt
│   ├── IdempotencyFilter.kt
│   ├── IdempotencyRepository.kt
│   ├── Idempotent.kt                   # @Idempotent
│   └── WebAutoConfig.kt
├── validation/
│   ├── DomainValidator.kt
│   └── Validatable.kt
├── transaction/
│   ├── WriteExecutor.kt
│   └── TransactionAutoConfig.kt
└── observability/
    ├── ObservabilityAutoConfig.kt
    ├── MetricsFilter.kt
    ├── LoggingFilter.kt
    └── RecoverPanicFilter.kt
```

### `exception` — erros tipados (sealed + data class)

```kotlin
package com.splitwise.shared.exception

import org.springframework.http.HttpStatus

open class ApiException(
    val status: HttpStatus,
    val code: String,
    val publicMessage: String,
    cause: Throwable? = null,
) : RuntimeException(publicMessage, cause)

class ValidationException(
    val fields: Map<String, String>,
) : ApiException(
    status = HttpStatus.UNPROCESSABLE_ENTITY,
    code = "validation_error",
    publicMessage = "dados inválidos",
)

class NotFoundException(resource: String) : ApiException(
    status = HttpStatus.NOT_FOUND,
    code = "not_found",
    publicMessage = "$resource não encontrado",
)

class ForbiddenException : ApiException(
    status = HttpStatus.FORBIDDEN,
    code = "forbidden",
    publicMessage = "acesso negado",
)

class ConflictException(msg: String = "conflito de estado") : ApiException(
    status = HttpStatus.CONFLICT,
    code = "conflict",
    publicMessage = msg,
)

class UnauthorizedException : ApiException(
    status = HttpStatus.UNAUTHORIZED,
    code = "unauthorized",
    publicMessage = "não autenticado",
)
```

`ApiError` — o payload público:

```kotlin
package com.splitwise.shared.exception

data class ApiError(
    val code: String,
    val message: String,
    val fields: Map<String, String>? = null,
)
```

`GlobalExceptionHandler`:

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
        return ResponseEntity.status(ex.status)
            .body(ApiError(ex.code, ex.publicMessage))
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

**Regras:**
- Erros de negócio → `throw ApiException(...)` (ou subclasse) com código e mensagem pública.
- `ValidationException` → **422**; ausência de auth → **401**; idempotência conflitante → **409**.
- `Exception` genérica → **500** + log com stacktrace.
- **`sealed class` é tentador, mas `open class` + subclasses concretas** funciona melhor com `@ExceptionHandler` do Spring (que casa por tipo exato, não por `when`).

### `security` — JWT RS256

```kotlin
package com.splitwise.shared.security

import java.time.Duration
import java.util.UUID

interface JwtService {
    fun generateAccess(userId: UUID): GeneratedToken
    fun generateRefresh(userId: UUID, family: UUID): GeneratedToken
    fun validate(token: String): Claims
}

data class GeneratedToken(val token: String, val expiresAt: java.time.Instant)

data class Claims(
    val userId: UUID,
    val type: String,
    val jti: UUID,
    val expiresAt: java.time.Instant,
)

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

`JwtServiceImpl`:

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
    private val props = props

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

**Claims padrão:**
```json
{ "sub": "uuid", "iss": "splitwise-api", "aud": "splitwise-clients",
  "type": "access", "jti": "uuid", "iat": 0, "exp": 0 }
```

**Regras:**
- Chaves via `PRIVATE_KEY_PATH` / `PUBLIC_KEY_PATH` — nunca embutir no JAR.
- `JwtAuthenticationFilter` extrai `Authorization: Bearer` (ou cookie httpOnly) e injeta `Authentication` no `SecurityContext`.

### `cache` — Redis com read-through (inline + reified)

```kotlin
package com.splitwise.shared.cache

import java.time.Duration
import java.util.Optional

interface CacheService {
    fun get(key: String): ByteArray?
    fun set(key: String, value: ByteArray, ttl: Duration)
    fun delete(key: String)
    fun deleteByPrefix(prefix: String)
    fun setIfAbsent(key: String, value: ByteArray, ttl: Duration): Boolean
    fun exists(key: String): Boolean
}

object CacheUtils {
    inline fun <reified T : Any> fetchOrCache(
        cache: CacheService,
        key: String,
        ttl: Duration,
        objectMapper: com.fasterxml.jackson.databind.ObjectMapper,
        crossinline loader: () -> T,
    ): T {
        cache.get(key)?.let { return objectMapper.readValue(it, T::class.java) }
        val value = loader()
        cache.set(key, objectMapper.writeValueAsBytes(value), ttl)
        return value
    }
}
```

> **Nota Kotlin:** `inline fun <reified T>` é o equivalente Kotlin da "generic factory" Go. Elimina `Class<T>` no call site e é a solução idiomática para "read-through cache" tipado.

Uso:

```kotlin
val members = CacheUtils.fetchOrCache(
    cache = cache,
    key = "ms-group:group:$groupId:members",
    ttl = Duration.ofMinutes(5),
    objectMapper = objectMapper,
) { groupRepo.findMembers(groupId) }
```

**Regras:**
- **TTL sempre explícito** (nunca `null`).
- Prefixo por serviço + domínio: `ms-group:group:<id>:members`.
- Invalidação **após commit** (`@TransactionalEventListener(phase = AFTER_COMMIT)`).

### `persistence` — PostgreSQL

```kotlin
package com.splitwise.shared.persistence

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.jdbc.core.JdbcTemplate
import javax.sql.DataSource

@Configuration
class JdbcAutoConfig {
    @Bean
    fun jdbcTemplate(ds: DataSource): JdbcTemplate = JdbcTemplate(ds)
}
```

`BaseEntity` — em Kotlin, **interface** (não `data class` abstrata, que não existe):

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

**Regras por serviço:**
- Um **schema por microserviço** (`auth`, `grp`, `exp`, `bal`).
- **Sem FK entre schemas** — integridade via aplicação + eventos.
- Migrações **Flyway** em `src/main/resources/db/migration`, uma pasta/versão por serviço.
- Entidades de domínio são **`data class` imutáveis** (o estado muda via `copy()`, e o repositório faz o `UPDATE`).

### `transaction` — `WriteExecutor`

```kotlin
package com.splitwise.shared.transaction

import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.transaction.support.TransactionTemplate
import java.util.function.Supplier

@Component
class WriteExecutor(
    private val tx: TransactionTemplate,
) {

    fun <T> execute(work: () -> T, afterCommit: List<() -> Unit> = emptyList()): T {
        val result = tx.execute { work() }
            ?: error("TransactionTemplate returned null — should not happen")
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

> **Nota Kotlin:** em vez de `Supplier<T>`, use `() -> T` (lambda Kotlin). Com `@Transactional` na service (`@Transactional fun ...`), o `WriteExecutor` é opcional; útil quando há hooks `afterCommit`.

**Regras:**
- Repositórios usam `JdbcTemplate` — transação vem do `TransactionTemplate`/`@Transactional`.
- Efeitos colaterais (cache, eventos) **fora** da transação ou via `AFTER_COMMIT`.
- Aninhamento: `TransactionTemplate` reutiliza a transação via `TransactionSynchronizationManager`.

### `validation` — declarativa (extension function opcional)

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

fun interface Validatable {
    fun validate(v: DomainValidator)
}
```

Uso no service:

```kotlin
val v = DomainValidator()
expense.validate(v)
if (v.hasErrors()) throw ValidationException(v.errors())
```

**Regras:**
- Validação de **domínio** mora no `model` (implementa `Validatable`).
- Validação de **contrato** (JSON) fica no DTO com Bean Validation (`@field:NotNull`, `@field:Size`, etc.).
- Regras que dependem de outros serviços (membership) ficam no **service**.

### `web` — helpers

- `IdempotencyFilter` (ver seção Idempotência).
- `RequestIdFilter` gera/propaga `X-Request-ID`.
- `RateLimitFilter` com Bucket4j.
- `CorsConfig` com origens via env.

### `observability`

- **Micrometer + OTel bridge**.
- `RecoverPanicFilter` → captura exceptions não tratadas.
- `MetricsFilter` → latência/status/rota.
- `LoggingFilter` → log JSON com `trace_id`, `request_id`.

**Regras:**
- Labels Prometheus de **baixa cardinalidade** (nunca `user_id`/`group_id`).
- Toda chamada externa (HTTP, Kafka, DB) propaga `traceparent`.
- Logs estruturados com `kotlin-logging` (`KotlinLogging.logger {}`).

---

## Filtros e Interceptors (Kotlin)

```kotlin
package com.splitwise.expense.config

import com.splitwise.shared.security.JwtAuthenticationFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.config.web.servlet.invoke
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val jwtFilter: JwtAuthenticationFilter,
) {
    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain = http {
        csrf { disable() }
        sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
        authorizeHttpRequests {
            authorize("/v1/auth/**", permitAll)
            authorize("/actuator/health/**", permitAll)
            authorize(anyRequest, authenticated)
        }
        addFilterBefore<UsernamePasswordAuthenticationFilter>(jwtFilter)
    }
}
```

| Componente | Responsabilidade |
|---|---|
| `RecoverPanicFilter` | Converte exception → 500 + log |
| `RequestIdFilter` | Gera/propaga `X-Request-ID` |
| `MetricsFilter` | Latência/status/rota no Prometheus |
| `LoggingFilter` | Log estruturado com `trace_id` |
| `RateLimitFilter` | Bucket4j |
| `CorsConfig` | Origens confiáveis via env |
| `JwtAuthenticationFilter` | Valida JWT, injeta `Authentication` |
| `RequireActivatedUserFilter` | Bloqueia contas inativas |
| `RequireGroupMember` (interceptor) | Autorização por grupo |
| `IdempotencyFilter` | Replay de POST com `idempotency_keys` |

**Exemplo de interceptor de membership (Kotlin):**

```kotlin
package com.splitwise.expense.config

import com.splitwise.shared.exception.ForbiddenException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import java.util.*

@Component
class RequireGroupMemberInterceptor(
    private val groupClient: GroupClient,
) : HandlerInterceptor {

    override fun preHandle(req: HttpServletRequest, res: HttpServletResponse, handler: Any): Boolean {
        val userId = SecurityContextHolder.getContext().authentication.principal as UUID
        val groupId = UUID.fromString(req.getParameter("group_id"))
        if (!groupClient.isMember(groupId, userId)) throw ForbiddenException()
        return true
    }
}
```

---

## Idempotência (Kotlin)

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

    override fun shouldNotFilter(req: HttpServletRequest) =
        req.method != "POST"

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

`IdempotencyRepository`:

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

**Regras:**
- Aplicar **apenas em `POST`** com header `Idempotency-Key`.
- Persistir `(key, endpoint, response_status, response_body, content_type)`.
- Replay devolve exatamente a resposta original.

**DDL Flyway (cada serviço):**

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

---

## Módulo `messaging` (Kafka)

### `messaging/build.gradle.kts`

```kotlin
plugins {
    id("kotlin-spring-conventions")
}

dependencies {
    implementation("org.springframework.kafka:spring-kafka")
    implementation("org.springframework.boot:spring-boot-starter")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
}
```

### Envelope de evento (data class)

```kotlin
package com.splitwise.messaging

import java.time.Instant
import java.util.UUID

data class EventEnvelope(
    val eventId: UUID,
    val eventType: String,
    val eventVersion: Int,
    val occurredAt: Instant,
    val producer: String,
    val traceId: String?,
    val payload: Map<String, Any?>,
)
```

**Regras:** `eventType` = `<dominio>.<acao-passada>`; `eventVersion` incrementa em quebra de contrato.

### Producer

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

**Configuração (`application.yml`):**

```yaml
spring:
  kafka:
    producer:
      acks: all
      properties:
        enable.idempotence: true
        max.in.flight.requests.per.connection: 1
        retries: 5
    bootstrap-servers: ${KAFKA_BROKERS:localhost:9092}
```

- **Partição pela chave** = `group_id` (ordem por agregado).
- **Publicar após commit** (via `@TransactionalEventListener`).

### Consumer

```kotlin
package com.splitwise.balance.feature.balance

import com.splitwise.messaging.*
import io.github.oshai.kotlinlogging.KotlinLogging
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component
import java.util.UUID

private val log = KotlinLogging.logger {}

@Component
class ExpenseCreatedConsumer(
    private val balanceService: BalanceService,
    private val dlqPublisher: DlqPublisher,
) {
    @KafkaListener(topics = [KafkaTopics.EXPENSES], groupId = "ms-balance")
    fun handle(record: ConsumerRecord<String, EventEnvelope>, ack: Acknowledgment) {
        try {
            val groupId = UUID.fromString(record.value().payload["group_id"] as String)
            balanceService.recalculate(groupId)
            ack.acknowledge()
        } catch (ex: Exception) {
            log.error(ex) { "event_failed event_id=${record.value().eventId}" }
            dlqPublisher.send(record)
            ack.acknowledge()
        }
    }
}
```

**Regras:**
- Commit **só após sucesso** (`AckMode.MANUAL_IMMEDIATE`).
- Poison pill → publica em `<topic>.DLQ` + ack.
- Erros transitórios → retry com backoff (`DefaultErrorHandler` + `ExponentialBackOff`), depois DLQ.
- **Consumidor idempotente** (recálculo do zero ou tabela `consumed_events`).

### Catálogo de eventos

| Evento | Produtor | Consumidor | Efeito |
|---|---|---|---|
| `expense.created` | `ms-expense` | `ms-balance` | Recalcular saldos |
| `expense.updated` | `ms-expense` | `ms-balance` | Recalcular saldos |
| `expense.deleted` | `ms-expense` | `ms-balance` | Recalcular saldos |
| `settlement.created` | `ms-balance` | — | — |
| `settlement.deleted` | `ms-balance` | — | — |

### Outbox pattern (recomendado)

1. Gravar evento em tabela `outbox` **dentro** da transação.
2. Worker (`@Scheduled`) lê `outbox`, publica no Kafka, marca como enviado.
3. Garante **at-least-once** sem perder eventos.

---

## Integração entre serviços

### Cliente HTTP (`GroupClient`) — `RestClient` idiomático

```kotlin
package com.splitwise.expense.infra

import com.splitwise.shared.exception.ApiException
import com.splitwise.shared.exception.NotFoundException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.RestClient
import java.util.*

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

    fun isMember(groupId: UUID, userId: UUID): Boolean =
        getGroup(groupId).memberIds.contains(userId)
}
```

**Regras:**
- `traceparent` propagado automaticamente pelo Micrometer.
- Timeout explícito no `RestClient` (`connectTimeout`, `readTimeout`).
- 404 → `NotFoundException`; 5xx → `ApiException(SERVICE_UNAVAILABLE)` (retry se aplicável).

---

## Testes (MockK + MockMvc + Testcontainers)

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
        every { service.create(any()) } returns ExpenseResponse(UUID.randomUUID(), 1000L)

        mvc.post("/v1/expenses") {
            header("Idempotency-Key", UUID.randomUUID().toString())
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"groupId":"...","amount":1000,"description":"almoço","splitMode":"EQUAL"}
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.amount") { value(1000) }
        }
    }
}
```

> **Nota Kotlin:** `com.ninja-squad:springmockk` permite `@MockkBean` (equivalente a `@MockBean`). Backticks em nomes de teste são idiomáticos em Kotlin (`fun \`creates expense\`()`).

### Consumer com `MockK`

```kotlin
@SpringBootTest
class ExpenseCreatedConsumerTest {
    @Autowired lateinit var consumer: ExpenseCreatedConsumer
    @MockkBean lateinit var service: BalanceService

    @Test
    fun `handles event`() {
        val envelope = EventEnvelope(
            eventId = UUID.randomUUID(),
            eventType = "expense.created",
            eventVersion = 1,
            occurredAt = Instant.now(),
            producer = "ms-expense",
            traceId = null,
            payload = mapOf("group_id" to UUID.randomUUID().toString()),
        )
        consumer.handle(
            ConsumerRecord("expenses", 0, 0, "k", envelope),
            mockk(relaxed = true),
        )
        verify { service.recalculate(any()) }
    }
}
```

**Regras:**
- Controllers testados com `@WebMvcTest` + `MockMvc`.
- Services testados com `MockK` (`every { } returns { }`, `verify { }`).
- Idempotência testada reenviando a mesma `Idempotency-Key` (espera resposta idêntica).
- Integração ponta a ponta com **Testcontainers** (`PostgreSQLContainer`, `KafkaContainer`).

---

## Configuração

### `application.yml` (padrão)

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

management:
  endpoints.web.exposure.include: health,info,prometheus
  tracing.sampling.probability: 1.0
  otlp.tracing.endpoint: ${JAEGER_ENDPOINT:http://localhost:4318/v1/traces}
```

**Regras:**
- Toda configuração via env — **nunca** hardcoded.
- Secrets via Vault/AWS SM em produção.
- `@ConfigurationProperties` (com `data class`) + `@Validated` para falhar rápido no startup.
- Habilitar `@ConfigurationPropertiesScan` na `Application`.

---

## Docker Compose de desenvolvimento

```yaml
services:
  postgres:
    image: postgres:15-alpine
    environment: { POSTGRES_USER: app, POSTGRES_PASSWORD: app }
    ports: ["5432:5432"]
  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]
  kafka:
    image: apache/kafka:latest
    ports: ["9092:9092"]
  jaeger:
    image: jaegertracing/all-in-one:latest
    ports: ["16686:16686", "4317:4317", "4318:4318"]
  prometheus:
    image: prom/prometheus
    ports: ["9090:9090"]
```

---

## Cálculos críticos (referência do domínio Splitwise)

### Divisão igual com resto determinístico (Kotlin)

```kotlin
package com.splitwise.expense.feature.expense

import java.util.*

object ShareCalculator {

    fun equal(total: Long, users: Collection<UUID>): List<ExpenseShare> {
        val sorted = users.sortedBy { it.toString() }
        val n = sorted.size.toLong()
        val base = total / n
        val residue = total % n
        return sorted.mapIndexed { i, userId ->
            ExpenseShare(userId = userId, amount = base + if (i < residue) 1 else 0)
        }
    }
}
```

### Saldos (Kotlin idiomático)

```kotlin
val balances = mutableMapOf<UUID, Long>()

expenses.forEach { e ->
    balances.merge(e.paidBy, e.amount, Long::plus)
    e.shares.forEach { s -> balances.merge(s.userId, -s.amount, Long::plus) }
}
settlements.forEach { s ->
    balances.merge(s.fromUserId, s.amount, Long::plus)
    balances.merge(s.toUserId, -s.amount, Long::plus)
}
```

### Minimização (guloso)

```kotlin
object Minimizer {
    fun minimize(balances: Map<UUID, Long>): List<Transfer> {
        val creditors = balances.filter { it.value > 0 }
            .entries.sortedByDescending { it.value }
            .map { it.toMutableEntry() }
            .toMutableList()
        val debtors = balances.filter { it.value < 0 }
            .entries.sortedBy { it.value }
            .map { it.toMutableEntry() }
            .toMutableList()

        val out = mutableListOf<Transfer>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val amount = minOf(-debtors[i].value, creditors[j].value)
            out += Transfer(debtors[i].key, creditors[j].key, amount)
            debtors[i].value += amount
            creditors[j].value -= amount
            if (debtors[i].value == 0L) i++
            if (creditors[j].value == 0L) j++
        }
        return out
    }
    private fun Map.Entry<UUID, Long>.toMutableEntry() =
        java.util.AbstractMap.SimpleEntry(key, value)
}
```

> **Nota Kotlin:** `Map.Entry` é imutável; use `SimpleEntry` mutável ou `MutableMap`. Alternativamente, use `data class Balance(var userId: UUID, var value: Long)`.

---

## Quick reference (Kotlin + Gradle)

| Padrão | Uso |
|---|---|
| `@RestController @RequestMapping("/v1/x")` | Agrupar rotas |
| `@Valid @RequestBody` | Ler body com validação |
| `ResponseEntity<T>` | Responder JSON |
| `GlobalExceptionHandler` (`@RestControllerAdvice`) | Erro → status + corpo público |
| `WriteExecutor.execute { ... }` | Executar em transação + hooks |
| `CacheUtils.fetchOrCache(cache, key, ttl) { loader }` | Cache read-through (reified) |
| `DomainValidator` + `Validatable` | Validação de domínio |
| `SecurityContextHolder.getContext().authentication.principal` | Extrair usuário autenticado |
| `EventPublisher.publish(topic, key, envelope)` | Publicar evento |
| `@KafkaListener(topics = [...], groupId = "...")` | Registrar consumer |
| `IdempotencyFilter` | Idempotência de POST |
| `RequireGroupMemberInterceptor` | Autorização por grupo |
| `convention plugin` (`spring-boot-service-conventions`) | Config comum dos `ms-*` |
| `libs.versions.toml` | Versões centralizadas |

---

**Lembre:** cada microserviço expõe apenas seu domínio; `shared` não contém regra de negócio; `messaging` é contrato entre serviços; publicação de evento nunca acontece dentro da transação sem outbox; erros de negócio são tipados (`ApiException`); valores monetários são `Long` em centavos; TTL de cache é sempre explícito; **nunca use `!!` em código de produção**; prefira `data class` para DTOs e `sealed`/`open class` para erros.
```

---

## 🔑 Principais diferenças Kotlin + Gradle vs Java + Maven

| Item | Java/Maven (skill v1) | Kotlin/Gradle (skill v2) |
|---|---|---|
| **Build** | `pom.xml` verboso | `build.gradle.kts` + **version catalog** + **convention plugins** |
| **Injeção de dependência** | `@RequiredArgsConstructor` (Lombok) | Constructor injection **nativa** |
| **DTOs** | `record` / classes | `data class` |
| **Entidades** | classes mutáveis | `data class` imutáveis + `copy()` |
| **Erros** | `class ... extends RuntimeException` | `open class` + subclasses (sealed é opcional) |
| **Validação** | Bean Validation + Lombok | Bean Validation com `@field:` prefix |
| **Mapeamento** | MapStruct (annotation processor) | Extension functions manuais (mapstruct+KSP opcional) |
| **HTTP client** | `RestClient` | `RestClient` (mesmo) |
| **Logs** | `@Slf4j` (Lombok) | `KotlinLogging.logger {}` |
| **Testes** | Mockito + `@MockBean` | **MockK** + `@MockkBean` |
| **Nulidade** | `Optional<T>` / nullable | `?` (type system) |
| **Generics + cache** | `Class<T>` explícito | `inline fun <reified T>` |

**Se quiser**, posso detalhar a seguir:  
1. `ms-auth` completo em Kotlin (login/refresh/revogação + bcrypt + cookies httpOnly), ou  
2. `build-logic/` completo (todos os convention plugins prontos para copiar), ou  
3. Migração de código Java existente → Kotlin/Gradle passo a passo.