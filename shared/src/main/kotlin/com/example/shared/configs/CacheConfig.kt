package com.example.shared.configs

import com.example.shared.cache.CacheKeyGenerator
import org.springframework.beans.factory.annotation.Value
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.interceptor.KeyGenerator
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.cache.RedisCacheConfiguration
import org.springframework.data.redis.cache.RedisCacheManager
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.RedisSerializer
import java.time.Duration

@Configuration
@EnableCaching
class CacheConfig(
    @Value($$"${spring.cache.redis.time-to-live:30m}") private val ttl: Duration,
    @Value($$"${spring.cache.redis.key-prefix:shared:}") private val keyPrefix: String,
) {
    @Bean
    fun cacheManager(connectionFactory: RedisConnectionFactory): CacheManager {
        val defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
            .prefixCacheNameWith(keyPrefix)
            .entryTtl(ttl)
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.json())
            )
            .disableCachingNullValues()

        val redisCacheManager = RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            .build()

        return TransactionAwareCacheManagerProxy(redisCacheManager)
    }

    @Bean("customKeyGenerator")
    fun keyGenerator(): KeyGenerator = CacheKeyGenerator()
}