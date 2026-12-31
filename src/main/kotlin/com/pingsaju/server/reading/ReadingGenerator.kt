package com.pingsaju.server.reading

import com.pingsaju.server.common.KOREA_OFFSET
import com.pingsaju.server.saju.ManseryeokTable
import com.pingsaju.server.saju.Saju
import org.springframework.stereotype.Component

data class ReadingMaterial(
    val saju: Saju,
    val gender: Gender,
    val preference: Preference,
    val status: LoveStatus,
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
                    chapter("main", "네가 물어본 것"),
                    chapter("pattern", "나의 연애 패턴"),
                    chapter("timing", "연애가 움직이는 때"),
                    chapter("closing", "마지막으로"),
                ),
            timing =
                Timing(
                    ManseryeokTable.sajuMonths(2027).zipWithNext { start, end ->
                        MonthFlow(start.atOffset(KOREA_OFFSET), end.atOffset(KOREA_OFFSET), score = 50, highlight = false)
                    },
                ),
        )

    private fun chapter(
        key: String,
        title: String,
    ) = Chapter(key, title, "아직 준비 중인 풀이야.", ChapterSource.FALLBACK)
}
