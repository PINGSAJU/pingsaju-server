package com.pingsaju.server.saju

import com.pingsaju.server.common.ApiException
import org.springframework.stereotype.Component
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

data class BirthDate(
    val lunar: Boolean,
    val year: Int,
    val month: Int,
    val day: Int,
    val leapMonth: Boolean,
)

@Component
class SajuCalculator {
    fun calculate(
        birth: BirthDate,
        time: LocalTime?,
    ): Saju {
        val at = toStandardTime(toSolar(birth).atTime(time ?: LocalTime.NOON))
        val monthStarts = ManseryeokTable.monthStarts(at.year)
        if (at < monthStarts.first() && at.year == ManseryeokTable.solarYears.first) throw ApiException.unsupportedYear()

        val sajuYear = if (at < monthStarts[SPRING_START]) at.year - 1 else at.year
        val yearIndex = sajuYear - FIRST_GAPJA_YEAR
        val monthBranch = monthStarts.count { it <= at } % 12
        val monthsFromTiger = (monthBranch - TIGER + 12) % 12
        val pillars =
            Pillars(
                year = Pillar.of(yearIndex, yearIndex),
                month = Pillar.of(yearIndex % 5 * 2 + TIGER + monthsFromTiger, monthBranch),
                day = dayIndex(at.toLocalDate()).let { Pillar.of(it, it) },
                hour = time?.let { hourPillar(at) },
            )
        return Saju(pillars, Elements.of(pillars))
    }

    private fun toSolar(birth: BirthDate): LocalDate {
        val supported = if (birth.lunar) ManseryeokTable.lunarYears else ManseryeokTable.solarYears
        if (birth.year !in supported) throw ApiException.unsupportedYear()
        if (birth.lunar) {
            return ManseryeokTable.lunarToSolar(birth.year, birth.month, birth.day, birth.leapMonth)
                ?: throw ApiException.invalidDate()
        }
        return try {
            LocalDate.of(birth.year, birth.month, birth.day)
        } catch (_: DateTimeException) {
            throw ApiException.invalidDate()
        }
    }

    private fun toStandardTime(wall: LocalDateTime): LocalDateTime =
        wall
            .atZone(SEOUL)
            .withZoneSameInstant(STANDARD_OFFSET)
            .toLocalDateTime()
            .plusSeconds(30)
            .truncatedTo(ChronoUnit.MINUTES)

    private fun hourPillar(at: LocalDateTime): Pillar {
        val branch = (at.hour + 1) / 2 % 12
        val day = dayIndex(at.plusHours(1).toLocalDate())
        return Pillar.of(day % 5 * 2 + branch, branch)
    }

    private fun dayIndex(date: LocalDate): Int = Math.floorMod(date.toEpochDay() + EPOCH_DAY_INDEX, 60)

    private companion object {
        val SEOUL: ZoneId = ZoneId.of("Asia/Seoul")
        val STANDARD_OFFSET: ZoneOffset = ZoneOffset.ofHours(9)
        const val SPRING_START = 1
        const val TIGER = 2
        const val FIRST_GAPJA_YEAR = 4
        const val EPOCH_DAY_INDEX = 17
    }
}
