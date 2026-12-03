package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ForecastsTest {
    @Test
    fun warningBands() {
        val a = ForecastArea.JOHNSTONE
        assertEquals(WarningKind.NONE, ForecastDrills.warningFor(19, a, true))
        assertEquals(WarningKind.STRONG, ForecastDrills.warningFor(20, a, true))
        assertEquals(WarningKind.STRONG, ForecastDrills.warningFor(33, a, true))
        assertEquals(WarningKind.GALE, ForecastDrills.warningFor(34, a, true))
        assertEquals(WarningKind.GALE, ForecastDrills.warningFor(47, a, false))
        assertEquals(WarningKind.STORM, ForecastDrills.warningFor(48, ForecastArea.HECATE, false))
    }

    @Test
    fun strongWindOnlyInSeasonAndInsideWaters() {
        assertEquals(WarningKind.NONE, ForecastDrills.warningFor(25, ForecastArea.JOHNSTONE, false))
        assertEquals(WarningKind.NONE, ForecastDrills.warningFor(25, ForecastArea.HECATE, true))
        assertTrue(ForecastDrills.inSeason(3, 20))
        assertFalse(ForecastDrills.inSeason(3, 19))
        assertTrue(ForecastDrills.inSeason(11, 11))
        assertFalse(ForecastDrills.inSeason(11, 12))
        assertFalse(ForecastDrills.inSeason(1, 15))
    }

    @Test
    fun unchangedWindPersists() {
        val start = ForecastWind(WindDir.NW, 15, 25)
        val later = ForecastWind(WindDir.NW, 35, 35)
        val changes = listOf(WindChange(TimeTerm.AFTERNOON, later))
        assertEquals(start, ForecastDrills.windAt(start, changes, 9))
        assertEquals(later, ForecastDrills.windAt(start, changes, 14))
        assertEquals(later, ForecastDrills.windAt(start, changes, 27))
    }

    @Test
    fun generatedForecastsAreConsistent() {
        repeat(500) { n ->
            val p = ForecastDrills.next(Random(n))
            val strongest = (listOf(p.start) + p.changes.map { it.wind }).maxOf { it.strongest }
            assertTrue(strongest < 64)
            assertEquals(ForecastDrills.warningFor(strongest, p.area, p.inSeason), p.warning)
            assertEquals(p.changes.sortedBy { it.term.startHour }, p.changes)
            assertEquals(4, p.windOptions.toSet().size)
            assertTrue(p.windAnswer in p.windOptions)
        }
    }
}
