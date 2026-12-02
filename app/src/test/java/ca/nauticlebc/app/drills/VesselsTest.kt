package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VesselsTest {
    @Test
    fun everyStatusCanBeAsked() {
        for (v in VesselLights.entries) assertTrue(v.name, VesselDrills.clearAspects(v).isNotEmpty())
    }

    @Test
    fun headOnShowsGreenLeftRedRight() {
        val seen = VesselLights.POWER.seenFrom(Aspect.AHEAD)
        val green = seen.single { it.colour == NavLightColour.GREEN }
        val red = seen.single { it.colour == NavLightColour.RED }
        assertTrue(green.across < 0f)
        assertTrue(red.across > 0f)
    }

    @Test
    fun fromAsternOnlyTheSternAndAllRoundLightsShow() {
        val seen = VesselLights.TOWING.seenFrom(Aspect.ASTERN)
        assertEquals(setOf(NavLightColour.WHITE, NavLightColour.YELLOW), seen.map { it.colour }.toSet())
        assertEquals(2, seen.size)
        assertFalse(VesselLights.POWER.seenFrom(Aspect.ASTERN).any { it.colour != NavLightColour.WHITE })
    }

    @Test
    fun starboardSideShowsGreenNotRed() {
        val seen = VesselLights.SAILING.seenFrom(Aspect.STARBOARD).map { it.colour }
        assertTrue(NavLightColour.GREEN in seen)
        assertFalse(NavLightColour.RED in seen)
    }

    @Test
    fun aRoundNeverAsksAnAmbiguousView() {
        repeat(300) { n ->
            val r = VesselDrills.lightsRound(Random(n))
            val sig = r.choices.answer.signature(r.aspect)
            for (o in r.choices.options) if (o != r.choices.answer) assertTrue(o.signature(r.aspect) != sig)
            assertEquals(4, r.choices.options.toSet().size)
        }
    }

    @Test
    fun dayShapesAreDistinct() {
        val shapes = VesselShapes.entries.map { it.shapes }
        assertEquals(shapes.size, shapes.toSet().size)
        assertEquals(listOf(Shape.CONE_DOWN, Shape.CONE_UP), VesselShapes.FISHING.shapes)
    }
}
