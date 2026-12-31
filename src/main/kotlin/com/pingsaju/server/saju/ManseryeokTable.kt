package com.pingsaju.server.saju

import java.time.LocalDate
import java.time.LocalDateTime

object ManseryeokTable {
    val solarYears = 1900..2150
    val lunarYears = 1912..2148

    private data class LunarYear(
        val firstDay: LocalDate,
        val leapMonth: Int,
        val monthDays: List<Int>,
    )

    private val monthStarts: Map<Int, List<LocalDateTime>> =
        readRows("solar-terms.txt").associate { row ->
            val year = row[0].toInt()
            year to row.drop(1).map { parseTime(year, it) }
        }

    private val lunar: Map<Int, LunarYear> =
        readRows("lunar-years.txt").associate { row ->
            row[0].toInt() to LunarYear(LocalDate.parse(row[1]), row[2].toInt(), row.drop(3).map(String::toInt))
        }

    fun monthStarts(year: Int): List<LocalDateTime> = monthStarts.getValue(year)

    fun sajuMonths(year: Int): List<LocalDateTime> = monthStarts(year).drop(1) + monthStarts(year + 1).take(2)

    fun lunarToSolar(
        year: Int,
        month: Int,
        day: Int,
        leap: Boolean,
    ): LocalDate? {
        val table = lunar.getValue(year)
        if (leap && month != table.leapMonth) return null
        val afterLeapMonth = table.leapMonth in 1..<month
        val index = month - 1 + if (leap || afterLeapMonth) 1 else 0
        if (day > table.monthDays[index]) return null
        return table.firstDay.plusDays(table.monthDays.take(index).sum() + day - 1L)
    }

    private fun parseTime(
        year: Int,
        text: String,
    ): LocalDateTime {
        val (month, day, hour, minute) = text.chunked(2).map(String::toInt)
        return LocalDateTime.of(year, month, day, hour, minute)
    }

    private fun readRows(name: String): List<List<String>> =
        checkNotNull(javaClass.getResourceAsStream("/manseryeok/$name"))
            .bufferedReader()
            .useLines { lines -> lines.map { it.split(" ") }.toList() }
}
