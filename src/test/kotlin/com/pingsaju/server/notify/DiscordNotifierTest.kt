package com.pingsaju.server.notify

import com.pingsaju.server.reading.Chapter
import com.pingsaju.server.reading.ChapterSource
import com.pingsaju.server.reading.LoveStatus
import com.pingsaju.server.reading.Question
import com.pingsaju.server.reading.ReadingCompleted
import org.hamcrest.Matchers.hasLength
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.core.task.SyncTaskExecutor
import org.springframework.core.task.TaskExecutor
import org.springframework.core.task.TaskRejectedException
import org.springframework.http.HttpMethod
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withException
import org.springframework.test.web.client.response.MockRestResponseCreators.withServerError
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@ExtendWith(OutputCaptureExtension::class)
class DiscordNotifierTest {
    private val webhook = "https://discord.test/api/webhooks/1/secret-token"
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val notifier = DiscordNotifier(webhook, builder.build(), SyncTaskExecutor())

    private fun event(vararg chapters: Chapter) = ReadingCompleted(LoveStatus.INTERESTED, Question.NEXT_TIMING, chapters.toList())

    @Test
    fun `연애 상태와 궁금한 것과 챕터 요약을 보낸다`() {
        val expected = "새 풀이\\n연애 상태: 고민되는 사람이 있음\\n궁금한 것: 다음 연애 시기\\n- 핵심: ${"가".repeat(100)}\\n- 마무리: ${"나".repeat(99)}…"
        server
            .expect(requestTo(webhook))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().json("""{"content":"$expected","allowed_mentions":{"parse":[]}}""", JsonCompareMode.STRICT))
            .andRespond(withSuccess())
        notifier.notify(
            event(Chapter("main", "핵심", "가".repeat(100), ChapterSource.LLM), Chapter("closing", "마무리", "나".repeat(101), ChapterSource.LLM)),
        )
        server.verify()
    }

    @Test
    fun `디스코드 글자 수 제한을 넘지 않는다`() {
        server
            .expect(requestTo(webhook))
            .andExpect(jsonPath("$.content", hasLength(2000)))
            .andRespond(withSuccess())
        notifier.notify(event(*Array(30) { Chapter("$it", "제목", "가".repeat(200), ChapterSource.LLM) }))
        server.verify()
    }

    @Test
    fun `알림을 보내는 동안 풀이 스레드를 붙잡지 않는다`() {
        val waiting = mutableListOf<Runnable>()
        val request = server.expect(requestTo(webhook))
        request.andRespond(withSuccess())
        DiscordNotifier(webhook, builder.build(), TaskExecutor(waiting::add)).notify(event())
        assertFailsWith<AssertionError> { server.verify() }
        waiting.single().run()
        server.verify()
    }

    @Test
    fun `알림이 밀리면 버리고 로그만 남긴다`(output: CapturedOutput) {
        DiscordNotifier(webhook, builder.build(), TaskExecutor { throw TaskRejectedException("full") }).notify(event())
        server.verify()
        assertTrue(output.all.contains("디스코드 알림이 밀려서 버림"))
    }

    @Test
    fun `웹훅 주소가 없으면 보내지 않는다`() {
        DiscordNotifier("", builder.build(), SyncTaskExecutor()).notify(event())
        server.verify()
    }

    @Test
    fun `알림이 실패해도 오류를 던지지 않고 웹훅 주소를 로그에 남기지 않는다`(output: CapturedOutput) {
        server.expect(requestTo(webhook)).andRespond(withServerError())
        server.expect(requestTo(webhook)).andRespond(withException(IOException("끊김")))
        repeat(2) { notifier.notify(event()) }
        server.verify()
        assertTrue(output.all.contains("디스코드 알림 실패: InternalServerError"))
        assertTrue(output.all.contains("디스코드 알림 실패: ResourceAccessException"))
        assertFalse(output.all.contains("secret-token"))
    }
}
