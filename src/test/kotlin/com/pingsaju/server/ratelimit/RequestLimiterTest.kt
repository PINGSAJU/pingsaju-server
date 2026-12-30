package com.pingsaju.server.ratelimit

import com.pingsaju.server.MutableClock
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RequestLimiterTest {
    private val clock = MutableClock()
    private val limiter = RequestLimiter(2, clock)

    @Test
    fun `한도를 넘으면 가장 오래된 요청이 빠질 때까지 기다리게 한다`() {
        assertNull(limiter.tryAcquire("a"))
        clock.advance(Duration.ofMinutes(10))
        assertNull(limiter.tryAcquire("a"))
        assertEquals(Duration.ofMinutes(50), limiter.tryAcquire("a"))
        clock.advance(Duration.ofMinutes(50) - Duration.ofSeconds(1))
        assertEquals(Duration.ofSeconds(1), limiter.tryAcquire("a"))
        clock.advance(Duration.ofSeconds(1))
        assertNull(limiter.tryAcquire("a"))
        assertEquals(Duration.ofMinutes(10), limiter.tryAcquire("a"))
    }

    @Test
    fun `IP마다 따로 센다`() {
        repeat(2) { limiter.tryAcquire("a") }
        assertNull(limiter.tryAcquire("b"))
    }

    @Test
    fun `한 시간 동안 요청이 없는 IP는 지운다`() {
        limiter.tryAcquire("a")
        clock.advance(Duration.ofMinutes(30))
        limiter.tryAcquire("b")
        clock.advance(Duration.ofMinutes(30))
        limiter.removeExpired()
        assertEquals(1, limiter.size)
    }
}
