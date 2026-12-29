package com.example.kmrltimetable.data.repository

import com.example.kmrltimetable.data.local.TimetableDao
import com.example.kmrltimetable.data.local.entity.DayDefaultEntity
import com.example.kmrltimetable.data.local.entity.TimetableEntity
import com.example.kmrltimetable.data.local.entity.TrainTripInfo
import com.example.kmrltimetable.data.local.entity.TripStopDetail
import com.example.kmrltimetable.data.model.MetroPlatform
import com.example.kmrltimetable.util.StationAlarmManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Trip selection around midnight, using the real timings of Train 05 (Mon-Sat) and Train 07 (Sunday). */
class OvernightTrackingTest {

    private class Trip(val id: Int, val timetableId: Int, val trainNo: String, val direction: String, val stops: List<Pair<String, String>>)

    private val trips = listOf(
        // Weekday timetable (id 1)
        Trip(1, 1, "05", "UP", listOf("ALVA" to "11:31:30", "EDAP" to "11:49:04", "TPHT" to "12:23:44")),
        Trip(2, 1, "05", "DOWN", listOf("TPHT" to "17:56:41", "EDAP" to "18:30:00", "ALVA" to "18:48:32")),
        Trip(3, 1, "05", "DOWN", listOf("TPHT" to "23:39:11", "MUTT" to "00:18:33")),
        Trip(4, 1, "06", "UP", listOf("ALVA" to "11:48:30", "TPHT" to "12:40:44")),
        Trip(5, 1, "10", "UP", listOf("ALVA" to "23:20:00", "TPHT" to "00:12:48")),
        Trip(6, 1, "08", "UP", listOf("ALVA" to "23:10:00", "TPHT" to "23:59:00")),
        Trip(7, 1, "08", "DOWN", listOf("TPHT" to "00:41:52", "MUTT" to "01:22:33")),
        // Sunday timetable (id 2)
        Trip(8, 2, "07", "UP", listOf("ALVA" to "11:39:46", "TPHT" to "12:32:00")),
        Trip(9, 2, "07", "DOWN", listOf("TPHT" to "18:01:00", "ALVA" to "18:51:14")),
        Trip(10, 2, "07", "DOWN", listOf("TPHT" to "23:39:40", "MUTT" to "00:19:02"))
    )

