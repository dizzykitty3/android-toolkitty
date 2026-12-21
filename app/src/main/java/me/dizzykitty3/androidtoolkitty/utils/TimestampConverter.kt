package me.dizzykitty3.androidtoolkitty.utils

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.TemporalQueries
import java.util.Locale

internal enum class TimeField { UNIX, UTC, ZONED }

internal object TimestampConverter {
    private val date = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)
    private val zoned = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss[ XXXXX]", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)

    fun convert(field: TimeField, input: String, zone: ZoneId): Map<TimeField, String>? {
        val text = input.trim()
        return try {
            val instant = when (field) {
                TimeField.UNIX -> Instant.ofEpochSecond(text.toLongOrNull() ?: return null)
                TimeField.UTC -> LocalDateTime.parse(text, date).toInstant(ZoneOffset.UTC)
                TimeField.ZONED -> {
                    val parsed = zoned.parse(text)
                    val local = LocalDateTime.from(parsed)
                    val offsets = zone.rules.getValidOffsets(local)
                    val offset = parsed.query(TemporalQueries.offset()) ?: offsets.singleOrNull()
                    if (offset == null || offset !in offsets) return null
                    local.toInstant(offset)
                }
            }
            mapOf(
                TimeField.UNIX to instant.epochSecond.toString(),
                TimeField.UTC to date.format(instant.atOffset(ZoneOffset.UTC)),
                TimeField.ZONED to zoned.format(instant.atZone(zone)),
            )
        } catch (_: DateTimeException) {
            null
        }
    }
}
