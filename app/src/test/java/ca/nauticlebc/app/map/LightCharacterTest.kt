package ca.nauticlebc.app.map

import ca.nauticlebc.app.map.LightCharacter.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LightCharacterTest {
    private fun total(c: LightCharacter) = c.timeline().sumOf { it.seconds }
    private fun flashes(c: LightCharacter) = c.timeline().count { it.colour != null }

    @Test
    fun groupFlashing() {
        val c = LightCharacter.parse("Fl(2) R 6s")
        assertEquals(Kind.FLASHING, c.kind)
        assertEquals(listOf(2), c.groups)
        assertEquals(listOf("R"), c.colours)
        assertEquals(6.0, c.period!!, 1e-9)
        assertEquals(2, flashes(c))
        assertEquals(6.0, total(c), 1e-9)
    }

    @Test
    fun compositeGroupAndCardinals() {
        assertEquals(listOf(2, 1), LightCharacter.parse("Fl(2+1) G 10s").groups)
        assertEquals(3, flashes(LightCharacter.parse("Fl(2+1) G 10s")))
        val south = LightCharacter.parse("Q(6)+LFl W 15s")
        assertEquals(Kind.QUICK, south.kind)
        assertTrue(south.plusLongFlash)
        assertEquals(7, flashes(south))
        assertEquals(15.0, total(south), 1e-9)
        assertEquals(Kind.VERY_QUICK, LightCharacter.parse("VQ(3) W 5s").kind)
    }

    @Test
    fun isophaseOccultingMorseFixedAlternating() {
        val iso = LightCharacter.parse("Iso W 4s")
        assertEquals(listOf(2.0, 2.0), iso.timeline().map { it.seconds })
        val oc = LightCharacter.parse("Oc W 5s")
        assertEquals(Kind.OCCULTING, oc.kind)
        assertEquals(5.0, total(oc), 1e-9)
        assertTrue(oc.timeline().filter { it.colour != null }.sumOf { it.seconds } > 2.5)
        val mo = LightCharacter.parse("Mo(A) W 6s")
        assertEquals("A", mo.morse)
        assertEquals(2, flashes(mo))
        assertEquals(6.0, total(mo), 1e-9)
        assertEquals(Kind.FIXED, LightCharacter.parse("F R").kind)
        val al = LightCharacter.parse("Al WR 4s")
        assertEquals(Kind.ALTERNATING, al.kind)
        assertEquals(listOf("W", "R"), al.colours)
    }

    @Test
    fun exactTimingFromRemarks() {
        val c = LightCharacter.parse("Fl(3) G 12s")
        val t = c.exactTimeline("Year round. Flash 0.5 s; eclipse 2 s; flash 0.5 s; eclipse 2 s; flash 0.5 s; eclipse 6.5 s.")!!
        assertEquals(6, t.size)
        assertEquals(12.0, t.sumOf { it.seconds }, 1e-9)
        assertEquals("G", t[0].colour)
        assertEquals(null, t[1].colour)
        assertEquals(null, c.exactTimeline("Year round. Radar reflector."))
    }
}
