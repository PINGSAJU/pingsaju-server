package com.pingsaju.server.share

import com.jayway.jsonpath.JsonPath
import com.pingsaju.server.MutableClock
import com.pingsaju.server.reading.Chapter
import com.pingsaju.server.reading.ChapterSource
import com.pingsaju.server.reading.MonthFlow
import com.pingsaju.server.reading.ReadingContent
import com.pingsaju.server.reading.ReadingResult
import com.pingsaju.server.reading.ReadingStore
import com.pingsaju.server.reading.Timing
import com.pingsaju.server.saju.BirthDate
import com.pingsaju.server.saju.SajuCalculator
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.nio.file.Files
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

@SpringBootTest
@AutoConfigureMockMvc
@Import(ShareApiTest.Fakes::class)
class ShareApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val store: ReadingStore,
    @Autowired private val service: ShareService,
    @Autowired private val jdbc: JdbcTemplate,
    @Autowired private val clock: MutableClock,
) {
    @TestConfiguration
    class Fakes {
        @Bean
        @Primary
        fun mutableClock() = MutableClock()
    }

    private val start = OffsetDateTime.parse("2027-02-04T10:46:00+09:00")
    private val end = OffsetDateTime.parse("2027-03-06T04:39:00+09:00")
    private val content =
        ReadingContent(listOf(Chapter("main", "제목", "본문", ChapterSource.LLM)), Timing(listOf(MonthFlow(start, end, 82, true))))

    private fun doneReading(): String {
        val saju = SajuCalculator().calculate(BirthDate(lunar = false, 1990, 6, 15, leapMonth = false), null)
        val id = store.create("김월희").id
        store.complete(id, ReadingResult(saju, content))
        return id
    }

    private fun share(readingId: String): Map<String, String> {
        val response =
            mvc
                .post("/v1/readings/$readingId/share")
                .andExpect { status { isCreated() } }
                .andReturn()
                .response
        return JsonPath.read(response.contentAsString, "$")
    }

    private fun savedCount(shareId: String) = jdbc.queryForObject("SELECT count(*) FROM shares WHERE id = ?", Int::class.java, shareId)

    @Test
    fun `공유하면 30일짜리 링크를 준다`() {
        val expected = (clock.instant() + Duration.ofDays(30)).atOffset(ZoneOffset.ofHours(9))
        val shared = share(doneReading())
        assertEquals(setOf("shareId", "expiresAt"), shared.keys)
        assertEquals(expected.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME), shared["expiresAt"])
        assertTrue(shared.getValue("expiresAt").endsWith("+09:00"))
    }

    @Test
    fun `같은 풀이를 다시 공유하면 같은 링크를 준다`() {
        val readingId = doneReading()
        val first = share(readingId)
        clock.advance(Duration.ofHours(1))
        assertEquals(first, share(readingId))
        assertNotEquals(first["shareId"], share(doneReading())["shareId"])
    }

    @Test
    fun `공유받은 사람은 챕터와 월별 흐름만 본다`() {
        val (shareId, expiresAt) = share(doneReading()).let { it["shareId"] to it["expiresAt"] }
        mvc.get("/v1/shares/$shareId").andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {
                      "chapters":[{"key":"main","title":"제목","body":"본문","source":"llm"}],
                      "timing":{"months2027":[
                        {"start":"2027-02-04T10:46:00+09:00","end":"2027-03-06T04:39:00+09:00","score":82,"highlight":true}
                      ]},
                      "expiresAt":"$expiresAt"
                    }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `저장소에 이름과 사주를 남기지 않는다`() {
        val shareId = share(doneReading())["shareId"]
        val row = jdbc.queryForMap("SELECT * FROM shares WHERE id = ?", shareId).toString()
        listOf("김월희", "pillars", "1990").forEach { assertFalse(row.contains(it), it) }
    }

    @Test
    fun `30일이 지나면 볼 수 없고 저장소에서도 지운다`() {
        val old = share(doneReading()).getValue("shareId")
        clock.advance(Duration.ofDays(30) - Duration.ofSeconds(1))
        val recent = share(doneReading()).getValue("shareId")
        service.deleteExpired()
        mvc.get("/v1/shares/$old").andExpect { status { isOk() } }

        clock.advance(Duration.ofSeconds(1))
        mvc.get("/v1/shares/$old").andExpect {
            status { isNotFound() }
            jsonPath("$.error.code") { value("SHARE_NOT_FOUND") }
        }
        assertEquals(1, savedCount(old))
        service.deleteExpired()
        assertEquals(0, savedCount(old))
        assertEquals(1, savedCount(recent))
    }

    @Test
    fun `아직 만드는 중이거나 없는 풀이는 공유할 수 없다`() {
        val generating = store.create(null).id
        mvc.post("/v1/readings/$generating/share").andExpect {
            status { isConflict() }
            content {
                json("""{"error":{"code":"READING_NOT_READY","message":"아직 풀이를 만드는 중이에요."}}""", JsonCompareMode.STRICT)
            }
        }
        mvc.post("/v1/readings/nothing/share").andExpect {
            status { isNotFound() }
            jsonPath("$.error.code") { value("READING_NOT_FOUND") }
        }
    }

    @Test
    fun `만들기에 실패한 풀이는 기다리라고 답하지 않는다`() {
        val failed = store.create(null).id
        store.fail(failed)
        mvc.post("/v1/readings/$failed/share").andExpect {
            status { isConflict() }
            content {
                json(
                    """{"error":{"code":"READING_FAILED","message":"풀이를 만들지 못했어요. 처음부터 다시 시도해 주세요."}}""",
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `없는 공유 링크는 찾을 수 없다고 답한다`() {
        mvc.get("/v1/shares/nothing").andExpect {
            status { isNotFound() }
            content {
                json("""{"error":{"code":"SHARE_NOT_FOUND","message":"없거나 기간이 지난 공유 링크예요."}}""", JsonCompareMode.STRICT)
            }
        }
    }

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun database(registry: DynamicPropertyRegistry) {
            val folder = Files.createTempDirectory("pingsaju-share")
            registry.add("pingsaju.share-db-path") { folder.resolve("new/shares.db").toString() }
        }
    }
}
