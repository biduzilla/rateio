package com.example.shared.exceptions

import com.example.shared.dtos.ApiError
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest

@RestControllerAdvice
class GlobalExceptionHandler {
    companion object {
        private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)
    }

    @ExceptionHandler(ApiException::class)
    fun handleApi(ex: ApiException, request: WebRequest): ResponseEntity<ApiError> {
        log.error("api_exception code=${ex.code} status=${ex.status} path=${request.getDescription(false)}", ex)

        return ResponseEntity.status(ex.status)
            .body(ApiError(ex.code, ex.publicMessage, extractPath(request)))
    }

    @ExceptionHandler(RateLimitExceededException::class)
    fun handleRateLimit(
        ex: RateLimitExceededException,
        request: WebRequest,
        response: HttpServletResponse
    ): ResponseEntity<ApiError> {
        log.warn("rate_limit_exceeded path=${extractPath(request)} retry_after=${ex.retryAfterSeconds}s")

        response.addHeader("Retry-After", ex.retryAfterSeconds.toString())

        return ResponseEntity.status(ex.status)
            .body(ApiError(ex.code, ex.publicMessage, extractPath(request)))
    }

    @ExceptionHandler(ValidationException::class)
    fun handleValidation(ex: ValidationException, request: WebRequest): ResponseEntity<ApiError> {
        log.warn("validation_exception path=${extractPath(request)} fields=${ex.fields}")
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(ApiError("validation_error", "invalid data", extractPath(request), ex.fields))
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleBeanValidation(ex: MethodArgumentNotValidException, request: WebRequest): ResponseEntity<ApiError> {
        val fields = ex.bindingResult.fieldErrors.associate {
            it.field to (it.defaultMessage ?: "invalid")
        }
        log.warn("bean_validation_exception path=${extractPath(request)} fields=$fields")
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
            .body(ApiError("validation_error", "invalid data", extractPath(request), fields))
    }

    private fun extractPath(request: WebRequest): String {
        return request.getDescription(false).removePrefix("uri=")
    }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception, request: WebRequest): ResponseEntity<ApiError> {
        log.error("unexpected_error path=${extractPath(request)}", ex)
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ApiError("internal_error", "erro interno no servidor", extractPath(request)))
    }
}

