package com.example.ms_auth.core.annotations

import jakarta.validation.Constraint
import jakarta.validation.Payload
import kotlin.annotation.AnnotationRetention.RUNTIME
import kotlin.annotation.AnnotationTarget.FIELD
import kotlin.reflect.KClass

@Target(FIELD)
@Retention(RUNTIME)
@Constraint(validatedBy = [ValidPasswordValidator::class])
annotation class ValidPassword(
    val message: String = "must be at least 8 bytes long, not more than 72, and contain at least one letter and one digit",
    val groups: Array<KClass<*>> = [],
    val payload: Array<KClass<out Payload>> = []
)