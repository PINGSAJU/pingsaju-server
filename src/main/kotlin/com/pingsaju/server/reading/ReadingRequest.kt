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

enum class LoveStatus(
    val label: String,
) {
    @JsonProperty("single")
    SINGLE("솔로"),

    @JsonProperty("some")
    SOME("썸"),

    @JsonProperty("dating")
    DATING("연애 중"),

    @JsonProperty("breakup")
    BREAKUP("이별"),
}

enum class Question(
    val label: String,
) {
    @JsonProperty("timing")
    TIMING("연애 시기"),

    @JsonProperty("pattern")
    PATTERN("나의 연애 패턴"),

    @JsonProperty("partner")
    PARTNER("어울리는 상대"),

    @JsonProperty("future")
    FUTURE("앞으로의 흐름"),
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
