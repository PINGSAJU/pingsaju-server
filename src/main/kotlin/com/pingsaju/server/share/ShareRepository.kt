package com.pingsaju.server.share

import com.pingsaju.server.reading.ReadingContent
import org.springframework.beans.factory.annotation.Value
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

data class Share(
    val id: String,
    val content: ReadingContent,
    val expiresAt: Instant,
)

@Repository
class ShareRepository(
    private val jdbc: JdbcTemplate,
    private val json: JsonMapper,
    @Value("\${pingsaju.share-db-path}") path: String,
) {
    init {
        Path
            .of(path)
            .toAbsolutePath()
            .parent
            .let(Files::createDirectories)
        jdbc.execute(
            """
            CREATE TABLE IF NOT EXISTS shares (
                id TEXT PRIMARY KEY,
                reading_id TEXT NOT NULL UNIQUE,
                content TEXT NOT NULL,
                expires_at INTEGER NOT NULL
            )
            """,
        )
    }

    fun saveIfAbsent(
        readingId: String,
        share: Share,
    ): Share {
        jdbc.update(
            "INSERT INTO shares (id, reading_id, content, expires_at) VALUES (?, ?, ?, ?) ON CONFLICT (reading_id) DO NOTHING",
            share.id,
            readingId,
            json.writeValueAsString(share.content),
            share.expiresAt.epochSecond,
        )
        return query("reading_id = ?", readingId).single()
    }

    fun find(
        id: String,
        now: Instant,
    ): Share? = query("id = ? AND expires_at > ?", id, now.epochSecond).singleOrNull()

    fun deleteExpired(now: Instant): Int = jdbc.update("DELETE FROM shares WHERE expires_at <= ?", now.epochSecond)

    private fun query(
        condition: String,
        vararg values: Any,
    ): List<Share> =
        jdbc.query(
            "SELECT id, content, expires_at FROM shares WHERE $condition",
            { row, _ ->
                Share(
                    id = row.getString("id"),
                    content = json.readValue(row.getString("content"), ReadingContent::class.java),
                    expiresAt = Instant.ofEpochSecond(row.getLong("expires_at")),
                )
            },
            *values,
        )
}
