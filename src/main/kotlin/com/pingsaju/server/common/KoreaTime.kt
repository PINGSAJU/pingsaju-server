package com.pingsaju.server.common

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

val KOREA_OFFSET: ZoneOffset = ZoneOffset.ofHours(9)

fun Instant.toKoreaTime(): OffsetDateTime = truncatedTo(ChronoUnit.SECONDS).atOffset(KOREA_OFFSET)
