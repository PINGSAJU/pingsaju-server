package com.pingsaju.server.ratelimit

import com.pingsaju.server.MutableClock
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Duration
import kotlin.test.Test

@SpringBootTest
@AutoConfigureMockMvc
@Import(RateLimitApiTest.Fakes::class)
class RateLimitApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val clock: MutableClock,
) {
    @TestConfiguration
    class Fakes {
        @Bean
        @Primary
        fun mutableClock() = MutableClock()
    }

    private fun create(ip: String) =
        mvc.post("/v1/readings") {
            with { it.apply { remoteAddr = ip } }
            header("Origin", "http://localhost:3000")
            contentType = MediaType.APPLICATION_JSON
            content =
                """
                {
                  "birth":{"calendar":"solar","year":1990,"month":6,"day":15},
                  "gender":"female","status":"single","question":"next_timing"
                }
                """
        }

    @Test
    fun `같은 IP의 21번째 요청을 막고 한 시간 뒤에 풀어준다`() {
        repeat(20) { create("1.1.1.1").andExpect { status { isAccepted() } } }
        clock.advance(Duration.ofMillis(500))
        create("1.1.1.1").andExpect {
            status { isTooManyRequests() }
            header {
                string("Retry-After", "3600")
                string("Access-Control-Expose-Headers", "Retry-After")
            }
            content {
                json(
                    """{"error":{"code":"RATE_LIMITED","message":"요청이 많아요. 잠시 뒤에 다시 시도해 주세요."}}""",
                    JsonCompareMode.STRICT,
                )
            }
        }
        create("2.2.2.2").andExpect { status { isAccepted() } }
        mvc.get("/v1/readings/nothing") { with { it.apply { remoteAddr = "1.1.1.1" } } }.andExpect { status { isNotFound() } }

        clock.advance(Duration.ofHours(1))
        create("1.1.1.1").andExpect { status { isAccepted() } }
    }

    @Test
    fun `같은 64비트 대역에서 IPv6 주소만 바꾸면 함께 센다`() {
        repeat(20) { create("2001:db8:1:2::${it + 1}").andExpect { status { isAccepted() } } }
        create("2001:db8:1:2::99").andExpect { status { isTooManyRequests() } }
        create("2001:db8:1:3::1").andExpect { status { isAccepted() } }
    }
}
