package com.pingsaju.server.share

import com.pingsaju.server.common.ApiException
import com.pingsaju.server.reading.ReadingService
import com.pingsaju.server.reading.ReadingStatus
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Clock
import java.time.Duration
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class ShareService(
    private val readings: ReadingService,
    private val repository: ShareRepository,
    private val clock: Clock,
) {
    fun share(readingId: String): Share {
        val reading = readings.get(readingId)
        if (reading.status == ReadingStatus.FAILED) throw ApiException.readingFailed()
        val result = reading.result ?: throw ApiException.readingNotReady()
        val expiresAt = clock.instant().truncatedTo(ChronoUnit.SECONDS) + RETENTION
        return repository.saveIfAbsent(readingId, Share(UUID.randomUUID().toString(), result.content, expiresAt))
    }

    fun get(id: String): Share = repository.find(id, clock.instant()) ?: throw ApiException.shareNotFound()

    @Scheduled(fixedDelayString = "PT1H")
    fun deleteExpired() {
        repository.deleteExpired(clock.instant())
    }

    companion object {
        val RETENTION: Duration = Duration.ofDays(30)
    }
}
