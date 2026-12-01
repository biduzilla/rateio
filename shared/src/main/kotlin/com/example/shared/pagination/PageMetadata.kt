package com.example.shared.pagination

import org.springframework.data.domain.Page

data class PageMetadata(
    val totalRecords: Long,
    val currentPage: Int,
    val pageSize: Int,
    val totalPages: Int,
) {
    companion object {
        fun from(page: Page<*>): PageMetadata = PageMetadata(
            totalRecords = page.totalElements,
            currentPage = page.number + 1,
            pageSize = page.size,
            totalPages = page.totalPages,
        )
    }
}

data class PageResponse<T>(
    val content: List<T>,
    val metadata: PageMetadata,
) {
    companion object {
        fun <S : Any, T> from(page: Page<S>, mapper: (S) -> T): PageResponse<T> = PageResponse(
            content = page.content.map(mapper),
            metadata = PageMetadata.from(page),
        )
    }
}