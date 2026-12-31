package com.pingsaju.server.common

import org.springframework.http.HttpStatus

class ApiException(
    val status: HttpStatus,
    val code: String,
    override val message: String,
    val fields: List<String>? = null,
    val retryAfterSeconds: Long? = null,
) : RuntimeException(message) {
    fun body(): Map<String, Any> =
        mapOf(
            "error" to
                buildMap {
                    put("code", code)
                    put("message", message)
                    fields?.let { put("fields", it) }
                },
        )

    companion object {
        fun validation(fields: List<String>? = null) = ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력값을 확인해 주세요.", fields)

        fun rateLimited(retryAfterSeconds: Long? = null) =
            ApiException(
                HttpStatus.TOO_MANY_REQUESTS,
                "RATE_LIMITED",
                "요청이 많아요. 잠시 뒤에 다시 시도해 주세요.",
                retryAfterSeconds = retryAfterSeconds,
            )

        fun notFound() = ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "없는 주소예요.")

        fun invalidDate() = ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE", "없는 날짜예요. 생일을 다시 확인해 주세요.")

        fun unsupportedYear() = ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_YEAR", "아직 볼 수 없는 연도예요.")

        fun readingNotFound() = ApiException(HttpStatus.NOT_FOUND, "READING_NOT_FOUND", "풀이를 찾을 수 없어요.")

        fun readingNotReady() = ApiException(HttpStatus.CONFLICT, "READING_NOT_READY", "아직 풀이를 만드는 중이에요.")

        fun readingFailed() = ApiException(HttpStatus.CONFLICT, "READING_FAILED", "풀이를 만들지 못했어요. 처음부터 다시 시도해 주세요.")

        fun shareNotFound() = ApiException(HttpStatus.NOT_FOUND, "SHARE_NOT_FOUND", "없거나 기간이 지난 공유 링크예요.")

        fun internal() = ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버에 문제가 생겼어요.")
    }
}
