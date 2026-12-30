package com.pingsaju.server.reading

import com.fasterxml.jackson.annotation.JsonProperty
import com.pingsaju.server.saju.Saju
import java.time.Instant

enum class ReadingStatus {
    @JsonProperty("generating")
    GENERATING,

    @JsonProperty("done")
    DONE,

    @JsonProperty("failed")
    FAILED,
}

data class Chapter(
    val id: String,
    val title: String,
    val body: String,
)

data class MonthlyFlow(
    val year: Int,
    val month: Int,
    val score: Int,
)

data class ReadingContent(
    val chapters: List<Chapter>,
    val monthlyFlow: List<MonthlyFlow>,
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
    val loveStatus: LoveStatus,
    val question: Question,
    val chapters: List<Chapter>,
)
