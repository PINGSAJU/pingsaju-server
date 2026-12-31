package com.pingsaju.server.ratelimit

import com.pingsaju.server.common.ApiException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.servlet.HandlerInterceptor
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer

@Component
class RateLimitInterceptor(
    private val limiter: RequestLimiter,
) : HandlerInterceptor,
    WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(this).addPathPatterns("/v1/readings")
    }

    override fun preHandle(
        request: HttpServletRequest,
        response: HttpServletResponse,
        handler: Any,
    ): Boolean {
        if (request.method != "POST") return true
        val wait = limiter.tryAcquire(clientKey(request.remoteAddr)) ?: return true
        throw ApiException.rateLimited(wait.plusMillis(999).seconds)
    }
}
