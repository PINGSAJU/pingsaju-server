package com.pingsaju.server.reading

import com.jayway.jsonpath.JsonPath
import com.pingsaju.server.MutableClock
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.context.event.EventListener
import org.springframework.core.task.TaskExecutor
import org.springframework.http.MediaType
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.OffsetDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

@SpringBootTest(properties = ["pingsaju.readings-per-hour=1000"])
@AutoConfigureMockMvc
@Import(ReadingApiTest.Fakes::class)
class ReadingApiTest(
    @Autowired private val mvc: MockMvc,
    @Autowired private val generator: FakeGenerator,
    @Autowired private val executor: ManualExecutor,
    @Autowired private val events: CompletedEvents,
) {
    class FakeGenerator : ReadingGenerator {
        private val start = OffsetDateTime.parse("2027-02-04T10:46:00+09:00")
        private val end = OffsetDateTime.parse("2027-03-06T04:39:00+09:00")
        var failing = false
        var received: ReadingMaterial? = null

        override fun generate(material: ReadingMaterial): ReadingContent {
            received = material
            check(!failing) { "생성 실패" }
            return ReadingContent(listOf(Chapter("main", "제목", "본문", ChapterSource.LLM)), Timing(listOf(MonthFlow(start, end, 82, true))))
        }
    }

    class ManualExecutor : TaskExecutor {
        private val tasks = ArrayDeque<Runnable>()

        override fun execute(task: Runnable) {
            tasks.add(task)
        }

        fun runAll() {
            while (tasks.isNotEmpty()) tasks.removeFirst().run()
        }
    }

    class CompletedEvents {
        val received = mutableListOf<ReadingCompleted>()

        @EventListener
        fun add(event: ReadingCompleted) {
            received.add(event)
        }
    }

    @TestConfiguration
    class Fakes {
        @Bean
        @Primary
        fun mutableClock() = MutableClock()

        @Bean
        @Primary
        fun fakeGenerator() = FakeGenerator()

        @Bean
        fun completedEvents() = CompletedEvents()

        @Bean
        fun applicationTaskExecutor() = ManualExecutor()
    }

    @BeforeEach
    fun reset() {
        generator.failing = false
        generator.received = null
        events.received.clear()
    }

    private val birth = """{"calendar":"solar","year":1990,"month":6,"day":15,"time":{"hour":10,"minute":30}}"""

    private fun body(
        name: String = """"월희"""",
        birth: String = this.birth,
        gender: String = """"female"""",
        question: String = """"next_timing"""",
    ) = """
        {
          "name":$name,"birth":$birth,"gender":$gender,
          "preference":"same","status":"single","question":$question
        }
        """

    private fun timed(time: String) = """{"calendar":"solar","year":1990,"month":1,"day":1,"time":$time}"""

    private fun create(json: String) =
        mvc.post("/v1/readings") {
            contentType = MediaType.APPLICATION_JSON
            content = json
        }

    private fun createdId(json: String = body()): String {
        val response =
            create(json)
                .andExpect {
                    status { isAccepted() }
                    jsonPath("$.status") { value("generating") }
                }.andReturn()
                .response.contentAsString
        assertEquals(setOf("readingId", "status"), JsonPath.read<Map<String, Any>>(response, "$").keys)
        return JsonPath.read(response, "$.readingId")
    }

    private fun sajuOf(id: String): Map<String, Any> {
        val response = mvc.get("/v1/readings/$id").andReturn().response
        return JsonPath.read(response.contentAsString, "$.saju")
    }

    @Test
    fun `풀이를 만들고 완성되면 가져간다`() {
        val id = createdId()
        mvc.get("/v1/readings/$id").andExpect {
            status { isOk() }
            content {
                json(
                    """{"readingId":"$id","status":"generating","expiresAt":"2027-01-02T09:00:00+09:00","name":"월희"}""",
                    JsonCompareMode.STRICT,
                )
            }
        }
        executor.runAll()
        mvc.get("/v1/readings/$id").andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {
                      "readingId":"$id","status":"done","expiresAt":"2027-01-02T09:00:00+09:00","name":"월희",
                      "chapters":[{"key":"main","title":"제목","body":"본문","source":"llm"}],
                      "saju":{
                        "pillars":{
                          "year":{"stem":"경","branch":"오"},"month":{"stem":"임","branch":"오"},
                          "day":{"stem":"신","branch":"해"},"hour":{"stem":"계","branch":"사"}
                        },
                        "elementCounts":{"목":0,"화":3,"토":0,"금":2,"수":3}
                      },
                      "timing":{"months2027":[
                        {"start":"2027-02-04T10:46:00+09:00","end":"2027-03-06T04:39:00+09:00","score":82,"highlight":true}
                      ]},
                      "warnings":[]
                    }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `고른 답을 풀이 재료로 넘긴다`() {
        createdId()
        executor.runAll()
        val received = checkNotNull(generator.received)
        assertEquals(
            listOf(Gender.FEMALE, Preference.SAME, LoveStatus.SINGLE, Question.NEXT_TIMING),
            listOf(received.gender, received.preference, received.status, received.question),
        )
    }

    @Test
    fun `완성된 풀이만 알린다`() {
        createdId()
        assertEquals(emptyList(), events.received)
        executor.runAll()
        val chapters = listOf(Chapter("main", "제목", "본문", ChapterSource.LLM))
        assertEquals(listOf(ReadingCompleted(LoveStatus.SINGLE, Question.NEXT_TIMING, chapters)), events.received)

        generator.failing = true
        createdId()
        executor.runAll()
        assertEquals(1, events.received.size)
    }

    @Test
    fun `이름과 시간과 취향 없이도 만든다`() {
        val id =
            createdId(
                """{"birth":{"calendar":"solar","year":1990,"month":6,"day":15,"time":null},"gender":"male","status":"broke_up","question":"love_pattern"}""",
            )
        executor.runAll()
        mvc.get("/v1/readings/$id").andExpect {
            jsonPath("$.status") { value("done") }
            jsonPath("$.name") { doesNotExist() }
            jsonPath("$.saju.pillars.hour") { value(null) }
        }
        assertEquals(Preference.OPPOSITE, generator.received?.preference)
    }

    @Test
    fun `빈칸뿐인 이름은 없는 것으로 본다`() {
        val id = createdId(body(name = """"  """"))
        mvc.get("/v1/readings/$id").andExpect { jsonPath("$.name") { doesNotExist() } }
        val padded = createdId(body(name = """" 월희 """"))
        mvc.get("/v1/readings/$padded").andExpect { jsonPath("$.name") { value("월희") } }
    }

    @Test
    fun `음력 윤달 생일을 받는다`() {
        val id = createdId(body(birth = """{"calendar":"lunar","year":2023,"month":2,"day":1,"leap":true}"""))
        executor.runAll()
        val solar = createdId(body(birth = """{"calendar":"solar","year":2023,"month":3,"day":22}"""))
        executor.runAll()
        val pillars =
            listOf(id, solar).map {
                mvc
                    .get("/v1/readings/$it")
                    .andReturn()
                    .response.contentAsString
            }
        assertEquals(1, pillars.map { JsonPath.read<Any>(it, "$.saju").toString() }.toSet().size)
    }

    @Test
    fun `명세의 요청대로 윤달과 시간을 읽는다`() {
        val id =
            createdId(body(birth = """{"calendar":"lunar","year":2001,"month":4,"day":12,"leap":true,"time":{"hour":14,"minute":30}}"""))
        executor.runAll()
        mvc.get("/v1/readings/$id").andExpect {
            jsonPath("$.saju.pillars.day.stem") { value("정") }
            jsonPath("$.saju.pillars.day.branch") { value("유") }
            jsonPath("$.saju.pillars.hour") { isNotEmpty() }
        }
    }

    @Test
    fun `생성이 실패하면 실패로 알려준다`() {
        generator.failing = true
        val id = createdId()
        executor.runAll()
        mvc.get("/v1/readings/$id").andExpect {
            status { isOk() }
            content {
                json(
                    """{"readingId":"$id","status":"failed","expiresAt":"2027-01-02T09:00:00+09:00","name":"월희"}""",
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `잘못된 입력은 칸 이름을 알려준다`() {
        val cases =
            mapOf(
                "{}" to listOf("birth", "gender", "question", "status"),
                body(birth = "{}") to listOf("birth.calendar", "birth.day", "birth.month", "birth.year"),
                body(birth = """{"calendar":"solar","year":1990,"month":13,"day":32}""") to listOf("birth.day", "birth.month"),
                body(birth = """{"calendar":"solar","year":1990,"month":0,"day":0}""") to listOf("birth.day", "birth.month"),
                body(birth = timed("""{"hour":24,"minute":60}""")) to listOf("birth.time.hour", "birth.time.minute"),
                body(birth = timed("""{"hour":-1,"minute":-1}""")) to listOf("birth.time.hour", "birth.time.minute"),
                body(birth = timed("{}")) to listOf("birth.time.hour", "birth.time.minute"),
                body(birth = timed(""""14:30"""")) to listOf("birth.time"),
                body(birth = """{"calendar":"lunar","year":2001,"month":4,"day":12,"leapMonth":true}""") to listOf("birth.leapMonth"),
                body(name = "\"${"가".repeat(11)}\"") to listOf("name"),
                body(name = "\"\"") to listOf("name"),
                body(gender = """"other"""") to listOf("gender"),
                body(birth = """{"calendar":"moon","year":1990,"month":1,"day":1}""") to listOf("birth.calendar"),
            )
        cases.forEach { (json, fields) ->
            create(json).andExpect {
                status { isBadRequest() }
                jsonPath("$.error.code") { value("VALIDATION_FAILED") }
                jsonPath("$.error.fields", equalTo(fields))
            }
        }
    }

    @Test
    fun `없는 날짜와 볼 수 없는 연도를 구분한다`() {
        create(body(birth = """{"calendar":"solar","year":2023,"month":2,"day":29}""")).andExpect {
            status { isBadRequest() }
            content {
                json(
                    """{"error":{"code":"INVALID_DATE","message":"없는 날짜예요. 생일을 다시 확인해 주세요."}}""",
                    JsonCompareMode.STRICT,
                )
            }
        }
        create(body(birth = """{"calendar":"solar","year":1800,"month":1,"day":1}""")).andExpect {
            status { isBadRequest() }
            content {
                json("""{"error":{"code":"UNSUPPORTED_YEAR","message":"아직 볼 수 없는 연도예요."}}""", JsonCompareMode.STRICT)
            }
        }
    }

    @Test
    fun `없는 풀이는 찾을 수 없다고 답한다`() {
        mvc.get("/v1/readings/nothing").andExpect {
            status { isNotFound() }
            content {
                json("""{"error":{"code":"READING_NOT_FOUND","message":"풀이를 찾을 수 없어요."}}""", JsonCompareMode.STRICT)
            }
        }
    }
}
