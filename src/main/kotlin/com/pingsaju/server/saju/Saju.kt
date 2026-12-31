package com.pingsaju.server.saju

import com.fasterxml.jackson.annotation.JsonProperty

data class Saju(
    val pillars: Pillars,
    val elementCounts: Elements,
)

data class Pillars(
    val year: Pillar,
    val month: Pillar,
    val day: Pillar,
    val hour: Pillar?,
)

data class Elements(
    @get:JsonProperty("목") val wood: Int,
    @get:JsonProperty("화") val fire: Int,
    @get:JsonProperty("토") val earth: Int,
    @get:JsonProperty("금") val metal: Int,
    @get:JsonProperty("수") val water: Int,
) {
    companion object {
        private const val WOOD = "갑을인묘"
        private const val FIRE = "병정사오"
        private const val EARTH = "무기진술축미"
        private const val WATER = "임계해자"

        fun of(pillars: Pillars): Elements {
            val all = listOfNotNull(pillars.year, pillars.month, pillars.day, pillars.hour)
            val letters = all.flatMap { listOf(it.stem, it.branch) }
            val wood = letters.count { it in WOOD }
            val fire = letters.count { it in FIRE }
            val earth = letters.count { it in EARTH }
            val water = letters.count { it in WATER }
            return Elements(wood, fire, earth, letters.size - wood - fire - earth - water, water)
        }
    }
}
