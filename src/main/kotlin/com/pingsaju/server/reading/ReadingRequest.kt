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

enum class Preference {
    @JsonProperty("opposite")
    OPPOSITE,

    @JsonProperty("same")
    SAME,
}

enum class LoveStatus(
    val label: String,
) {
    @JsonProperty("single")
    SINGLE("혼자"),

    @JsonProperty("interested")
    INTERESTED("고민되는 사람이 있음"),

    @JsonProperty("broke_up")
    BROKE_UP("헤어진 지 얼마 안 됨"),

    @JsonProperty("dating")
    DATING("애인이 있음"),
}

enum class Question(
    val label: String,
) {
    @JsonProperty("partner_traits")
    PARTNER_TRAITS("맞는 사람의 특징"),

    @JsonProperty("next_timing")
    NEXT_TIMING("다음 연애 시기"),

    @JsonProperty("my_charm")
    MY_CHARM("내 진짜 매력"),

    @JsonProperty("love_pattern")
    LOVE_PATTERN("반복하는 사랑의 패턴"),
}

data class ReadingRequest(
    @field:Size(min = 1, max = 10) val name: String?,
    @field:NotNull @field:Valid val birth: BirthInput?,
    @field:NotNull val gender: Gender?,
    val preference: Preference?,
    @field:NotNull val status: LoveStatus?,
    @field:NotNull val question: Question?,
)

data class BirthInput(
    @field:NotNull val calendar: CalendarType?,
    @field:NotNull val year: Int?,
    @field:NotNull @field:Min(1) @field:Max(12) val month: Int?,
    @field:NotNull @field:Min(1) @field:Max(31) val day: Int?,
    val leap: Boolean?,
    @field:Valid val time: BirthTimeInput?,
) {
    fun toBirthDate() = BirthDate(calendar == CalendarType.LUNAR, year!!, month!!, day!!, leap == true)
}

data class BirthTimeInput(
    @field:NotNull @field:Min(0) @field:Max(23) val hour: Int?,
    @field:NotNull @field:Min(0) @field:Max(59) val minute: Int?,
) {
    fun toLocalTime(): LocalTime = LocalTime.of(hour!!, minute!!)
}
