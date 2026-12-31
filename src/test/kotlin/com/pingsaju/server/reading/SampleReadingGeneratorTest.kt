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
                ReadingMaterial(saju, Gender.MALE, Preference.SAME, LoveStatus.DATING, Question.MY_CHARM),
            )
        assertEquals(listOf("main", "pattern", "timing", "closing"), content.chapters.map { it.key })
        val months = content.timing.months2027
        assertEquals(12, months.size)
        assertEquals(
            "2027-02-04",
            months
                .first()
                .start
                .toLocalDate()
                .toString(),
        )
        assertEquals(
            "2028-02-04",
            months
                .last()
                .end
                .toLocalDate()
                .toString(),
        )
        assertEquals(months.drop(1).map { it.start }, months.dropLast(1).map { it.end })
    }
}
