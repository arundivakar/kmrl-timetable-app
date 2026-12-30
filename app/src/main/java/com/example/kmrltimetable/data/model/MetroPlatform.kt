package com.example.kmrltimetable.data.model

/**
 * Single source of truth for KMRL platform identification.
 *
 * - **PF 01 – DOWN platform:** trains travelling TPHT (Tripunithura) -> ALVA (Aluva)
 * - **PF 02 – UP platform:** trains travelling ALVA (Aluva) -> TPHT (Tripunithura)
 *
 * Every screen, dialog and notification must resolve its platform through [forDirection] so that
 * the platform always agrees with the trip's direction. The timetable itself only stores the direction.
 */
enum class MetroPlatform(
    val number: Int,
    val direction: String,
    val destination: String
) {
    PF_01(number = 1, direction = "DOWN", destination = "Aluva"),
    PF_02(number = 2, direction = "UP", destination = "Tripunithura");

    /** e.g. "PF 01" */
    val label: String = "PF 0$number"

    /** e.g. "PF 01 (Towards Aluva)" */
    val labelWithDestination: String = "$label (Towards $destination)"

    companion object {
        /** Resolves the platform from a timetable direction ("UP" or "DOWN"). */
        fun forDirection(direction: String): MetroPlatform =
            if (direction == PF_02.direction) PF_02 else PF_01

        /** Resolves the platform to board at for a journey; station ids increase from Aluva to Tripunithura. */
        fun forRoute(fromStationId: Int, toStationId: Int): MetroPlatform =
            if (fromStationId < toStationId) PF_02 else PF_01
    }
}
