package com.pingsaju.server.saju

data class Saju(
    val pillars: Pillars,
    val elements: Elements,
)

data class Pillars(
    val year: Pillar,
    val month: Pillar,
    val day: Pillar,
    val hour: Pillar?,
)

data class Elements(
    val wood: Int,
    val fire: Int,
    val earth: Int,
    val metal: Int,
    val water: Int,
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
