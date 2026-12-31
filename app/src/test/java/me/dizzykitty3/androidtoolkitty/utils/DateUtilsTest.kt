package me.dizzykitty3.androidtoolkitty.utils

import me.dizzykitty3.androidtoolkitty.R
import me.dizzykitty3.androidtoolkitty.utils.DateUtils.toProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.LocalTime
import java.util.TimeZone

class DateUtilsTest {

    @Test
    fun toProgress_formatsNewYearAndPercentageValues() {
        val newYear = LocalDate.of(2027, 1, 1)
        val greeting = "Happy new year!"
        assertEquals("99.9%", 0.999f.toProgress(greeting, newYear.minusDays(1)))
        assertEquals(greeting, 0f.toProgress(greeting, newYear))
        val lateEvening = newYear.atTime(LocalTime.MAX).atZone(ZoneId.of("Asia/Tokyo"))
        assertEquals(greeting, DateUtils.yearProgress(lateEvening).toProgress(greeting, newYear))
        assertEquals("0.27%", (1f / 365f).toProgress(greeting, newYear.plusDays(1)))
        assertEquals("12.3%", 0.1234f.toProgress(greeting, newYear.plusDays(45)))
    }

    @Test
    fun runtimeDateValues_stayWithinTheirExpectedContracts() {
        assertTrue(DateUtils.unixTimestampInSeconds.toLong() > 0L)
        assertEquals(TimeZone.getDefault().id, DateUtils.sysTimeZone)
    }

    @Test
    fun greeting_changesAtEachTimeBoundary() {
        val cases = listOf(
            LocalTime.MIDNIGHT to R.string.good_night,
            LocalTime.of(5, 59, 59) to R.string.good_night,
            LocalTime.of(6, 0) to R.string.good_morning,
            LocalTime.of(11, 59, 59) to R.string.good_morning,
            LocalTime.NOON to R.string.good_afternoon,
            LocalTime.of(18, 59, 59) to R.string.good_afternoon,
            LocalTime.of(19, 0) to R.string.good_evening,
            LocalTime.of(22, 59, 59) to R.string.good_evening,
            LocalTime.of(23, 0) to R.string.good_night,
            LocalTime.MAX to R.string.good_night,
        )
        cases.forEach { (time, expected) ->
            assertEquals("Greeting at $time", expected, DateUtils.greeting(time))
        }
    }

    @Test
    fun yearProgress_matchesDayBoundariesAndResetsAtNewYear() {
        assertEquals(0f, DateUtils.yearProgress(LocalDate.of(2023, 1, 1).atStartOfDay(ZoneOffset.UTC)), 0f)
        assertEquals(1f / 365f, DateUtils.yearProgress(LocalDate.of(2023, 1, 2).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(364f / 365f, DateUtils.yearProgress(LocalDate.of(2023, 12, 31).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(0f, DateUtils.yearProgress(LocalDate.of(2024, 1, 1).atStartOfDay(ZoneOffset.UTC)), 0f)
    }

    @Test
    fun yearProgress_accountsForLeapDaysAndCenturyExceptions() {
        assertEquals(59f / 365f, DateUtils.yearProgress(LocalDate.of(2023, 3, 1).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(59f / 366f, DateUtils.yearProgress(LocalDate.of(2024, 2, 29).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(60f / 366f, DateUtils.yearProgress(LocalDate.of(2024, 3, 1).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(365f / 366f, DateUtils.yearProgress(LocalDate.of(2024, 12, 31).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(60f / 366f, DateUtils.yearProgress(LocalDate.of(2000, 3, 1).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
        assertEquals(59f / 365f, DateUtils.yearProgress(LocalDate.of(2100, 3, 1).atStartOfDay(ZoneOffset.UTC)), 0.000001f)
    }

    @Test
    fun yearProgress_includesTimeWithinTheDay() {
        val noon = ZonedDateTime.of(2026, 12, 2, 12, 0, 0, 0, ZoneOffset.UTC)
        assertEquals(335.5f / 365f, DateUtils.yearProgress(noon), 0.000001f)
        assertEquals(0.5f / 365f, DateUtils.yearProgress(noon.withDayOfYear(1)), 0.000001f)
    }

    @Test
    fun yearProgress_usesElapsedTimeAcrossDaylightSavingChanges() {
        val now = ZonedDateTime.of(2024, 3, 11, 0, 0, 0, 0, ZoneId.of("America/New_York"))
        assertEquals((70f * 24f - 1f) / (366f * 24f), DateUtils.yearProgress(now), 0.000001f)
    }

    @Test
    fun yearProgress_usesLocalYearBoundaries() {
        val localNewYear = ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneId.of("Asia/Taipei"))
        assertEquals(0f, DateUtils.yearProgress(localNewYear), 0f)
        assertTrue(DateUtils.yearProgress(localNewYear.withZoneSameInstant(ZoneOffset.UTC)) > 0.99f)
    }

}
