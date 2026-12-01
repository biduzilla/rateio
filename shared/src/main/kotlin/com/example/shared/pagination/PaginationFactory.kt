package com.example.shared.pagination

import com.example.shared.exceptions.BadRequestException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort

object PaginationFactory {
    fun build(
        page: Int,
        size: Int,
        orderBy: String?,
        safelist: Set<String>,
        defaultSort: Sort = Sort.by("id").ascending()
    ): Pageable {
        val safePage = if (page < 1) 0 else page - 1
        val safeSize = size.coerceIn(1, 100)
        val sort = parseSort(orderBy, safelist) ?: defaultSort
        return PageRequest.of(safePage, safeSize, sort)
    }

    private fun parseSort(orderBy: String?, safelist: Set<String>): Sort? {
        if (orderBy.isNullOrBlank()) return null

        val desc = orderBy.startsWith("-")
        val raw = orderBy.removePrefix("-").removePrefix("+")
        val parts = raw.split(",", limit = 2)
        val field = parts[0].trim()
        val dir = when {
            parts.size == 2 -> parts[1].trim()
            desc -> "desc"
            else -> "asc"
        }

        if (field !in safelist) {
            throw BadRequestException("invalid sort field: $field")
        }
        if (dir.lowercase() !in setOf("asc", "desc")) {
            throw BadRequestException("invalid sort direction: $dir")
        }

        val direction = if (dir.equals("desc", true)) Sort.Direction.DESC else Sort.Direction.ASC
        return Sort.by(direction, field).and(Sort.by("id").ascending())
    }
}