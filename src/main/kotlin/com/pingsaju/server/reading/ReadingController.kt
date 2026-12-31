package com.pingsaju.server.reading

import com.fasterxml.jackson.annotation.JsonInclude
import com.pingsaju.server.common.toKoreaTime
import com.pingsaju.server.saju.Saju
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime

data class ReadingCreated(
    val readingId: String,
    val status: ReadingStatus,
)

@JsonInclude(JsonInclude.Include.NON_NULL)
data class ReadingResponse(
    val readingId: String,
    val status: ReadingStatus,
    val expiresAt: OffsetDateTime,
    val name: String?,
    val chapters: List<Chapter>?,
    val saju: Saju?,
    val timing: Timing?,
    val warnings: List<String>?,
)

@RestController
@RequestMapping("/v1/readings")
class ReadingController(
    private val service: ReadingService,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun create(
        @Valid @RequestBody request: ReadingRequest,
    ): ReadingCreated = service.start(request).let { ReadingCreated(it.id, it.status) }

    @GetMapping("/{readingId}")
    fun get(
        @PathVariable readingId: String,
    ): ReadingResponse =
        service.get(readingId).let {
            ReadingResponse(
                readingId = it.id,
                status = it.status,
                expiresAt = it.expiresAt.toKoreaTime(),
                name = it.name,
                chapters = it.result?.content?.chapters,
                saju = it.result?.saju,
                timing = it.result?.content?.timing,
                warnings = it.result?.let { emptyList() },
            )
        }
}
