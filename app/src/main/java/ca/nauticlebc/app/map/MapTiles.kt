package ca.nauticlebc.app.map

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

/** One depth band in a depth tile: the whole tile, or rings filled even-odd. */
class DepthBand(val band: Int, val full: Boolean, val rings: List<IntArray>) {
    /** Is the tile-local point inside this band? Even-odd over all the rings. */
    fun contains(x: Double, y: Double): Boolean {
        if (full) return true
        var inside = false
        for (r in rings) {
            val n = r.size / 2
            var j = n - 1
            for (i in 0 until n) {
                val xi = r[2 * i].toDouble(); val yi = r[2 * i + 1].toDouble()
                val xj = r[2 * j].toDouble(); val yj = r[2 * j + 1].toDouble()
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
                j = i
            }
        }
        return inside
    }
}

/** One decoded map tile. Points are tile-local (0..[MapTiles.EXTENT] across), interleaved x, y. */
class MapTile(val fullLand: Boolean, val rings: List<IntArray>, val lines: List<IntArray>)

/**
 * Reader for the learning map's tile file (format: tools/map/tilecodec.py). The whole file is held in memory and
 * tiles are decoded on demand.
 */
class MapTiles(private val data: ByteArray) {
    val minZoom: Int
    val maxZoom: Int
    private val index = HashMap<Long, Long>() // key -> (offset shl 32) or length

    init {
        require(data.size >= 15 && String(data, 0, 8, Charsets.US_ASCII) == MAGIC) { "not a NauticleBC map file" }
        minZoom = u8(9)
        maxZoom = u8(10)
        val count = u32(11).toInt()
        var p = 15
        repeat(count) {
            val z = u8(p)
            val x = u16(p + 1)
            val y = u16(p + 3)
            val off = u32(p + 5)
            val len = u32(p + 9)
            index[key(z, x, y)] = (off shl 32) or len
            p += 13
        }
    }

    val tileCount: Int get() = index.size

    fun has(z: Int, x: Int, y: Int): Boolean = index.containsKey(key(z, x, y))

    /** The tile, or null when there is none (open water, or outside the map). */
    fun tile(z: Int, x: Int, y: Int): MapTile? {
        val e = index[key(z, x, y)] ?: return null
        var pos = (e ushr 32).toInt()
        val flags = data[pos].toInt() and 0xFF
        pos += 1
        val (rings, p2) = paths(pos)
        val (lines, _) = paths(p2)
        return MapTile(flags and FLAG_FULL_LAND != 0, rings, lines)
    }

    /** A depth tile (depth.bin): the bands present, shallowest first. Null when there is no depth data here. */
    fun bands(z: Int, x: Int, y: Int): List<DepthBand>? {
        val e = index[key(z, x, y)] ?: return null
        var pos = (e ushr 32).toInt()
        val (n, p0) = varint(pos)
        pos = p0
        val out = ArrayList<DepthBand>(n.toInt())
        repeat(n.toInt()) {
            val band = u8(pos)
            val full = u8(pos + 1) == 1
            val (rings, p1) = paths(pos + 2)
            pos = p1
            out.add(DepthBand(band, full, rings))
        }
        return out
    }

    private fun paths(start: Int): Pair<List<IntArray>, Int> {
        var pos = start
        val (n, p0) = varint(pos)
        pos = p0
        val out = ArrayList<IntArray>(n.toInt())
        repeat(n.toInt()) {
            val (count, p1) = varint(pos)
            pos = p1
            val pts = IntArray(count.toInt() * 2)
            var x = 0
            var y = 0
            for (i in 0 until count.toInt()) {
                val (dx, a) = varint(pos)
                val (dy, b) = varint(a)
                pos = b
                x += unzigzag(dx)
                y += unzigzag(dy)
                pts[2 * i] = x
                pts[2 * i + 1] = y
            }
            out.add(pts)
        }
        return out to pos
    }

    private fun varint(start: Int): Pair<Long, Int> {
        var pos = start
        var shift = 0
        var result = 0L
        while (true) {
            val b = data[pos].toInt() and 0xFF
            pos++
            result = result or ((b and 0x7F).toLong() shl shift)
            if (b and 0x80 == 0) return result to pos
            shift += 7
        }
    }

    private fun unzigzag(n: Long): Int = ((n ushr 1) xor -(n and 1)).toInt()
    private fun u8(p: Int) = data[p].toInt() and 0xFF
    private fun u16(p: Int) = u8(p) or (u8(p + 1) shl 8)
    private fun u32(p: Int): Long = (u16(p).toLong()) or (u16(p + 2).toLong() shl 16)

    companion object {
        const val MAGIC = "NBCMAP01"
        const val EXTENT = 4096
        const val FLAG_FULL_LAND = 1
        fun key(z: Int, x: Int, y: Int): Long = (z.toLong() shl 48) or (x.toLong() shl 24) or y.toLong()
    }
}

/** Depth band edges in metres, as built by tools/map/build_depth.py: band i is EDGES[i] to EDGES[i + 1]. */
object DepthBands {
    val EDGES = intArrayOf(0, 5, 10, 20, 50, 100, 200, 500)
    val count: Int get() = EDGES.size
}

/** Web Mercator in "world" units: x and y both run 0..1, y down from the north. */
object Mercator {
    fun x(lon: Double): Double = (lon + 180.0) / 360.0
    fun y(lat: Double): Double {
        val r = Math.toRadians(lat)
        return (1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0
    }
    fun lon(x: Double): Double = x * 360.0 - 180.0
    fun lat(y: Double): Double = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * y))))

    /** Ground metres per world unit at a latitude. */
    fun metresPerWorld(lat: Double): Double = 40_075_016.686 * cos(Math.toRadians(lat))
}
