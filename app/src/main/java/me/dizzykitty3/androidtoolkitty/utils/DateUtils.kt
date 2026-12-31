package me.dizzykitty3.androidtoolkitty.utils

import androidx.annotation.StringRes
import me.dizzykitty3.androidtoolkitty.R
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.TimeZone

object DateUtils {

    @StringRes
    fun greeting(): Int = greeting(LocalTime.now())

    @StringRes
    internal fun greeting(time: LocalTime): Int = when (time.hour) {
        in 6..11 -> R.string.good_morning
        in 12..18 -> R.string.good_afternoon
        in 19..22 -> R.string.good_evening
        else -> R.string.good_night
    }

    val yearProgress: Float
        get() = yearProgress(ZonedDateTime.now())

    internal fun yearProgress(now: ZonedDateTime): Float {
        val start = LocalDate.of(now.year, 1, 1).atStartOfDay(now.zone).toInstant()
        val end = LocalDate.of(now.year + 1, 1, 1).atStartOfDay(now.zone).toInstant()
        val elapsed = Duration.between(start, now.toInstant()).toNanos().toDouble()
        val total = Duration.between(start, end).toNanos().toDouble()
        return (elapsed / total).coerceIn(0.0, 1.0).toFloat()
    }

    fun Float.toProgress(happyNewYear: String, date: LocalDate = LocalDate.now()): String =
        if (date.dayOfYear == 1) {
            happyNewYear
        } else {
            (this * 100).toString().take(4).plus("%")
        }

    val unixTimestampInSeconds: String
        get() = (System.currentTimeMillis() / 1000).toString()

    val sysTimeZone: String
        get() = TimeZone.getDefault().id
}
