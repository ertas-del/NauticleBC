package ca.nauticlebc.app.map

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One month's average at a lightstation: year, month (1 to 12), temperature in °C and salinity, when measured. */
@Serializable
data class SstMonth(val y: Int, val m: Int, val t: Double, val s: Double? = null)

/**
 * A BC lightstation that samples the sea surface once a day near daytime high tide (DFO, tools/map/build_sst.py):
 * the 1991 to 2020 normal for each month (null where there were too few years) and the latest twelve monthly
 * averages in the data.
 */
@Serializable
data class SstStation(
    val name: String,
    val lat: Double,
    val lon: Double,
    val from: Int = 0,
    val to: Int = 0,
    val normal: List<Double?> = emptyList(),
    val recent: List<SstMonth> = emptyList(),
) {
    val x: Double by lazy { Mercator.x(lon) }
    val y: Double by lazy { Mercator.y(lat) }
    val latest: SstMonth? get() = recent.lastOrNull()

    /** The normal for a month (1 to 12), or null. */
    fun normalFor(month: Int): Double? = normal.getOrNull(month - 1)

    /** How far the latest month was above (+) or below (-) its normal, rounded to 0.1 °C, or null. */
    fun latestDifference(): Double? {
        val l = latest ?: return null
        val n = normalFor(l.m) ?: return null
        return Math.round((l.t - n) * 10) / 10.0
    }
}

@Serializable
data class SstFile(val source: String = "", val licence: String = "", val stations: List<SstStation> = emptyList())

object MapSst {
    private val json = Json { ignoreUnknownKeys = true }
    fun parse(text: String): SstFile? = runCatching { json.decodeFromString(SstFile.serializer(), text) }.getOrNull()
}
