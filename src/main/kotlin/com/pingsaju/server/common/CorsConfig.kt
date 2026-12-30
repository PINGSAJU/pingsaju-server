package com.pingsaju.server.common

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpHeaders
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Configuration
class CorsConfig(
    @param:Value("\${pingsaju.client-origins}") private val origins: String,
) : WebMvcConfigurer {
    override fun addCorsMappings(registry: CorsRegistry) {
        registry
            .addMapping("/**")
            .allowedOrigins(*origins.split(",").map(String::trim).toTypedArray())
            .allowedMethods("GET", "POST")
            .exposedHeaders(HttpHeaders.RETRY_AFTER)
    }
}
