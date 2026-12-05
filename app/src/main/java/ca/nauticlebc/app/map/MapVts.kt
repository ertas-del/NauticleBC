package ca.nauticlebc.app.map

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A VTS calling-in point (tools/map/build_vts.py, from Radio Aids to Marine Navigation, Part 3): its zone, number,
 * name, sector and VHF channel, the description as published, and a shape for the map: a line through two or more
 * positions ("line"), a line both ways through one position on a pair of bearings ("through"), a line out from one
 * position on a bearing ("from"), an arc of [radiusNm] between two bearings from seaward ("arc"), or a circle of
 * [radiusNm] round one position ("circle").
 */
@Serializable
data class VtsPoint(
    val zone: String,
    val no: String,
    val name: String,
    val sector: String = "",
    val channel: String? = null,
    val desc: String = "",
    val kind: String,
    val points: List<List<Double>>,
    val bearings: List<Int> = emptyList(),
    @kotlinx.serialization.SerialName("radius_nm") val radiusNm: Double? = null,
) {
    val id: String get() = "$zone $no"
    val lat: Double get() = points.first()[0]
    val lon: Double get() = points.first()[1]
    val x: Double by lazy { Mercator.x(lon) }
    val y: Double by lazy { Mercator.y(lat) }
}

@Serializable
data class VtsFile(val source: String = "", val url: String = "", val points: List<VtsPoint> = emptyList())

object MapVts {
    private val json = Json { ignoreUnknownKeys = true }
    fun parse(text: String): List<VtsPoint> =
        runCatching { json.decodeFromString(VtsFile.serializer(), text).points }.getOrDefault(emptyList())
            .filter { p -> p.points.isNotEmpty() && p.points.all { it.size == 2 } }
}
