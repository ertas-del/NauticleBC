package ca.nauticlebc.app.map

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A light from the Canadian Coast Guard List of Lights, Pacific Coast (tools/map/build_lights.py): its list number,
 * name, position, characteristic, height above water in metres, nominal range in nautical miles, the structure
 * and any remarks, as printed.
 */
@Serializable
data class MapLight(
    val no: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val ch: String,
    val h: Double? = null,
    val r: Double? = null,
    val desc: String = "",
    val rem: String = "",
    val loc: String = "",
) {
    val x: Double by lazy { Mercator.x(lon) }
    val y: Double by lazy { Mercator.y(lat) }
    val character: LightCharacter by lazy { LightCharacter.parse(ch) }
    val sectors: List<LightSector> by lazy { LightPilotage.sectors(rem) }
    val range: RangeLine? by lazy { LightPilotage.range(loc) }
    val arcs: List<LightArc> by lazy { LightPilotage.arcs(rem) }

    /** Lights with a long range are shown from further out. */
    val minZoom: Double
        get() = when {
            (r ?: 0.0) >= 15 -> 6.0
            (r ?: 0.0) >= 10 -> 7.5
            (r ?: 0.0) >= 6 -> 9.0
            else -> 10.5
        }
}

@Serializable
data class MapLightsFile(val source: String = "", val edition: String = "", val lights: List<MapLight> = emptyList())

object MapLights {
    private val json = Json { ignoreUnknownKeys = true }
    fun parse(text: String): MapLightsFile? = runCatching { json.decodeFromString(MapLightsFile.serializer(), text) }.getOrNull()
}
