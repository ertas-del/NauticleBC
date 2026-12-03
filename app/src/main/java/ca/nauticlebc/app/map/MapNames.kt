package ca.nauticlebc.app.map

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A place name on the learning map (tools/map/build_names.py). [z] is the zoom it is shown from. */
@Serializable
data class MapName(val n: String, val k: String, val lat: Double, val lon: Double, val z: Int, val s: Double = 0.0) {
    val x: Double by lazy { Mercator.x(lon) }
    val y: Double by lazy { Mercator.y(lat) }
}

@Serializable
data class MapNamesFile(val attribution: String = "", val names: List<MapName> = emptyList())

object MapNames {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): List<MapName> = runCatching { json.decodeFromString(MapNamesFile.serializer(), text).names }.getOrDefault(emptyList())

    /** The names to try at a zoom, in priority order: the file is already sorted most important first. */
    fun visibleAt(names: List<MapName>, zoom: Double): List<MapName> = names.filter { it.z <= zoom + 0.25 }
}
