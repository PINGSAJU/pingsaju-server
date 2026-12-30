package com.pingsaju.server.reading

import com.fasterxml.jackson.annotation.JsonProperty
import com.pingsaju.server.saju.BirthDate
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.LocalTime

enum class CalendarType {
    @JsonProperty("solar")
    SOLAR,

    @JsonProperty("lunar")
    LUNAR,
}

enum class Gender {
    @JsonProperty("male")
    MALE,

    @JsonProperty("female")
    FEMALE,
}

enum class Attraction {
    @JsonProperty("male")
    MALE,

    @JsonProperty("female")
    FEMALE,

    @JsonProperty("any")
    ANY,
}

enum class LoveStatus {
    @JsonProperty("single")
    SINGLE,

    @JsonProperty("some")
    SOME,

    @JsonProperty("dating")
    DATING,

    @JsonProperty("breakup")
    BREAKUP,
}

enum class Question {
    @JsonProperty("timing")
    TIMING,

    @JsonProperty("pattern")
    PATTERN,

    @JsonProperty("partner")
    PARTNER,

    @JsonProperty("future")
    FUTURE,
}

data class ReadingRequest(
    @field:Size(max = 20) val name: String?,
    @field:NotNull @field:Valid val birth: BirthInput?,
    @field:Valid val birthTime: BirthTimeInput?,
    @field:NotNull val gender: Gender?,
    val attractedTo: Attraction?,
    @field:NotNull val loveStatus: LoveStatus?,
    @field:NotNull val question: Question?,
)

data class BirthInput(
    @field:NotNull val calendar: CalendarType?,
    @field:NotNull val year: Int?,
    @field:NotNull @field:Min(1) @field:Max(12) val month: Int?,
    @field:NotNull @field:Min(1) @field:Max(31) val day: Int?,
    val leapMonth: Boolean?,
) {
    fun toBirthDate() = BirthDate(calendar == CalendarType.LUNAR, year!!, month!!, day!!, leapMonth == true)
}

data class BirthTimeInput(
    @field:NotNull @field:Min(0) @field:Max(23) val hour: Int?,
    @field:NotNull @field:Min(0) @field:Max(59) val minute: Int?,
) {
    fun toLocalTime(): LocalTime = LocalTime.of(hour!!, minute!!)
}
