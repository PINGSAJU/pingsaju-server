package com.pingsaju.server.reading

import com.pingsaju.server.MutableClock
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ReadingStoreTest {
    private val clock = MutableClock()
    private val store = ReadingStore(clock)

    @Test
    fun `24시간이 지나면 풀이를 찾을 수 없다`() {
        val id = store.create("월희").id
        clock.advance(Duration.ofHours(24) - Duration.ofSeconds(1))
        assertNotNull(store.find(id))
        clock.advance(Duration.ofSeconds(1))
        assertNull(store.find(id))
    }

    @Test
    fun `지난 풀이만 메모리에서 지운다`() {
        store.create(null)
        clock.advance(Duration.ofHours(1))
        val recent = store.create(null).id
        clock.advance(Duration.ofHours(23))
        store.removeExpired()
        assertEquals(1, store.size)
        assertNotNull(store.find(recent))
    }
}
