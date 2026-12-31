package com.pingsaju.server.reading

import com.fasterxml.jackson.annotation.JsonProperty
import com.pingsaju.server.saju.Saju
import java.time.Instant
import java.time.OffsetDateTime

enum class ReadingStatus {
    @JsonProperty("generating")
    GENERATING,

    @JsonProperty("done")
    DONE,

    @JsonProperty("failed")
    FAILED,
}

enum class ChapterSource {
    @JsonProperty("llm")
    LLM,

    @JsonProperty("fallback")
    FALLBACK,
}

data class Chapter(
    val key: String,
    val title: String,
    val body: String,
    val source: ChapterSource,
)

data class MonthFlow(
    val start: OffsetDateTime,
    val end: OffsetDateTime,
    val score: Int,
    val highlight: Boolean,
)

data class Timing(
    val months2027: List<MonthFlow>,
)

data class ReadingContent(
    val chapters: List<Chapter>,
    val timing: Timing,
)

data class ReadingResult(
    val saju: Saju,
    val content: ReadingContent,
)

data class Reading(
    val id: String,
    val name: String?,
    val status: ReadingStatus,
    val expiresAt: Instant,
    val result: ReadingResult? = null,
)

data class ReadingCompleted(
    val status: LoveStatus,
    val question: Question,
    val chapters: List<Chapter>,
)
