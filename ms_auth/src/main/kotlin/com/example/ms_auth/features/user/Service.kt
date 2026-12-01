package com.example.ms_auth.features.user

import com.example.shared.exceptions.BadRequestException
import com.example.shared.exceptions.NotFoundException
import com.example.shared.pagination.PaginationFactory
import jakarta.transaction.Transactional
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.domain.Page
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.util.*

interface IUserService {
    fun signUp(request: CreateUserRequest): User
    fun save(model: User): User
    fun update(id: UUID, model: User): User
    fun findByEmail(email: String): User
    fun existsByEmail(email: String): Boolean
    fun findById(id: UUID): User
    fun search(search: String?, page: Int, size: Int, orderBy: String?): Page<User>
    fun findAllByIds(ids: List<UUID>, page: Int, size: Int, orderBy: String?): Page<User>
    fun delete(id: UUID)
}

private val USER_SORT_SAFELIST = setOf("id", "name", "email", "createdAt")

object CacheConstants {
    const val USER_BY_ID = "user:by:id"
    const val USER_BY_EMAIL = "user:by:email"
    const val USER_EXISTS_BY_EMAIL = "user:exists:by:email"
    const val USER_SEARCH = "user:search"
    const val USER_FIND_ALL = "USER_FIND_ALL"
    const val USER_FIND_ALL_BY_IDS = "USER_FIND_ALL_BY_IDS"

    val ALL_USER_CACHES = arrayOf(
        USER_BY_ID,
        USER_BY_EMAIL,
        USER_EXISTS_BY_EMAIL,
        USER_FIND_ALL,
        USER_FIND_ALL_BY_IDS,
    )
}

@Service
class UserService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder
) : IUserService {

    override fun signUp(request: CreateUserRequest): User {
        if (existsByEmail(request.email)) {
            throw BadRequestException("Email already exists")
        }

        val user = request.toUser(passwordEncoder).apply {
            this.activated = true
        }

        return save(user)
    }

    @Transactional
    @CacheEvict(
        cacheNames = [
            CacheConstants.USER_BY_ID,
            CacheConstants.USER_BY_EMAIL,
            CacheConstants.USER_EXISTS_BY_EMAIL,
            CacheConstants.USER_FIND_ALL,
            CacheConstants.USER_FIND_ALL_BY_IDS,
        ],
        allEntries = true
    )
    override fun save(model: User): User = userRepository.save(model)

    override fun update(
        id: UUID,
        model: User
    ): User {
        val user = findById(id).apply {
            email = model.email
            name = model.name
        }
        return save(user)
    }

    @Cacheable(cacheNames = [CacheConstants.USER_BY_EMAIL], keyGenerator = "customKeyGenerator")
    override fun findByEmail(email: String): User {
        return userRepository.findByEmail(email) ?: throw NotFoundException("Email $email not found")
    }

    @Cacheable(cacheNames = [CacheConstants.USER_EXISTS_BY_EMAIL], keyGenerator = "customKeyGenerator")
    override fun existsByEmail(email: String): Boolean {
        return userRepository.existsByEmail(email)
    }

    @Cacheable(cacheNames = [CacheConstants.USER_BY_ID], keyGenerator = "customKeyGenerator")
    override fun findById(id: UUID): User {
        val user = userRepository.findById(id)
            .orElseThrow { NotFoundException("user") }
        return user
    }

    @Cacheable(
        cacheNames = [CacheConstants.USER_FIND_ALL],
        keyGenerator = "customKeyGenerator",
    )
    override fun search(
        search: String?,
        page: Int,
        size: Int,
        orderBy: String?
    ): Page<User> {
        val pageable = PaginationFactory.build(
            page = page,
            size = size,
            orderBy = orderBy,
            safelist = USER_SORT_SAFELIST,
        )
        return userRepository.searchUsers(search, pageable)
    }

    @Cacheable(
        cacheNames = [CacheConstants.USER_FIND_ALL_BY_IDS],
        keyGenerator = "customKeyGenerator",
    )
    override fun findAllByIds(
        ids: List<UUID>,
        page: Int,
        size: Int,
        orderBy: String?
    ): Page<User> {
        if (ids.isEmpty()) return Page.empty()

        val pageable = PaginationFactory.build(
            page = page,
            size = size,
            orderBy = orderBy,
            safelist = USER_SORT_SAFELIST,
        )
        return userRepository.findAllByIdIn(ids.sorted(), pageable)
    }

    @CacheEvict(
        cacheNames = [
            CacheConstants.USER_BY_ID,
            CacheConstants.USER_BY_EMAIL,
            CacheConstants.USER_EXISTS_BY_EMAIL,
            CacheConstants.USER_FIND_ALL,
            CacheConstants.USER_FIND_ALL_BY_IDS,
        ],
        allEntries = true
    )
    @Transactional
    override fun delete(id: UUID) {
        userRepository.deleteById(id)
    }
}