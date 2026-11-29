package com.example.shared.exceptions

import org.springframework.http.HttpStatus

open class ApiException(
    val status: HttpStatus,
    val code: String,
    val publicMessage: String,
    cause: Throwable? = null,
) : RuntimeException(publicMessage, cause)