package com.pingsaju.server.common

import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.http.HttpStatus
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.mock.http.MockHttpInputMessage
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@ExtendWith(OutputCaptureExtension::class)
class ApiExceptionHandlerTest {
    private val handler = ApiExceptionHandler()

    @Test
    fun `정해 둔 오류는 그대로 보낸다`() {
        val response = handler.handle(ApiException.validation(listOf("birth.month")))
        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals(
            mapOf(
                "error" to
                    mapOf(
                        "code" to "VALIDATION_FAILED",
                        "message" to "입력값을 확인해 주세요.",
                        "fields" to listOf("birth.month"),
                    ),
            ),
            response.body,
        )
    }

    @Test
    fun `칸이 없으면 fields를 넣지 않는다`() {
        assertEquals(
            mapOf("error" to mapOf("code" to "NOT_FOUND", "message" to "없는 주소예요.")),
            ApiException.notFound().body(),
        )
    }

    @Test
    fun `상태 코드를 정해진 오류로 바꾼다`() {
        val cases =
            mapOf(
                429 to Triple(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "요청이 많아요. 잠시 뒤에 다시 시도해 주세요."),
                404 to Triple(HttpStatus.NOT_FOUND, "NOT_FOUND", "없는 주소예요."),
                400 to Triple(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력값을 확인해 주세요."),
                499 to Triple(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력값을 확인해 주세요."),
                500 to Triple(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버에 문제가 생겼어요."),
                399 to Triple(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "서버에 문제가 생겼어요."),
            )
        cases.forEach { (status, expected) ->
            val api = ApiExceptionHandler.fromStatus(status)
            assertEquals(expected, Triple(api.status, api.code, api.message), "상태 $status")
        }
    }

    @Test
    fun `스프링이 던진 상태 오류도 바꾼다`() {
        val api = ApiExceptionHandler.toApiException(ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS))
        assertEquals("RATE_LIMITED", api.code)
    }

    @Test
    fun `읽을 수 없는 본문은 입력 오류로 바꾼다`() {
        val exception = HttpMessageNotReadableException("broken", MockHttpInputMessage(ByteArray(0)))
        val api = ApiExceptionHandler.toApiException(exception)
        assertEquals(Triple(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", null), Triple(api.status, api.code, api.fields))
    }

    @Test
    fun `정해 둔 오류는 새로 만들지 않는다`() {
        val original = ApiException.notFound()
        assertSame(original, ApiExceptionHandler.toApiException(original))
    }

    @Test
    fun `예상하지 못한 오류는 500으로 보낸다`() {
        val response = handler.handle(IllegalStateException("boom"))
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.statusCode)
        assertEquals("INTERNAL_ERROR", (response.body!!["error"] as Map<*, *>)["code"])
    }

    @Test
    fun `서버 오류만 로그에 남긴다`(output: CapturedOutput) {
        handler.handle(ApiException.notFound())
        assertFalse(output.all.contains("요청 처리 실패"))
        handler.handle(IllegalStateException("boom"))
        assertTrue(output.all.contains("요청 처리 실패"))
    }
}
