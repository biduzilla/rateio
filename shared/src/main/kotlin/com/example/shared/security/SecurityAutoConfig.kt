package com.example.shared.security

import com.example.shared.web.JwtAuthenticationFilter
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(JwtProperties::class)
class SecurityAutoConfig {

    @Bean
    fun jwtService(props: JwtProperties): JwtService = JwtServiceImpl(props)

    @Bean
    fun jwtAuthenticationFilter(jwtService: JwtService): JwtAuthenticationFilter =
        JwtAuthenticationFilter(jwtService)
}