package ca.nauticlebc.app.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LightPilotageTest {
    @Test fun twoSectors() {
        val s = LightPilotage.sectors("Year round. Operates 24 h. R 195°-332°; W 332°-195°. Floodlit below balcony.")
        assertEquals(listOf(LightSector("R", 195.0, 332.0), LightSector("W", 332.0, 195.0)), s)
        assertEquals(137.0, s[0].sweep, 1e-9)
        assertEquals(223.0, s[1].sweep, 1e-9)
    }

    @Test fun minutesAndWrap() {
        val s = LightPilotage.sectors("Year round. R 016°30'-055°30'; W 055°30'-111°; W 216°-016°30'. Radar reflector.")
        assertEquals(3, s.size)
        assertEquals(16.5, s[0].from, 1e-9)
        assertEquals(55.5, s[0].to, 1e-9)
        assertEquals(160.5, s[2].sweep, 1e-9)
    }

    @Test fun secondaryLightSector() {
        val s = LightPilotage.sectors("Flash 0.15 s; eclipse 14.85 s. Secondary light: F R. R 156°-211°30'")
        assertEquals(listOf(LightSector("R", 156.0, 211.5)), s)
    }

    @Test fun noSectorsInPlainRemarks() {
        assertEquals(emptyList<LightSector>(), LightPilotage.sectors("Year round. Flash 0.5 s; eclipse 3.5 s."))
    }

    @Test fun visibleAndObscured() {
        assertEquals(listOf(LightArc(true, 292.5, 115.0)), LightPilotage.arcs("Flash 0.3 s; eclipse 4.7 s. Visible 292°30'-115°."))
        assertEquals(listOf(LightArc(false, 73.0, 87.0)), LightPilotage.arcs("Obscured 073°-087° by Lone Island."))
    }

    @Test fun rangeFromLocation() {
        assertEquals(RangeLine(49.0 + 38.0 / 60.0, 100.9), LightPilotage.range("049°38' 100.9 m from front."))
        assertEquals(RangeLine(196.0 + 7.0 / 60.0, 445.2), LightPilotage.range("196°07' 445.2 m from front."))
        assertNull(LightPilotage.range("On point."))
    }
}
