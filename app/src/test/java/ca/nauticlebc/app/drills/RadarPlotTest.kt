package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

class RadarPlotTest {
    @Test
    fun answersMatchTheGeometry() {
        repeat(500) { n ->
            val p = RadarPlots.next(Random(n))
            val dx = p.m.x - p.r.x
            val dy = p.m.y - p.r.y
            val step = hypot(dx, dy)
            // Relative speed: R to M in six minutes, times ten.
            assertEquals(p.relSpeed.toDouble(), step * 10, 1e-6)
            // CPA: distance from the centre to the line through R and M.
            val cpa = abs(p.r.x * dy - p.r.y * dx) / step
            assertEquals(p.cpa, cpa, 1e-6)
            // TCPA: M to the CPA point at relative speed.
            val toCpa = hypot(p.cpaPoint.x - p.m.x, p.cpaPoint.y - p.m.y)
            assertEquals(p.tcpaMinutes.toDouble(), toCpa / p.relSpeed * 60, 1e-6)
            // The target is closing: M is nearer the CPA point than R is.
            assertTrue(hypot(p.cpaPoint.x - p.r.x, p.cpaPoint.y - p.r.y) > toCpa)
            assertTrue(p.r.range <= 6.0)
        }
    }

    @Test
    fun fourDistinctChoicesWithTheAnswer() {
        repeat(500) { n ->
            val p = RadarPlots.next(Random(n))
            assertEquals(4, p.choices.toSet().size)
            assertTrue(p.answer in p.choices)
            assertTrue(p.choices.all { it >= 0.0 })
        }
    }
}
