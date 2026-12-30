package com.example.kmrltimetable.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Guards the KMRL platform convention: PF 01 = DOWN (TPHT -> ALVA), PF 02 = UP (ALVA -> TPHT). */
class MetroPlatformTest {

    @Test
    fun downTrains_usePlatform1_towardsAluva() {
        val platform = MetroPlatform.forDirection("DOWN")
        assertEquals(1, platform.number)
        assertEquals("PF 01", platform.label)
        assertEquals("PF 01 (Towards Aluva)", platform.labelWithDestination)
    }

    @Test
    fun upTrains_usePlatform2_towardsTripunithura() {
        val platform = MetroPlatform.forDirection("UP")
        assertEquals(2, platform.number)
        assertEquals("PF 02", platform.label)
        assertEquals("PF 02 (Towards Tripunithura)", platform.labelWithDestination)
    }

    @Test
    fun boardingPlatform_followsTheRouteDirection() {
        val aluva = 1
        val tripunithura = 25
        assertEquals("PF 02", MetroPlatform.forRoute(aluva, tripunithura).label)
        assertEquals("PF 01", MetroPlatform.forRoute(tripunithura, aluva).label)
    }
}
