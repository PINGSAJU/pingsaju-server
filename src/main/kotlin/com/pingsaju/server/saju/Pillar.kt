package com.pingsaju.server.saju

data class Pillar(
    val stem: Char,
    val branch: Char,
) {
    companion object {
        const val STEMS = "갑을병정무기경신임계"
        const val BRANCHES = "자축인묘진사오미신유술해"

        fun of(
            stemIndex: Int,
            branchIndex: Int,
        ) = Pillar(STEMS[stemIndex % 10], BRANCHES[branchIndex % 12])
    }
}
