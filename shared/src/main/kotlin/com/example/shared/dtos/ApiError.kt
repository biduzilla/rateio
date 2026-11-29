package com.example.shared.dtos

data class ApiError(
    val code: String,
    val message: String,
    val path: String? = null,
    val fields: Map<String, String>? = null,
)
