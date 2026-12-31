package com.pingsaju.server.notify

import com.pingsaju.server.reading.ReadingCompleted
import org.slf4j.LoggerFactory
import org.springframework.context.event.EventListener
import org.springframework.core.task.TaskExecutor
import org.springframework.core.task.TaskRejectedException
import org.springframework.web.client.RestClient

class DiscordNotifier(
    private val webhookUrl: String,
    private val client: RestClient,
    private val executor: TaskExecutor,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @EventListener
    fun notify(event: ReadingCompleted) {
        if (webhookUrl.isBlank()) return
        try {
            executor.execute { send(event) }
        } catch (_: TaskRejectedException) {
            logger.warn("디스코드 알림이 밀려서 버림")
        }
    }

    private fun send(event: ReadingCompleted) {
        try {
            client
                .post()
                .uri(webhookUrl)
                .body(mapOf("content" to describe(event), "allowed_mentions" to mapOf("parse" to emptyList<String>())))
                .retrieve()
                .toBodilessEntity()
        } catch (exception: Exception) {
            logger.warn("디스코드 알림 실패: {}", exception.javaClass.simpleName)
        }
    }

    private fun describe(event: ReadingCompleted): String {
        val chapters = event.chapters.map { "- ${it.title}: ${shorten(it.body, BODY_LENGTH)}" }
        val lines = listOf("새 풀이", "연애 상태: ${event.status.label}", "궁금한 것: ${event.question.label}") + chapters
        return shorten(lines.joinToString("\n"), MESSAGE_LENGTH)
    }

    private fun shorten(
        text: String,
        length: Int,
    ) = if (text.length <= length) text else text.take(length - 1) + "…"

    private companion object {
        const val BODY_LENGTH = 100
        const val MESSAGE_LENGTH = 2000
    }
}
