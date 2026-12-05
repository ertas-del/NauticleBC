package ca.nauticlebc.app.map

/**
 * Pilotage detail read from a light's entry in the Coast Guard List of Lights.
 *
 * The list gives the limits of light sectors as bearings from seaward, in clockwise order ("R 195°-332°; W 332°-195°"
 * means an observer who sees the light bearing between 195° and 332° sees it red). For range lights it gives the rear
 * light's position as a bearing and distance from the front light, the bearing again from seaward
 * ("049°38' 100.9 m from front.").
 */
data class LightSector(val colour: String, val from: Double, val to: Double) {
    /** Clockwise width of the sector in degrees, 0 < sweep <= 360. */
    val sweep: Double
        get() {
            val d = ((to - from) % 360.0 + 360.0) % 360.0
            return if (d == 0.0) 360.0 else d
        }
}

/** Where a light can be seen ("Visible 040°-307°") or is hidden ("Obscured 277°-102° by land"), bearings from seaward. */
data class LightArc(val visible: Boolean, val from: Double, val to: Double)

/** A leading line: the bearing from seaward (the course along the line towards the lights) and the rear light's distance from the front, metres. */
data class RangeLine(val bearing: Double, val metres: Double)

object LightPilotage {
    private val DEG = """(\d{1,3})°(?:\s*(\d{1,2}(?:\.\d+)?)['′])?"""
    private val SECTOR = Regex("""(?<![A-Za-z])(R|W|G|Y)\s+$DEG\s*[-–]\s*$DEG""")
    private val ARC = Regex("""(Visible|Obscured)\s+$DEG\s*[-–]\s*$DEG""")
    private val RANGE = Regex("""^\s*$DEG\s+(\d+(?:\.\d+)?)\s*m\s+from\s+front""")

    private fun deg(d: String, m: String) = d.toDouble() + (m.toDoubleOrNull() ?: 0.0) / 60.0

    fun sectors(remarks: String): List<LightSector> = SECTOR.findAll(remarks).mapNotNull { m ->
        val (c, d1, m1, d2, m2) = m.destructured
        val from = deg(d1, m1)
        val to = deg(d2, m2)
        if (from > 360.0 || to > 360.0) null else LightSector(c, from % 360.0, to % 360.0)
    }.toList()

    fun arcs(remarks: String): List<LightArc> = ARC.findAll(remarks).mapNotNull { m ->
        val (word, d1, m1, d2, m2) = m.destructured
        val from = deg(d1, m1)
        val to = deg(d2, m2)
        if (from > 360.0 || to > 360.0) null else LightArc(word == "Visible", from % 360.0, to % 360.0)
    }.toList()

    fun range(location: String): RangeLine? = RANGE.find(location)?.let { m ->
        val (d, mins, metres) = m.destructured
        val b = deg(d, mins)
        if (b > 360.0) null else RangeLine(b % 360.0, metres.toDouble())
    }
}
