package com.example.ms_auth.features.user

import com.example.shared.exceptions.BadRequestException
import com.example.shared.pagination.PageResponse
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.*

@RestController
@RequestMapping("/users")
class UserController(
    private val userService: IUserService,
) {

    companion object {
        private const val MAX_BATCH_SIZE = 100
    }

    @PostMapping
    fun signUp(
        @Valid @RequestBody request: CreateUserRequest,
    ): ResponseEntity<UserResponse> =
        ResponseEntity
            .status(HttpStatus.CREATED)
            .body(userService.signUp(request).toResponse())

    @GetMapping
    fun findAll(
        @RequestParam(required = false) search: String?,
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam(name = "page_size", defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "id") sort: String?,
    ): ResponseEntity<PageResponse<UserResponse>> {
        val result = userService.search(search, page, size, sort)
        return ResponseEntity.ok(PageResponse.from(result) { it.toResponse() })
    }

    @GetMapping("/batch")
    fun findAllByIds(
        @RequestParam(required = false) ids: List<UUID>?,
        @RequestParam(defaultValue = "1") page: Int,
        @RequestParam(name = "page_size", defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "id") sort: String?,
    ): ResponseEntity<PageResponse<UserResponse>> {
        if (ids.isNullOrEmpty()) {
            throw BadRequestException("ids must be provided")
        }
        if (ids.size > MAX_BATCH_SIZE) {
            throw BadRequestException("ids must have at most $MAX_BATCH_SIZE items")
        }
        val result = userService.findAllByIds(ids, page, size, sort)
        return ResponseEntity.ok(PageResponse.from(result) { it.toResponse() })
    }

    @GetMapping("/{id}")
    fun findById(@PathVariable id: UUID): ResponseEntity<UserResponse> =
        ResponseEntity.ok(userService.findById(id).toResponse())

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: UUID,
        @Valid @RequestBody request: UserUpdateRequest,
    ): ResponseEntity<UserResponse> {
        val updated = userService.update(id, request.toUser())
        return ResponseEntity.ok(updated.toResponse())
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteById(@PathVariable id: UUID) {
        userService.delete(id)
    }
}