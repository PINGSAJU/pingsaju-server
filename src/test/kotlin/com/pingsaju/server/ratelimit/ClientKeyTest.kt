package com.pingsaju.server.ratelimit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ClientKeyTest {
    @Test
    fun `IPv4는 주소를 그대로 쓴다`() {
        assertEquals("203.0.113.1", clientKey("203.0.113.1"))
        assertEquals("203.0.113.1", clientKey("::ffff:203.0.113.1"))
    }

    @Test
    fun `IPv6는 앞 64비트가 같으면 한 사람으로 본다`() {
        assertEquals("20010db800010002", clientKey("2001:db8:1:2::1"))
        assertEquals(clientKey("2001:db8:1:2::1"), clientKey("2001:db8:1:2:ffff:ffff:ffff:ffff"))
        assertNotEquals(clientKey("2001:db8:1:2::1"), clientKey("2001:db8:1:3::1"))
    }

    @Test
    fun `읽을 수 없는 주소는 그대로 쓴다`() {
        assertEquals("not:an:address", clientKey("not:an:address"))
    }
}
