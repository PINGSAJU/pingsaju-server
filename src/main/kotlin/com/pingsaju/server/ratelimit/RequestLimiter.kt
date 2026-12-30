package com.pingsaju.server.ratelimit

import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

@Component
class RequestLimiter(
    @param:Value("\${pingsaju.readings-per-hour}") private val limit: Int,
    private val clock: Clock,
) {
    private val requests = ConcurrentHashMap<String, List<Instant>>()

    val size get() = requests.size

    fun tryAcquire(key: String): Duration? {
        val now = clock.instant()
        var wait: Duration? = null
        requests.compute(key) { _, previous ->
            val recent = previous.orEmpty().filter { it > now - WINDOW }
            if (recent.size < limit) {
                recent + now
            } else {
                wait = Duration.between(now, recent.first() + WINDOW)
                recent
            }
        }
        return wait
    }

    @Scheduled(fixedDelayString = "PT10M")
    fun removeExpired() {
        val start = clock.instant() - WINDOW
        requests.values.removeIf { it.last() <= start }
    }

    companion object {
        val WINDOW: Duration = Duration.ofHours(1)
    }
}
