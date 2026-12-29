package com.example.kmrltimetable.data.repository

import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Time arithmetic for a metro *service day*, which runs past midnight.
 *
 * The timetable stores plain clock times, so a trip leaving at 23:39 and arriving at 00:18 looks as if
 * it ends before it starts. Clock times before [START_HOUR] belong to the end of the service day and
 * therefore count as 24:00 onwards (00:18 -> 24:18).
 */
object ServiceDay {
    /** No KMRL trip runs across this hour: the last overnight arrivals are before 02:00. */
    private const val START_HOUR = 3
    private const val START_SECONDS = START_HOUR * 3600
    const val SECONDS_PER_DAY = 24 * 3600

    /** Seconds since 00:00 on the clock. Blank or missing times are 0. */
    fun clockSeconds(time: String?): Int {
        if (time.isNullOrBlank()) return 0
        val parts = time.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val s = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return h * 3600 + m * 60 + s
    }

    /** True for a scheduled time that falls on the calendar day after its service date. */
    fun isAfterMidnight(time: String?): Boolean =
        !time.isNullOrBlank() && clockSeconds(time) < START_SECONDS

    /** Seconds since 00:00 of the service date; exceeds [SECONDS_PER_DAY] for times after midnight. */
    fun serviceSeconds(time: String?): Int =
        clockSeconds(time) + if (isAfterMidnight(time)) SECONDS_PER_DAY else 0

    /** Whole calendar days from [from] to [to], ignoring the time of day. */
    fun daysBetween(from: Date, to: Date): Int =
        ((utcMidnight(to) - utcMidnight(from)) / (SECONDS_PER_DAY * 1000L)).toInt()

    fun previousDate(date: Date): Date =
        Calendar.getInstance().apply { time = date; add(Calendar.DAY_OF_YEAR, -1) }.time

    private fun utcMidnight(date: Date): Long {
        val local = Calendar.getInstance().apply { time = date }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }
}
