package com.example.kmrltimetable.data.repository

import com.example.kmrltimetable.data.local.TimetableDao
import com.example.kmrltimetable.data.local.entity.ScheduleOverrideEntity
import com.example.kmrltimetable.data.local.entity.StationEntity
import com.example.kmrltimetable.data.local.entity.JourneyResult
import com.example.kmrltimetable.data.local.entity.StationTrainResult
import com.example.kmrltimetable.data.local.entity.TrainTripInfo
import com.example.kmrltimetable.data.local.entity.TripStopDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TimetableRepository(
    private val dao: TimetableDao
) {

    fun getStations(): Flow<List<StationEntity>> {
        return dao.getAllStations()
    }

    fun getEffectiveTimetableNameForDate(date: Date): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dateStr = dateFormat.format(date)
        
        val override = dao.getOverrideForDate(dateStr)
        if (override != null) {
            return override.timetableName
        }

        val cal = Calendar.getInstance().apply { time = date }
        // Calendar.DAY_OF_WEEK is 1-indexed starting Sunday. Python parser dayOfWeek is 0-indexed starting Monday.
        val dayOfWeek = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday=0 ... Saturday=5, Sunday=6

        return if (dayOfWeek == 6) {
            // Sunday uses Sunday default
            dao.getDefaultTimetableForDay(6)?.timetableName
                ?: dao.getDefaultTimetableForDay(0)?.timetableName
                ?: "13S010326_5TPHT_MRP1"
        } else {
            // Monday through Saturday (0..5) uses Weekday default (day 0)
            dao.getDefaultTimetableForDay(0)?.timetableName
                ?: dao.getDefaultTimetableForDay(dayOfWeek)?.timetableName
                ?: "16W070926_TPHTOFFPEAK_MRP1"
        }
    }

    suspend fun getUpcomingTrains(
        fromStationId: Int,
        toStationId: Int,
        limit: Int = 100,
        currentDate: Date = Date(),
        timeStrOverride: String? = null
    ): Pair<String, List<JourneyResult>> = withContext(Dispatchers.IO) {
        val direction = if (fromStationId < toStationId) "UP" else "DOWN"
        
        // 1. Determine Timetable to use
        val timetableName = getEffectiveTimetableNameForDate(currentDate)
        
        val timetable = dao.getTimetableByName(timetableName)
            ?: dao.getAllTimetables().maxByOrNull { it.id }
            ?: return@withContext Pair(timetableName, emptyList())
        
        // 2. Query trains
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
        val timeStr = timeStrOverride ?: timeFormat.format(currentDate)
        
        val results = dao.getUpcomingDepartures(
            timetableId = timetable.id,
            direction = direction,
            fromStationId = fromStationId,
            toStationId = toStationId,
            timeStr = timeStr,
            limit = limit
        )
        return@withContext Pair(timetable.name, results)
    }

    /** 
     * Get all trains calling at a given station for both directions.
     * Resolves the correct timetable for the date (respecting overrides + day defaults).
     */
    suspend fun getStationTimings(
        stationId: Int,
        currentDate: Date = Date()
    ): Triple<String, List<StationTrainResult>, List<StationTrainResult>> = withContext(Dispatchers.IO) {
        // Determine timetable
        val timetableName = getEffectiveTimetableNameForDate(currentDate)

        val timetable = dao.getTimetableByName(timetableName)
            ?: dao.getAllTimetables().maxByOrNull { it.id }
            ?: return@withContext Triple(timetableName, emptyList(), emptyList())

        val all = dao.getStationTimings(timetable.id, stationId)

        // UP = towards TPHT (station sequence increases), DOWN = towards Aluva
        val upTrains   = all.filter { it.direction == "UP" }
        val downTrains = all.filter { it.direction == "DOWN" }

        return@withContext Triple(timetableName, upTrains, downTrains)
    }

    suspend fun getAvailableTrainNumbers(currentDate: Date = Date()): List<String> = withContext(Dispatchers.IO) {
        val timetableName = getEffectiveTimetableNameForDate(currentDate)
        val timetable = dao.getTimetableByName(timetableName)
            ?: dao.getAllTimetables().maxByOrNull { it.id }
            ?: return@withContext emptyList()
        dao.getAllTrainNumbers(timetable.id)
    }

    suspend fun getTrainTrackingData(
        trainNoInput: String,
        currentDate: Date = Date(),
        timeStrOverride: String? = null
    ): TrainTrackingData? = withContext(Dispatchers.IO) {
        val cleanNo = trainNoInput.trim().trimStart('0')
        if (cleanNo.isEmpty()) return@withContext null
        val paddedNo = cleanNo.padStart(2, '0')

        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
        val currentTimeStr = timeStrOverride ?: timeFormat.format(currentDate)

        // Just after midnight the train may still be finishing the previous day's service
        val previousDay = if (ServiceDay.isAfterMidnight(currentTimeStr)) {
            loadTrainService(cleanNo, paddedNo, ServiceDay.previousDate(currentDate))
                ?.takeIf { it.endSec >= ServiceDay.serviceSeconds(currentTimeStr) }
        } else null
        val service = previousDay
            ?: loadTrainService(cleanNo, paddedNo, currentDate)
            ?: return@withContext null

        val dayOffset = if (previousDay != null) 1 else 0
        val currentSec = ServiceDay.clockSeconds(currentTimeStr) + dayOffset * ServiceDay.SECONDS_PER_DAY
        val tripEntities = service.trips

        // Find active trip or next trip from lightweight trip info (no N+1 queries!)
        var activeIndex = -1
        for (i in tripEntities.indices) {
            val trip = tripEntities[i]
            val sSec = ServiceDay.serviceSeconds(trip.startTime)
            val eSec = ServiceDay.serviceSeconds(trip.endTime)
            if (currentSec in sSec..eSec) {
                activeIndex = i
                break
            }
        }

        // If no trip is currently in-transit, find next upcoming trip
        if (activeIndex == -1) {
            for (i in tripEntities.indices) {
                val sSec = ServiceDay.serviceSeconds(tripEntities[i].startTime)
                if (currentSec < sSec) {
                    activeIndex = i
                    break
                }
            }
        }

        // If all trips for the day have finished, point to the last trip
        if (activeIndex == -1) {
            activeIndex = tripEntities.size - 1
        }

        // ULTRA-FAST LOAD: Fetch 25 stops ONLY for the active trip (1 single query instead of 30+ queries!)
        val activeTrip = tripEntities[activeIndex]
        val activeStops = dao.getStopsForTrip(activeTrip.id, activeTrip.direction)
        val activeTripWithStops = TripWithStops(activeTrip, activeStops)

        val tripsWithStops = tripEntities.mapIndexed { idx, trip ->
            if (idx == activeIndex) {
                activeTripWithStops
            } else {
                TripWithStops(trip, emptyList())
            }
        }

        val liveLocation = calculateLiveLocation(activeTripWithStops, currentTimeStr, dayOffset)

        TrainTrackingData(
            trainNo = paddedNo,
            timetableName = service.timetableName,
            trips = tripsWithStops,
            activeTripIndex = activeIndex,
            liveLocation = liveLocation,
            serviceDate = service.date,
            serviceEndSec = service.endSec
        )
    }

    suspend fun getStopsForTrip(tripId: Int, direction: String): List<TripStopDetail> = withContext(Dispatchers.IO) {
        dao.getStopsForTrip(tripId, direction)
    }

    /** @param dayOffset calendar days since the trip's service date: 1 when following an overnight trip after midnight */
    fun calculateLiveLocation(tripWithStops: TripWithStops, currentTimeStr: String, dayOffset: Int = 0): TrainLiveLocation {
        val stops = tripWithStops.stops
        val currentSec = ServiceDay.clockSeconds(currentTimeStr) + dayOffset * ServiceDay.SECONDS_PER_DAY
        val timedStops = stops.mapIndexed { idx, st -> Pair(idx, st) }.filter { it.second.departureTime != null }

        if (timedStops.isEmpty()) {
            return TrainLiveLocation(
                statusText = "Schedule unavailable",
                statusType = LiveStatusType.NOT_STARTED,
                detailText = "No departure times found for this trip",
                lastPassedIndex = 0,
                nextUpcomingIndex = 0,
                progressFraction = 0f
            )
        }

        val firstStop = timedStops.first()
        val lastStop = timedStops.last()
        val startSec = ServiceDay.serviceSeconds(firstStop.second.departureTime)
        val endSec = ServiceDay.serviceSeconds(lastStop.second.departureTime)

        if (currentSec < startSec) {
            val diffMins = ((startSec - currentSec) / 60).coerceAtLeast(1)
            return TrainLiveLocation(
                statusText = "Waiting at ${firstStop.second.stationName}",
                statusType = LiveStatusType.WAITING_TERMINAL,
                detailText = "Departs in ~$diffMins min (${firstStop.second.departureTime})",
                lastPassedIndex = -1,
                nextUpcomingIndex = firstStop.first,
                progressFraction = 0f
            )
        }

        if (currentSec > endSec) {
            return TrainLiveLocation(
                statusText = "Trip completed at ${lastStop.second.stationName}",
                statusType = LiveStatusType.COMPLETED,
                detailText = "Arrived at ${lastStop.second.departureTime}",
                lastPassedIndex = lastStop.first,
                nextUpcomingIndex = -1,
                progressFraction = 1f
            )
        }

        for (i in 0 until timedStops.size - 1) {
            val s1 = timedStops[i]
            val s2 = timedStops[i + 1]
            val t1 = ServiceDay.serviceSeconds(s1.second.departureTime)
            val t2 = ServiceDay.serviceSeconds(s2.second.departureTime)

            if (currentSec in t1..t2) {
                val span = (t2 - t1).coerceAtLeast(1)
                val progress = (currentSec - t1).toFloat() / span.toFloat()

                return if (currentSec - t1 <= 25) {
                    TrainLiveLocation(
                        statusText = "At ${s1.second.stationName}",
                        statusType = LiveStatusType.AT_STATION,
                        detailText = "Departing towards ${s2.second.stationName}",
                        lastPassedIndex = s1.first,
                        nextUpcomingIndex = s2.first,
                        progressFraction = 0f
                    )
                } else if (t2 - currentSec <= 20) {
                    TrainLiveLocation(
                        statusText = "Arriving at ${s2.second.stationName}",
                        statusType = LiveStatusType.IN_TRANSIT,
                        detailText = "Next stop in < 1 min (${s2.second.departureTime})",
                        lastPassedIndex = s1.first,
                        nextUpcomingIndex = s2.first,
                        progressFraction = progress
                    )
                } else {
                    TrainLiveLocation(
                        statusText = "Between ${s1.second.stationName} and ${s2.second.stationName}",
                        statusType = LiveStatusType.IN_TRANSIT,
                        detailText = "En route to ${s2.second.stationName} (${s2.second.departureTime})",
                        lastPassedIndex = s1.first,
                        nextUpcomingIndex = s2.first,
                        progressFraction = progress
                    )
                }
            }
        }

        return TrainLiveLocation(
            statusText = "In transit",
            statusType = LiveStatusType.IN_TRANSIT,
            detailText = "Following schedule",
            lastPassedIndex = 0,
            nextUpcomingIndex = 1,
            progressFraction = 0.5f
        )
    }

    private class TrainService(
        val date: Date,
        val timetableName: String,
        val trips: List<TrainTripInfo>
    ) {
        val endSec: Int = trips.maxOf { ServiceDay.serviceSeconds(it.endTime) }
    }

    /** All trips [cleanNo] makes in the service starting on [date], in running order. */
    private fun loadTrainService(cleanNo: String, paddedNo: String, date: Date): TrainService? {
        val timetable = dao.getTimetableByName(getEffectiveTimetableNameForDate(date))
            ?: dao.getAllTimetables().maxByOrNull { it.id }
            ?: return null
        val trips = dao.getTripsForTrain(timetable.id, cleanNo, paddedNo)
            .map(::withActualEndpoints)
            .sortedBy { ServiceDay.serviceSeconds(it.startTime) }
        return if (trips.isEmpty()) null else TrainService(date, timetable.name, trips)
    }

    /**
     * The trip query reports the earliest and latest clock time as start and end. For a trip that crosses
     * midnight those are not its endpoints (23:39 -> 00:18 comes back as 00:18 -> 23:39), which made it look
     * active all day, so read the real first and last stop instead.
     */
    private fun withActualEndpoints(trip: TrainTripInfo): TrainTripInfo {
        val crossesMidnight = ServiceDay.isAfterMidnight(trip.startTime) && !ServiceDay.isAfterMidnight(trip.endTime)
        if (!crossesMidnight) return trip
        val times = dao.getStopsForTrip(trip.id, trip.direction).mapNotNull { it.departureTime }
        return trip.copy(startTime = times.first(), endTime = times.last())
    }
}

data class TrainLiveLocation(
    val statusText: String,
    val statusType: LiveStatusType,
    val detailText: String,
    val lastPassedIndex: Int,
    val nextUpcomingIndex: Int,
    val progressFraction: Float // 0f..1f
)

enum class LiveStatusType {
    IN_TRANSIT,
    AT_STATION,
    WAITING_TERMINAL,
    NOT_STARTED,
    COMPLETED
}

data class TripWithStops(
    val trip: com.example.kmrltimetable.data.local.entity.TrainTripInfo,
    val stops: List<com.example.kmrltimetable.data.local.entity.TripStopDetail>
)

data class TrainTrackingData(
    val trainNo: String,
    val timetableName: String,
    val trips: List<TripWithStops>,
    val activeTripIndex: Int,
    val liveLocation: TrainLiveLocation,
    /** Date whose timetable these trips belong to; yesterday while an overnight trip is still running */
    val serviceDate: Date,
    /** When this train's service ends, in seconds since 00:00 of [serviceDate] */
    val serviceEndSec: Int
)
