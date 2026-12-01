package com.example.ms_auth.features.user

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.*

@Repository
interface UserRepository : JpaRepository<User, UUID> {

    @Query("select u from User u where u.id in :ids")
    fun findAllByIdIn(@Param("ids") ids: List<UUID>, pageable: Pageable): Page<User>
    fun existsByEmail(@Param("email") email: String): Boolean

    @Query("select u from User u where u.email = :email")
    fun findByEmail(@Param("email") email: String): User?

    @Query(
        """
    select u from User u
    where :search is null
       or :search = ''
       or lower(u.email) like lower(concat('%', :search, '%'))
       or lower(u.name)  like lower(concat('%', :search, '%'))
"""
    )
    fun searchUsers(@Param("search") search: String?, pageable: Pageable): Page<User>

}