    /** Mirrors the Room queries, including MIN/MAX clock times being reported as a trip's start and end. */
    private val dao = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(TimetableDao::class.java)) { _, method, args ->
        when (method.name) {
            "getOverrideForDate" -> null
            "getDefaultTimetableForDay" -> DayDefaultEntity(args[0] as Int, if (args[0] == 6) "SUNDAY" else "WEEKDAY")
            "getTimetableByName" -> TimetableEntity(if (args[0] == "SUNDAY") 2 else 1, args[0] as String, "", null, null)
            "getTripsForTrain" -> trips.filter { it.timetableId == args[0] && it.trainNo == args[2] }
                .map { t -> TrainTripInfo(t.id, t.trainNo, t.direction, 0, t.stops.minOf { it.second }, t.stops.maxOf { it.second }) }
                .sortedBy { it.startTime }
            "getStopsForTrip" -> trips.first { it.id == args[0] }.stops
                .mapIndexed { i, (code, time) -> TripStopDetail(i, code, code, i, time) }
            else -> throw UnsupportedOperationException(method.name)
        }
    } as TimetableDao

    private val repository = TimetableRepository(dao)

    // 2026-12-29 is a Tuesday, 2027-01-03 a Sunday
    private fun at(dateTime: String): Date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(dateTime)!!
    private fun track(train: String, dateTime: String) = runBlocking { repository.getTrainTrackingData(train, at(dateTime)) }

    private fun assertTracks(train: String, dateTime: String, tripId: Int, platform: String, status: LiveStatusType): TrainTrackingData {
        val data = track(train, dateTime)!!
        val trip = data.trips[data.activeTripIndex].trip
        assertEquals("trip at $dateTime", tripId, trip.id)
        assertEquals("platform at $dateTime", platform, MetroPlatform.forDirection(trip.direction).label)
        assertEquals("status at $dateTime", status, data.liveLocation.statusType)
        return data
    }

    @Test
    fun train05_daytime_tracksRunningTripInBothDirections() {
        assertTracks("05", "2026-12-29 11:53:00", 1, "PF 02", LiveStatusType.IN_TRANSIT)
        assertTracks("05", "2026-12-29 18:10:00", 2, "PF 01", LiveStatusType.IN_TRANSIT)
    }

    @Test
    fun train07_sundayDaytime_tracksRunningTripInBothDirections() {
        assertTracks("07", "2027-01-03 12:00:00", 8, "PF 02", LiveStatusType.IN_TRANSIT)
        assertTracks("07", "2027-01-03 18:30:00", 9, "PF 01", LiveStatusType.IN_TRANSIT)
    }

    @Test
    fun overnightTrip_isListedLastWithItsRealStartAndEnd() {
        val last = track("05", "2026-12-29 11:53:00")!!.trips.last().trip
        assertEquals(3, last.id)
        assertEquals("23:39:11", last.startTime)
        assertEquals("00:18:33", last.endTime)
    }

    @Test
    fun overnightDownTrip_staysActiveAcrossMidnight() {
        assertTracks("05", "2026-12-29 23:30:00", 3, "PF 01", LiveStatusType.WAITING_TERMINAL)
        assertTracks("05", "2026-12-29 23:59:59", 3, "PF 01", LiveStatusType.IN_TRANSIT)
        assertTracks("05", "2026-12-30 00:00:00", 3, "PF 01", LiveStatusType.IN_TRANSIT)
        assertTracks("05", "2026-12-30 00:18:33", 3, "PF 01", LiveStatusType.IN_TRANSIT)
    }

    @Test
    fun overnightUpTrip_staysActiveAcrossMidnight() {
        assertTracks("10", "2026-12-29 23:50:00", 5, "PF 02", LiveStatusType.IN_TRANSIT)
        assertTracks("10", "2026-12-30 00:05:00", 5, "PF 02", LiveStatusType.IN_TRANSIT)
    }

    @Test
    fun afterOvernightTripEnds_showsNewDaysFirstTrip() {
        assertTracks("05", "2026-12-30 00:18:34", 1, "PF 02", LiveStatusType.WAITING_TERMINAL)
    }

    @Test
    fun sundayOvernightTrip_isFollowedIntoMondayUsingSundaysTimetable() {
        val data = assertTracks("07", "2027-01-04 00:10:00", 10, "PF 01", LiveStatusType.IN_TRANSIT)
        assertEquals("SUNDAY", data.timetableName)
        assertEquals(1, ServiceDay.daysBetween(data.serviceDate, at("2027-01-04 00:10:00")))
        // Train 07 has no weekday trips here, so nothing is left to track once it finishes
        assertNull(track("07", "2027-01-04 00:20:00"))
    }

    @Test
    fun earlySunday_beforeItsOwnOvernightTrip_doesNotShowThatTripAsRunning() {
        assertTracks("07", "2027-01-03 00:10:00", 8, "PF 02", LiveStatusType.WAITING_TERMINAL)
    }

    @Test
    fun tripRunningEntirelyAfterMidnight_belongsToPreviousServiceDay() {
        assertTracks("08", "2026-12-30 00:20:00", 7, "PF 01", LiveStatusType.WAITING_TERMINAL)
        assertTracks("08", "2026-12-30 01:00:00", 7, "PF 01", LiveStatusType.IN_TRANSIT)
    }

    @Test
    fun trainWithoutOvernightTrip_isUnchanged() {
        assertTracks("06", "2026-12-29 11:30:00", 4, "PF 02", LiveStatusType.WAITING_TERMINAL)
        assertTracks("06", "2026-12-29 12:00:00", 4, "PF 02", LiveStatusType.IN_TRANSIT)
        assertTracks("06", "2026-12-29 13:00:00", 4, "PF 02", LiveStatusType.COMPLETED)
    }

    @Test
    fun serviceDay_countsTimesAfterMidnightOnTheNextDay() {
        assertEquals(24 * 3600 + 18 * 60, ServiceDay.serviceSeconds("00:18:00"))
        assertEquals(5 * 3600, ServiceDay.serviceSeconds("05:00:00"))
        assertTrue(ServiceDay.isAfterMidnight("00:00:00"))
        assertFalse(ServiceDay.isAfterMidnight("23:59:59"))
        assertFalse(ServiceDay.isAfterMidnight(null))
        assertEquals(1, ServiceDay.daysBetween(at("2026-12-31 23:59:00"), at("2027-01-01 00:01:00")))
    }

    @Test
    fun alarmForStopAfterMidnight_ringsTomorrowNotImmediately() {
        val today = StationAlarmManager.calculateTargetEpochMs("00:18:00", 5)
        val tomorrow = StationAlarmManager.calculateTargetEpochMs("00:18:00", 5, daysFromToday = 1)
        assertEquals("00:13:00", SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(tomorrow)))
        assertEquals(1, ServiceDay.daysBetween(Date(today), Date(tomorrow)))
        assertTrue(tomorrow > System.currentTimeMillis())
    }
}
