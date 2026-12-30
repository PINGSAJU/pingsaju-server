package com.pingsaju.server

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.NotBlank
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import kotlin.test.Test

@SpringBootTest
@AutoConfigureMockMvc
@Import(ServerApiTest.Echo::class)
class ServerApiTest(
    @Autowired private val mvc: MockMvc,
) {
    data class Sample(
        @field:NotBlank val name: String,
        @field:Max(12) val month: Int,
    )

    @TestConfiguration
    @RestController
    class Echo {
        @PostMapping("/test/echo")
        fun echo(
            @Valid @RequestBody sample: Sample,
        ) = sample
    }

    @Test
    fun `상태를 확인한다`() {
        mvc.get("/health").andExpect {
            status { isOk() }
            content { json("""{"status":"ok"}""", JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `없는 주소는 정해진 오류 모양으로 답한다`() {
        mvc.get("/nothing").andExpect {
            status { isNotFound() }
            content { json("""{"error":{"code":"NOT_FOUND","message":"없는 주소예요."}}""", JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `JSON이 깨져도 정해진 오류 모양으로 답한다`() {
        mvc
            .post("/test/echo") {
                contentType = MediaType.APPLICATION_JSON
                content = "{"
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.error.code") { value("VALIDATION_FAILED") }
            }
    }

    @Test
    fun `잘못된 입력은 어느 칸인지 알려준다`() {
        mvc
            .post("/test/echo") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"name":"","month":13}"""
            }.andExpect {
                status { isBadRequest() }
                content {
                    json(
                        """{"error":{"code":"VALIDATION_FAILED","message":"입력값을 확인해 주세요.","fields":["month","name"]}}""",
                        JsonCompareMode.STRICT,
                    )
                }
            }
    }

    @Test
    fun `허용한 프론트 주소에만 CORS를 연다`() {
        mvc.get("/health") { header("Origin", "http://localhost:3000") }.andExpect {
            header { string("Access-Control-Allow-Origin", "http://localhost:3000") }
        }
        mvc.get("/health") { header("Origin", "https://x.com") }.andExpect {
            status { isForbidden() }
            header { doesNotExist("Access-Control-Allow-Origin") }
        }
    }
}
