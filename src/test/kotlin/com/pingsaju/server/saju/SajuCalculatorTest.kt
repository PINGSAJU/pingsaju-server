package com.pingsaju.server.saju

import com.pingsaju.server.common.ApiException
import org.junit.jupiter.api.assertAll
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SajuCalculatorTest {
    private val calculator = SajuCalculator()

    private fun solar(
        year: Int,
        month: Int,
        day: Int,
    ) = BirthDate(lunar = false, year, month, day, leapMonth = false)

    private fun lunar(
        year: Int,
        month: Int,
        day: Int,
        leapMonth: Boolean = false,
    ) = BirthDate(lunar = true, year, month, day, leapMonth)

    private fun codeOf(birth: BirthDate) = assertFailsWith<ApiException> { calculator.calculate(birth, null) }.code

    private fun Pillar?.text() = if (this == null) "-" else "$stem$branch"

    @Test
    fun `만세력 라이브러리 saju-kr과 같은 사주를 낸다`() {
        val samples = checkNotNull(javaClass.getResourceAsStream("/manseryeok/samples.txt")).bufferedReader().readLines()
        assertTrue(samples.size > 5000)
        assertAll(
            samples.map { line ->
                {
                    val row = line.split(" ")
                    val birth = BirthDate(row[0] == "lunar", row[1].toInt(), row[2].toInt(), row[3].toInt(), row[4].toBoolean())
                    val time = row[5].takeIf { it != "-" }?.let(LocalTime::parse)
                    val pillars = calculator.calculate(birth, time).pillars
                    assertEquals(
                        row.drop(6),
                        listOf(pillars.year, pillars.month, pillars.day, pillars.hour).map { it.text() },
                        line,
                    )
                }
            },
        )
    }

    @Test
    fun `글자마다 오행을 센다`() {
        val saju = calculator.calculate(solar(2024, 2, 4), LocalTime.of(17, 27))
        assertEquals(Elements(wood = 2, fire = 1, earth = 3, metal = 2, water = 0), saju.elementCounts)
    }

    @Test
    fun `시간을 모르면 시주 없이 여섯 글자만 센다`() {
        val saju = calculator.calculate(solar(1990, 6, 15), null)
        assertNull(saju.pillars.hour)
        assertEquals(Elements(wood = 0, fire = 2, earth = 0, metal = 2, water = 2), saju.elementCounts)
    }

    @Test
    fun `음력 날짜를 양력으로 바꾼다`() {
        assertEquals(LocalDate.of(2024, 2, 10), ManseryeokTable.lunarToSolar(2024, 1, 1, false))
        assertEquals(LocalDate.of(2023, 3, 22), ManseryeokTable.lunarToSolar(2023, 2, 1, true))
        assertEquals(LocalDate.of(2023, 4, 20), ManseryeokTable.lunarToSolar(2023, 3, 1, false))
    }

    @Test
    fun `사주의 한 해는 입춘부터 다음 입춘까지 열두 달이다`() {
        val months = ManseryeokTable.sajuMonths(2027)
        assertEquals(13, months.size)
        assertEquals(ManseryeokTable.monthStarts(2027)[1], months.first())
        assertEquals(ManseryeokTable.monthStarts(2028)[1], months.last())
        assertEquals(months.sorted(), months)
    }

    @Test
    fun `없는 날짜는 거절한다`() {
        assertEquals("INVALID_DATE", codeOf(solar(2023, 2, 29)))
        assertEquals("INVALID_DATE", codeOf(lunar(2024, 1, 30)))
        assertEquals("INVALID_DATE", codeOf(lunar(2023, 3, 1, leapMonth = true)))
        assertEquals("INVALID_DATE", codeOf(lunar(2024, 2, 1, leapMonth = true)))
    }

    @Test
    fun `만세력에 없는 연도는 거절한다`() {
        listOf(solar(1899, 12, 31), solar(1900, 1, 1), solar(2151, 1, 1), lunar(1911, 1, 1), lunar(2149, 1, 1)).forEach {
            assertEquals("UNSUPPORTED_YEAR", codeOf(it), "$it")
        }
        calculator.calculate(solar(1900, 1, 7), null)
        calculator.calculate(solar(2150, 12, 31), LocalTime.of(23, 59))
        calculator.calculate(lunar(1912, 1, 1), null)
        calculator.calculate(lunar(2148, 12, 1), null)
    }
}
