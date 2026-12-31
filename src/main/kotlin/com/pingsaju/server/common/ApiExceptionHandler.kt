package com.pingsaju.server.common

import org.slf4j.LoggerFactory
import org.springframework.http.HttpHeaders
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.ErrorResponse
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import tools.jackson.databind.DatabindException

@RestControllerAdvice
class ApiExceptionHandler {
    private val logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(Exception::class)
    fun handle(exception: Exception): ResponseEntity<Map<String, Any>> {
        val api = toApiException(exception)
        if (api.status.is5xxServerError) logger.error("요청 처리 실패", exception)
        val response = ResponseEntity.status(api.status)
        api.retryAfterSeconds?.let { response.header(HttpHeaders.RETRY_AFTER, it.toString()) }
        return response.body(api.body())
    }

    companion object {
        fun toApiException(exception: Exception): ApiException =
            when (exception) {
                is ApiException -> exception
                is MethodArgumentNotValidException ->
                    ApiException.validation(
                        exception.bindingResult.fieldErrors
                            .map { it.field }
                            .distinct()
                            .sorted(),
                    )
                is HttpMessageNotReadableException -> ApiException.validation(unreadableField(exception)?.let(::listOf))
                is ErrorResponse -> fromStatus(exception.statusCode.value())
                else -> ApiException.internal()
            }

        private fun unreadableField(exception: HttpMessageNotReadableException): String? =
            (exception.cause as? DatabindException)
                ?.path
                ?.mapNotNull { it.propertyName }
                ?.joinToString(".")
                ?.ifEmpty { null }

        fun fromStatus(status: Int): ApiException =
            when {
                status == 429 -> ApiException.rateLimited()
                status == 404 -> ApiException.notFound()
                status in 400..499 -> ApiException.validation()
                else -> ApiException.internal()
            }
    }
}
