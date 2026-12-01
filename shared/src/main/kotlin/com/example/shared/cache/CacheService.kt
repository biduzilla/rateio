package com.example.shared.cache

import org.springframework.cache.CacheManager
import org.springframework.cache.interceptor.KeyGenerator
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration

interface CacheService {
    fun clearCache(cacheName: String)
    fun evict(cacheName: String, vararg keys: Any?)
    fun put(cacheName: String, key: Any, value: Any)
    fun get(cacheName: String, key: Any): Any?
    fun clearAllCaches()
    fun acquireLock(lockKey: String, lockValue: String, ttl: Duration): Boolean
    fun releaseLock(lockKey: String, lockValue: String)
}

@Service
class CacheServiceImpl(
    private val cacheManager: CacheManager,
    private val keyGenerator: KeyGenerator,
    private val stringRedisTemplate: StringRedisTemplate
) : CacheService {
    override fun clearCache(cacheName: String) {
        cacheManager.getCache(cacheName)?.clear()
    }

    override fun evict(cacheName: String, vararg keys: Any?) {
        val key = (keyGenerator as CacheKeyGenerator).generateString(*keys)
        cacheManager.getCache(cacheName)?.evict(key)
    }

    override fun put(cacheName: String, key: Any, value: Any) {
        cacheManager.getCache(cacheName)?.put(key, value)
    }

    override fun get(cacheName: String, key: Any): Any? {
        return cacheManager.getCache(cacheName)?.get(key)
    }

    override fun clearAllCaches() {
        cacheManager.cacheNames.forEach { cacheName ->
            cacheManager.getCache(cacheName)?.clear()
        }
    }

    override fun acquireLock(lockKey: String, lockValue: String, ttl: Duration): Boolean {
        return stringRedisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, ttl) ?: false
    }

    override fun releaseLock(lockKey: String, lockValue: String) {
        val currentValue = stringRedisTemplate.opsForValue().get(lockKey)
        if (lockValue == currentValue) {
            stringRedisTemplate.delete(lockKey)
        }
    }
}