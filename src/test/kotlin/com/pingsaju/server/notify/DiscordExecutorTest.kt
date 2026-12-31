package com.pingsaju.server.notify

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.task.TaskExecutor
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

@SpringBootTest
class DiscordExecutorTest(
    @param:Qualifier("discordExecutor") @Autowired private val discord: ThreadPoolTaskExecutor,
    @param:Qualifier("applicationTaskExecutor") @Autowired private val readings: TaskExecutor,
) {
    @Test
    fun `알림은 풀이와 다른 스레드 하나와 정해진 큐를 쓴다`() {
        assertNotSame<Any>(discord, readings)
        assertEquals(1 to 100, discord.maxPoolSize to discord.queueCapacity)
    }
}
