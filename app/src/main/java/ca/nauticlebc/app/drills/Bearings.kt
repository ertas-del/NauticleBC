package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** What three compass bearings and ranges of another vessel say (colregs.rule-07). */
enum class BearingVerdict(@StringRes val label: Int, @StringRes val explain: Int) {
    RISK(R.string.risk_verdict_risk, R.string.risk_explain_risk),
    PASS_AHEAD(R.string.risk_verdict_ahead, R.string.risk_explain_ahead),
    PASS_ASTERN(R.string.risk_verdict_astern, R.string.risk_explain_astern),
    OPENING(R.string.risk_verdict_opening, R.string.risk_explain_opening),
}

/** One observation: minutes from the first, compass bearing in degrees, range in nautical miles. */
data class Observation(val minute: Int, val bearing: Int, val range: Double)

data class BearingProblem(val heading: Int, val speed: Int, val seen: List<Observation>, val verdict: BearingVerdict)

/**
 * Invented situations worked out from real geometry: your vessel and another, both on steady courses, with the
 * other's compass bearing and range taken three times, 3 minutes apart. Borderline cases (a change of 1 to 3
 * degrees) are never asked, since the honest answer to those is "treat it as risk and watch closely".
 */
object BearingDrills {
    private const val STEADY = 1.0
    private const val CLEAR = 3.0

    fun wrap(d: Double): Double = ((d % 360.0) + 360.0) % 360.0

    /** Signed smallest change from [a] to [b], in degrees. */
    fun change(a: Double, b: Double): Double {
        var d = wrap(b) - wrap(a)
        if (d > 180) d -= 360
        if (d < -180) d += 360
        return d
    }

    /** Works out the verdict from the observations alone, as the watchkeeper would. */
    fun classify(heading: Int, seen: List<Observation>): BearingVerdict? {
        val first = seen.first()
        val last = seen.last()
        if (last.range >= first.range) return BearingVerdict.OPENING
        val d = change(first.bearing.toDouble(), last.bearing.toDouble())
        if (abs(d) < STEADY) return BearingVerdict.RISK
        if (abs(d) < CLEAR) return null
        val relative = wrap(first.bearing.toDouble() - heading)
        val starboard = relative < 180.0
        // On the starboard side a rising bearing moves aft; on the port side a falling one does.
        val movingAft = if (starboard) d > 0 else d < 0
        return if (movingAft) BearingVerdict.PASS_ASTERN else BearingVerdict.PASS_AHEAD
    }

    private fun observe(heading: Int, speed: Int, sx: Double, sy: Double, vx: Double, vy: Double): List<Observation> {
        val hx = sin(Math.toRadians(heading.toDouble())) * speed
        val hy = cos(Math.toRadians(heading.toDouble())) * speed
        return listOf(0, 3, 6).map { m ->
            val t = m / 60.0
            val dx = sx + vx * t - hx * t
            val dy = sy + vy * t - hy * t
            val b = wrap(Math.toDegrees(atan2(dx, dy)))
            Observation(m, Math.round(b).toInt() % 360, Math.round(hypot(dx, dy) * 10) / 10.0)
        }
    }

    fun problem(random: Random): BearingProblem {
        val want = BearingVerdict.entries.random(random)
        repeat(2000) {
            val heading = random.nextInt(0, 360)
            val speed = random.nextInt(7, 13)
            val side = if (random.nextBoolean()) 1 else -1
            val rel = side * random.nextInt(25, 95)
            val range = 3.0 + random.nextDouble() * 2.0
            val brg = Math.toRadians((heading + rel).toDouble())
            val sx = sin(brg) * range
            val sy = cos(brg) * range
            val tSpeed = random.nextInt(6, 15).toDouble()
            val (vx, vy) = if (want == BearingVerdict.RISK) {
                // Head for the point where you will be when she arrives: a true collision course.
                val minutes = range / (speed + tSpeed) * 60.0 * (1.0 + random.nextDouble())
                val t = minutes / 60.0
                val px = sin(Math.toRadians(heading.toDouble())) * speed * t
                val py = cos(Math.toRadians(heading.toDouble())) * speed * t
                val dist = hypot(px - sx, py - sy)
                Pair((px - sx) / dist * (dist / t), (py - sy) / dist * (dist / t))
            } else {
                val c = Math.toRadians(random.nextInt(0, 360).toDouble())
                Pair(sin(c) * tSpeed, cos(c) * tSpeed)
            }
            val speedThere = hypot(vx, vy)
            if (speedThere < 4.0 || speedThere > 18.0) return@repeat
            val seen = observe(heading, speed, sx, sy, vx, vy)
            if (seen.last().range < 1.0) return@repeat
            if (classify(heading, seen) == want) return BearingProblem(heading, speed, seen, want)
        }
        // Practically unreachable; fall back to a plain collision course.
        val seen = listOf(Observation(0, 45, 3.0), Observation(3, 45, 2.5), Observation(6, 45, 2.0))
        return BearingProblem(0, 10, seen, BearingVerdict.RISK)
    }
}
