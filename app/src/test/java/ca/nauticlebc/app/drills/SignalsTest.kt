package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SignalsTest {
    @Test
    fun everyFlagButRIsThere() {
        val letters = SignalFlag.entries.map { it.letter }.toSet()
        assertEquals(('A'..'Z').toSet() - 'R', letters)
    }

    @Test
    fun periodsMatchTheirLabels() {
        val expected = mapOf(
            LightRhythm.FLASH_5 to 5.0, LightRhythm.FLASH_RED_4 to 4.0, LightRhythm.FLASH_GREEN_4 to 4.0,
            LightRhythm.GROUP_2 to 10.0, LightRhythm.COMPOSITE to 10.0, LightRhythm.LONG_FLASH to 10.0,
            LightRhythm.OCCULTING to 4.0, LightRhythm.ISOPHASE to 4.0, LightRhythm.QUICK to 1.0,
            LightRhythm.VERY_QUICK to 0.5, LightRhythm.EAST to 10.0, LightRhythm.SOUTH to 15.0,
            LightRhythm.WEST to 15.0, LightRhythm.MORSE_A to 8.0,
        )
        for ((rhythm, period) in expected) assertEquals(rhythm.name, period, rhythm.periodSeconds, 1e-9)
    }

    @Test
    fun rhythmsFollowTheirDefinitions() {
        fun lit(r: LightRhythm) = r.steps.filter { it.on }.sumOf { it.seconds }
        fun dark(r: LightRhythm) = r.steps.filterNot { it.on }.sumOf { it.seconds }
        assertTrue(lit(LightRhythm.FLASH_5) < dark(LightRhythm.FLASH_5))
        assertTrue(lit(LightRhythm.OCCULTING) > dark(LightRhythm.OCCULTING))
        assertEquals(lit(LightRhythm.ISOPHASE), dark(LightRhythm.ISOPHASE), 1e-9)
        assertTrue(LightRhythm.LONG_FLASH.steps.first().seconds >= 2.0)
        assertTrue(LightRhythm.FIXED.steady)
        assertEquals(3, LightRhythm.EAST.steps.count { it.on })
        assertEquals(7, LightRhythm.SOUTH.steps.count { it.on })
        assertEquals(9, LightRhythm.WEST.steps.count { it.on })
    }

    @Test
    fun nothingFlashesFasterThanTwiceASecond() {
        for (r in LightRhythm.entries) for (s in r.steps) assertTrue(r.name, s.seconds >= 0.25)
    }

    @Test
    fun roundsHaveFourDistinctOptionsIncludingTheAnswer() {
        repeat(100) { n ->
            val f = SignalDrills.flagRound(Random(n))
            assertEquals(4, f.options.toSet().size)
            assertTrue(f.answer in f.options)
            val l = SignalDrills.lightRound(Random(n))
            assertEquals(4, l.options.toSet().size)
            assertTrue(l.answer in l.options)
        }
    }

    @Test
    fun redAndGreenLightsAreAskedAgainstEachOther() {
        repeat(200) { n ->
            val l = SignalDrills.lightRound(Random(n))
            if (l.answer.colour != LightColour.WHITE) {
                assertTrue(l.options.count { it.colour != LightColour.WHITE } == 2)
            }
        }
    }

    @Test
    fun maydayOnlyTakesTheNextPart() {
        var b = MaydayBuild()
        b = b.tap(MaydayPart.POSITION)
        assertEquals(1, b.slips)
        assertTrue(b.placed.isEmpty())
        for (p in MaydayPart.entries) b = b.tap(p)
        assertTrue(b.done)
        assertEquals(1, b.slips)
        assertEquals(MaydayPart.entries, b.placed)
        assertFalse(MaydayBuild().done)
    }

    @Test
    fun soundPatternsAreUniqueWithinASetting() {
        for (setting in SoundSetting.entries) {
            val patterns = SoundSignal.entries.filter { it.setting == setting }.map { it.blasts }
            assertEquals(patterns.size, patterns.toSet().size)
        }
    }

    @Test
    fun soundRoundsStayInOneSetting() {
        repeat(100) { n ->
            val r = SoundDrills.round(Random(n))
            assertEquals(4, r.options.toSet().size)
            assertTrue(r.options.all { it.setting == r.answer.setting })
        }
    }

    @Test
    fun whistleLengthMatchesTheBlasts() {
        val blasts = listOf(Blast.PROLONGED, Blast.SHORT)
        val expected = blasts.sumOf { it.seconds + it.gapAfter } * Whistle.SAMPLE_RATE
        assertEquals(expected.toInt(), Whistle.samples(blasts).size)
        assertTrue(Blast.PROLONGED.seconds in 4.0..6.0)
        assertEquals(1.0, Blast.SHORT.seconds, 1e-9)
    }
}
