package com.pingsaju.server.reading

import com.pingsaju.server.common.ApiException
import com.pingsaju.server.saju.SajuCalculator
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.core.task.TaskExecutor
import org.springframework.stereotype.Service

@Service
class ReadingService(
    private val calculator: SajuCalculator,
    private val generator: ReadingGenerator,
    private val store: ReadingStore,
    private val applicationTaskExecutor: TaskExecutor,
    private val events: ApplicationEventPublisher,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun start(request: ReadingRequest): Reading {
        val saju = calculator.calculate(request.birth!!.toBirthDate(), request.birth.time?.toLocalTime())
        val material =
            ReadingMaterial(saju, request.gender!!, request.preference ?: Preference.OPPOSITE, request.status!!, request.question!!)
        val reading = store.create(request.name?.trim()?.ifEmpty { null })
        applicationTaskExecutor.execute { generate(reading.id, material) }
        return reading
    }

    fun get(id: String): Reading = store.find(id) ?: throw ApiException.readingNotFound()

    private fun generate(
        id: String,
        material: ReadingMaterial,
    ) {
        val content =
            try {
                generator.generate(material)
            } catch (exception: Exception) {
                logger.error("풀이 생성 실패", exception)
                store.fail(id)
                return
            }
        store.complete(id, ReadingResult(material.saju, content))
        events.publishEvent(ReadingCompleted(material.status, material.question, content.chapters))
    }
}
