package com.example.kmrltimetable.ui

import com.example.kmrltimetable.ui.components.getCountdownForCard
import com.example.kmrltimetable.ui.components.getCountdownFormattedMins
import com.example.kmrltimetable.ui.components.isRevenueService
import com.example.kmrltimetable.ui.components.isTrainDeparted
import com.example.kmrltimetable.ui.components.upcomingTrains
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Countdowns, ordering and service labels for trains that run past midnight. */
class LateNightTimingsTest {

    private fun at(time: String): Date =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse("2026-12-29 $time")!!

    @Test
    fun stopAfterMidnight_isStillToComeInTheEvening() {
        assertFalse(isTrainDeparted("00:18:33", at("23:45:33")))
        assertEquals("33m", getCountdownFormattedMins("00:18:33", at("23:45:33")))
    }

    @Test
    fun stopAfterMidnight_countsDownAndDepartsAfterMidnight() {
        assertEquals("13m", getCountdownFormattedMins("00:18:33", at("00:05:33")))
        assertTrue(isTrainDeparted("00:18:33", at("00:18:33")))
    }

    @Test
    fun daytimeCountdown_isUnchanged() {
        assertEquals("10m", getCountdownFormattedMins("12:10:00", at("12:00:00")))
        assertTrue(isTrainDeparted("06:00:00", at("12:00:00")))
    }

    @Test
    fun longCountdown_isShownInHours() {
        assertEquals("5h 54m", getCountdownForCard("06:00:00", at("00:05:04")))
        assertEquals("59m 59s", getCountdownForCard("06:00:00", at("05:00:01")))
    }

    @Test
    fun upcomingTrains_areSoonestFirstOnBothSidesOfMidnight() {
        val times = listOf("06:00:00", "23:39:11", "00:18:33")
        assertEquals(listOf("23:39:11", "00:18:33"), upcomingTrains(times, at("23:30:00")) { it })
        assertEquals("00:18:33", upcomingTrains(times, at("00:05:00")) { it }.first())
    }

    @Test
    fun trainLeavingTerminalAfterElevenPm_isNonRevenueAtEveryStop() {
        assertFalse(isRevenueService("23:39:11", "23:39:11", isSunday = false))
        assertFalse(isRevenueService("23:39:11", "00:18:33", isSunday = false))
        assertFalse(isRevenueService("00:41:52", "01:00:00", isSunday = false))
    }

    @Test
    fun revenueRules_areUnchangedDuringTheDay() {
        assertTrue(isRevenueService("06:00:00", "06:00:00", isSunday = false))
        assertFalse(isRevenueService("05:30:00", "05:45:00", isSunday = false))
        assertFalse(isRevenueService("07:00:00", "07:10:00", isSunday = true))
        assertTrue(isRevenueService("23:00:00", "23:20:00", isSunday = false))
    }
}
