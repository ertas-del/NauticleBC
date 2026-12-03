package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** What a radar plot question asks for (radar.plotting-cpa-tcpa). */
enum class PlotAsk(@StringRes val prompt: Int, @StringRes val unit: Int) {
    CPA(R.string.plot_ask_cpa, R.string.drill_unit_nm),
    TCPA(R.string.plot_ask_tcpa, R.string.drill_unit_minutes),
    REL_SPEED(R.string.plot_ask_speed, R.string.drill_unit_knots),
}

/** A point on the plot in nautical miles from own ship: x east, y north. */
data class PlotPoint(val x: Double, val y: Double) {
    val range: Double get() = hypot(x, y)
    val bearing: Int get() = (((Math.toDegrees(atan2(x, y)) % 360) + 360) % 360).roundToInt() % 360
}

/**
 * A relative plot: the target at R, and at M six minutes later. Built backwards from a chosen CPA and time so
 * the answers are exact, and laid out so that four choices are far enough apart to read off a phone screen.
 */
data class RadarPlot(
    val r: PlotPoint,
    val m: PlotPoint,
    val cpaPoint: PlotPoint,
    val cpa: Double,
    val tcpaMinutes: Int,
    val relSpeed: Int,
    val ask: PlotAsk,
    val choices: List<Double>,
) {
    val answer: Double get() = when (ask) {
        PlotAsk.CPA -> cpa
        PlotAsk.TCPA -> tcpaMinutes.toDouble()
        PlotAsk.REL_SPEED -> relSpeed.toDouble()
    }
}

object RadarPlots {
    fun next(random: Random): RadarPlot {
        val cpa = random.nextInt(0, 9) * 0.25                 // 0 to 2 miles
        val relSpeed = random.nextInt(6, 19)                  // knots, so a 12 minute plot always fits
        // 12 to 30 minutes from M, as long as R still fits inside the 6 mile ring.
        val fits = (2..5).map { it * 6 }.filter { relSpeed * (it / 60.0 + 0.1) <= 5.6 }
        val tcpa = fits.random(random)
        val dir = Math.toRadians(random.nextInt(0, 360).toDouble())   // direction of relative motion
        val ux = sin(dir)
        val uy = cos(dir)
        // The CPA point sits square off the DRM line, on one side or the other.
        val side = if (random.nextBoolean()) 1 else -1
        val px = -uy * cpa * side
        val py = ux * cpa * side
        val toM = relSpeed * tcpa / 60.0
        val m = PlotPoint(px - ux * toM, py - uy * toM)
        val step = relSpeed * 0.1
        val r = PlotPoint(m.x - ux * step, m.y - uy * step)
        val ask = PlotAsk.entries.random(random)
        val (answer, gap) = when (ask) {
            PlotAsk.CPA -> cpa to 0.5
            PlotAsk.TCPA -> tcpa.toDouble() to 6.0
            PlotAsk.REL_SPEED -> relSpeed.toDouble() to 4.0
        }
        // Where the answer sits among the four, never letting a choice go below zero.
        val offset = minOf(random.nextInt(0, 4), (answer / gap + 1e-9).toInt())
        val choices = (0 until 4).map { answer + (it - offset) * gap }
        return RadarPlot(r, m, PlotPoint(px, py), cpa, tcpa, relSpeed, ask, choices)
    }
}
