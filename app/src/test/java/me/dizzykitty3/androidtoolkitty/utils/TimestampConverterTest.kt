package me.dizzykitty3.androidtoolkitty.utils

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimestampConverterTest {
    private val taipei = ZoneId.of("Asia/Taipei")

    @Test
    fun convertsInAllDirections() {
        val expected = mapOf(
            TimeField.UNIX to "-1",
            TimeField.UTC to "1969-12-31 23:59:59",
            TimeField.ZONED to "1970-01-01 07:59:59 +08:00",
        )
        expected.forEach { (field, input) ->
            assertEquals(expected, TimestampConverter.convert(field, input, taipei))
        }
        assertEquals(expected, TimestampConverter.convert(TimeField.ZONED, "1970-01-01 07:59:59", taipei))
    }

    @Test
    fun rejectsInvalidDatesAndOutOfRangeSeconds() {
        assertNull(TimestampConverter.convert(TimeField.UTC, "2025-02-29 00:00:00", taipei))
        assertNull(TimestampConverter.convert(TimeField.UNIX, Long.MAX_VALUE.toString(), taipei))
    }

    @Test
    fun rejectsGapsAndRequiresOffsetForRepeatedHour() {
        val zone = ZoneId.of("America/New_York")
        fun convert(text: String) = TimestampConverter.convert(TimeField.ZONED, text, zone)
        assertNull(convert("2025-03-09 02:30:00"))
        assertNull(convert("2025-11-02 01:30:00"))
        assertEquals("2025-11-02 05:30:00", convert("2025-11-02 01:30:00 -04:00")?.get(TimeField.UTC))
        assertEquals("2025-11-02 06:30:00", convert("2025-11-02 01:30:00 -05:00")?.get(TimeField.UTC))
    }
}
