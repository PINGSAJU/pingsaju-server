package com.pingsaju.server.reading

import com.pingsaju.server.saju.BirthDate
import com.pingsaju.server.saju.SajuCalculator
import kotlin.test.Test
import kotlin.test.assertEquals

class SampleReadingGeneratorTest {
    @Test
    fun `챕터 네 개와 열두 달 흐름을 준다`() {
        val saju = SajuCalculator().calculate(BirthDate(lunar = false, 1990, 6, 15, leapMonth = false), null)
        val content =
            SampleReadingGenerator().generate(
                ReadingMaterial(saju, Gender.MALE, null, LoveStatus.DATING, Question.PARTNER),
            )
        assertEquals(listOf("core", "pattern", "timing", "closing"), content.chapters.map { it.id })
        assertEquals((1..12).map { 2027 to it }, content.monthlyFlow.map { it.year to it.month })
    }
}
