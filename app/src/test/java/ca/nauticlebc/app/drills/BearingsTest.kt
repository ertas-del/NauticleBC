package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BearingsTest {
    private fun obs(vararg p: Pair<Int, Double>) = p.mapIndexed { i, (b, r) -> Observation(i * 3, b, r) }

    @Test
    fun steadyAndClosingIsRisk() {
        assertEquals(BearingVerdict.RISK, BearingDrills.classify(0, obs(45 to 3.0, 45 to 2.5, 45 to 2.0)))
    }

    @Test
    fun starboardBowBearingRisingPassesAstern() {
        assertEquals(BearingVerdict.PASS_ASTERN, BearingDrills.classify(0, obs(45 to 3.0, 49 to 2.6, 54 to 2.2)))
        assertEquals(BearingVerdict.PASS_AHEAD, BearingDrills.classify(0, obs(45 to 3.0, 41 to 2.6, 36 to 2.2)))
    }

    @Test
    fun portBowBearingFallingPassesAstern() {
        assertEquals(BearingVerdict.PASS_ASTERN, BearingDrills.classify(0, obs(315 to 3.0, 311 to 2.6, 306 to 2.2)))
        assertEquals(BearingVerdict.PASS_AHEAD, BearingDrills.classify(0, obs(315 to 3.0, 319 to 2.6, 324 to 2.2)))
    }

    @Test
    fun wrapsThroughNorth() {
        // Heading 300, bearing 358 is 58 degrees on the starboard bow; a rising bearing moves aft.
        assertEquals(BearingVerdict.PASS_ASTERN, BearingDrills.classify(300, obs(358 to 3.0, 2 to 2.6, 6 to 2.2)))
        assertEquals(4.0, BearingDrills.change(358.0, 2.0), 1e-9)
    }

    @Test
    fun borderlineIsNeverAsked() {
        assertNull(BearingDrills.classify(0, obs(45 to 3.0, 46 to 2.6, 47 to 2.2)))
    }

    @Test
    fun openingRange() {
        assertEquals(BearingVerdict.OPENING, BearingDrills.classify(0, obs(45 to 2.0, 47 to 2.2, 50 to 2.4)))
    }

    @Test
    fun generatedProblemsAgreeWithTheirOwnNumbers() {
        val seen = mutableSetOf<BearingVerdict>()
        repeat(200) { n ->
            val p = BearingDrills.problem(Random(n))
            assertEquals(p.verdict, BearingDrills.classify(p.heading, p.seen))
            assertTrue(p.seen.last().range >= 1.0)
            seen += p.verdict
        }
        assertEquals(BearingVerdict.entries.toSet(), seen)
    }
}
