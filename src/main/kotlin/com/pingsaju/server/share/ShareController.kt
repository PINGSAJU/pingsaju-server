package com.pingsaju.server.share

import com.pingsaju.server.reading.ReadingContent
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

data class ShareCreated(
    val shareId: String,
    val expiresAt: Instant,
)

@RestController
class ShareController(
    private val service: ShareService,
) {
    @PostMapping("/v1/readings/{readingId}/share")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable readingId: String,
    ): ShareCreated = service.share(readingId).let { ShareCreated(it.id, it.expiresAt) }

    @GetMapping("/v1/shares/{shareId}")
    fun get(
        @PathVariable shareId: String,
    ): ReadingContent = service.get(shareId).content
}
