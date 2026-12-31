package com.pingsaju.server.ratelimit

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.Test
import kotlin.test.assertEquals

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["server.forward-headers-strategy=native", "pingsaju.readings-per-hour=1"],
)
class ForwardedAddressTest(
    @param:LocalServerPort private val port: Int,
) {
    private fun post(forwardedFor: String): Int {
        val request =
            HttpRequest
                .newBuilder(URI("http://localhost:$port/v1/readings"))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", forwardedFor)
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build()
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.discarding()).statusCode()
    }

    @Test
    fun `프록시 뒤에서도 실제 IP로 세고 앞에 끼워 넣은 주소는 믿지 않는다`() {
        assertEquals(400, post("203.0.113.1"))
        assertEquals(400, post("203.0.113.2"))
        assertEquals(429, post("203.0.113.1"))
        assertEquals(429, post("198.51.100.9, 203.0.113.1"))
    }
}
