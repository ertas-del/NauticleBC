package ca.nauticlebc.app.map

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A pilot boarding station on the Pacific coast (app/src/main/assets/pilotage/stations.json): its name and position,
 * where it is in words, the notice the Pacific Pilotage Regulations ask for, and a note on where the position comes from.
 */
@Serializable
data class PilotStation(
    val name: String,
    val lat: Double,
    val lon: Double,
    val where: String = "",
    val notice: String = "",
    val note: String = "",
) {
    val x: Double by lazy { Mercator.x(lon) }
    val y: Double by lazy { Mercator.y(lat) }
}

@Serializable
data class PilotStationsFile(val source: String = "", val stations: List<PilotStation> = emptyList())

object MapPilotage {
    private val json = Json { ignoreUnknownKeys = true }
    fun parse(text: String): List<PilotStation> =
        runCatching { json.decodeFromString(PilotStationsFile.serializer(), text).stations }.getOrDefault(emptyList())
}
