package com.pingsaju.server.reading

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Component
class ReadingStore(
    private val clock: Clock,
) {
    private val readings = ConcurrentHashMap<String, Reading>()

    val size get() = readings.size

    fun create(name: String?): Reading {
        val reading = Reading(UUID.randomUUID().toString(), name, ReadingStatus.GENERATING, clock.instant() + RETENTION)
        readings[reading.id] = reading
        return reading
    }

    fun find(id: String): Reading? = readings[id]?.takeIf { it.expiresAt > clock.instant() }

    fun complete(
        id: String,
        result: ReadingResult,
    ) {
        readings.computeIfPresent(id) { _, reading -> reading.copy(status = ReadingStatus.DONE, result = result) }
    }

    fun fail(id: String) {
        readings.computeIfPresent(id) { _, reading -> reading.copy(status = ReadingStatus.FAILED) }
    }

    @Scheduled(fixedDelayString = "PT10M")
    fun removeExpired() {
        val now = clock.instant()
        readings.values.removeIf { it.expiresAt <= now }
    }

    companion object {
        val RETENTION: Duration = Duration.ofHours(24)
    }
}
