package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EncountersTest {
    private fun j(own: Craft, other: Craft, bearing: Double, heading: Double) =
        EncounterDrills.judge(own, other, bearing, heading)?.first

    @Test
    fun crossingFromStarboardGivesWay() {
        assertEquals(EncounterVerdict.GIVE_WAY_CROSSING, j(Craft.POWER, Craft.POWER, 45.0, 270.0))
    }

    @Test
    fun crossingFromPortStandsOn() {
        assertEquals(EncounterVerdict.STAND_ON, j(Craft.POWER, Craft.POWER, 315.0, 90.0))
    }

    @Test
    fun headOn() {
        assertEquals(EncounterVerdict.HEAD_ON, j(Craft.POWER, Craft.POWER, 2.0, 181.0))
        assertNull(j(Craft.POWER, Craft.POWER, 12.0, 195.0))
    }

    @Test
    fun overtakingBeatsRule18() {
        // You come up astern of a sailing vessel: Rule 13, not Rule 18.
        assertEquals(EncounterVerdict.OVERTAKING, j(Craft.POWER, Craft.SAILING, 5.0, 0.0))
        // A power vessel overtakes you while you fish: she keeps clear.
        assertEquals(EncounterVerdict.STAND_ON, j(Craft.FISHING, Craft.POWER, 180.0, 0.0))
    }

    @Test
    fun rule18() {
        assertEquals(EncounterVerdict.KEEP_CLEAR_RULE18, j(Craft.POWER, Craft.FISHING, 315.0, 90.0))
        assertEquals(EncounterVerdict.STAND_ON, j(Craft.FISHING, Craft.SAILING, 45.0, 270.0))
        assertEquals(EncounterVerdict.KEEP_CLEAR_RULE18, j(Craft.FISHING, Craft.NUC, 45.0, 270.0))
    }

    @Test
    fun nearTheSternlightEdgeIsNotAsked() {
        assertNull(j(Craft.POWER, Craft.POWER, 110.0, 330.0))
    }

    @Test
    fun geometryIsACollisionCourse() {
        val (bearing, range) = EncounterDrills.geometry(270.0, 10.0, 10.0, 30.0)
        assertEquals(45.0, bearing, 1e-6)
        assertEquals(Math.sqrt(50.0), range, 1e-6)
    }

    @Test
    fun everyVerdictComesUpAndAgreesWithTheRules() {
        val seen = mutableSetOf<EncounterVerdict>()
        repeat(300) { n ->
            val e = EncounterDrills.next(Random(n))
            assertEquals(e.verdict, j(e.own, e.other, e.bearing.toDouble(), e.heading.toDouble()))
            assertTrue(e.range in 1.0..6.0)
            seen += e.verdict
        }
        assertEquals(EncounterVerdict.entries.toSet(), seen)
    }
}
