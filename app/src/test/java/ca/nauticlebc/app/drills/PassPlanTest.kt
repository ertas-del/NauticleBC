package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PassPlanTest {
    @Test
    fun departureIsSlackCorrectedLessMarginLessTravel() {
        repeat(500) { n ->
            val p = PassPlans.next(Random(n))
            val expected = p.slackPst + (if (p.daylight) 60 else 0) - p.marginMinutes - p.travelMinutes
            assertEquals(expected, p.answer)
            // Distance, speed and time agree.
            assertEquals(p.distanceTenths / 10.0 / p.speed * 60, p.travelMinutes.toDouble(), 1e-9)
            assertEquals(4, p.choices.toSet().size)
            assertTrue(p.answer in p.choices)
        }
    }

    @Test
    fun clockFormat() {
        assertEquals("09:05", PassPlans.clock(545))
        assertEquals("23:30", PassPlans.clock(-30))
    }
}
