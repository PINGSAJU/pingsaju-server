package com.pingsaju.server.reading

import com.pingsaju.server.saju.Saju
import org.springframework.stereotype.Component

data class ReadingMaterial(
    val saju: Saju,
    val gender: Gender,
    val attractedTo: Attraction?,
    val loveStatus: LoveStatus,
    val question: Question,
)

fun interface ReadingGenerator {
    fun generate(material: ReadingMaterial): ReadingContent
}

@Component
class SampleReadingGenerator : ReadingGenerator {
    override fun generate(material: ReadingMaterial) =
        ReadingContent(
            chapters =
                listOf(
                    Chapter("core", "네가 물어본 것", "아직 준비 중인 풀이야."),
                    Chapter("pattern", "나의 연애 패턴", "아직 준비 중인 풀이야."),
                    Chapter("timing", "연애가 움직이는 때", "아직 준비 중인 풀이야."),
                    Chapter("closing", "마지막으로", "아직 준비 중인 풀이야."),
                ),
            monthlyFlow = (1..12).map { MonthlyFlow(2027, it, 50) },
        )
}
