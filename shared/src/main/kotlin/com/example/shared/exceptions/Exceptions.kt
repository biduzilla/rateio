package com.example.shared.exceptions

import org.springframework.http.HttpStatus

class ValidationException(
    val fields: Map<String, String>,
) : ApiException(
    status = HttpStatus.UNPROCESSABLE_ENTITY,
    code = "validation_error",
    publicMessage = "invalid data"
)

class RateLimitExceededException(
    val retryAfterSeconds: Long
) : ApiException(
    status = HttpStatus.TOO_MANY_REQUESTS, // 429
    code = "rate_limit_exceeded",
    publicMessage = "rate limit exceeded"
)

class NotFoundException(resource: String) : ApiException(
    status = HttpStatus.NOT_FOUND,
    code = "not_found",
    publicMessage = "$resource not found"
)

class BadRequestException(message: String) : ApiException(
    status = HttpStatus.BAD_REQUEST,
    code = "bad_request",
    publicMessage = message
)

class UnauthorizedException(message: String = "not authenticated") : ApiException(
    status = HttpStatus.UNAUTHORIZED,
    code = "unauthorized",
    publicMessage = message
)

class ForbiddenException(message: String = "denied access") : ApiException(
    status = HttpStatus.FORBIDDEN,
    code = "forbidden",
    publicMessage = message
)