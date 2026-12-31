package com.pingsaju.server.share

import com.pingsaju.server.common.toKoreaTime
import com.pingsaju.server.reading.Chapter
import com.pingsaju.server.reading.Timing
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime

data class ShareCreated(
    val shareId: String,
    val expiresAt: OffsetDateTime,
)

data class SharedReading(
    val chapters: List<Chapter>,
    val timing: Timing,
    val expiresAt: OffsetDateTime,
)

@RestController
class ShareController(
    private val service: ShareService,
) {
    @PostMapping("/v1/readings/{readingId}/share")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable readingId: String,
    ): ShareCreated = service.share(readingId).let { ShareCreated(it.id, it.expiresAt.toKoreaTime()) }

    @GetMapping("/v1/shares/{shareId}")
    fun get(
        @PathVariable shareId: String,
    ): SharedReading = service.get(shareId).let { SharedReading(it.content.chapters, it.content.timing, it.expiresAt.toKoreaTime()) }
}
