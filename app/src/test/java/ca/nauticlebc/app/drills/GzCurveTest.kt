package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GzCurveTest {
    private val r = GzCurve.compute(GzCurve.EXAMPLE_KN, GzCurve.EXAMPLE_KG, GzCurve.EXAMPLE_GM)!!

    @Test
    fun gzValuesMatchTheLessonTable() {
        val gz = r.points.associate { it.heel to it.gz }
        assertEquals(0.202, gz.getValue(10.0), 0.001)
        assertEquals(0.298, gz.getValue(15.0), 0.001)
        assertEquals(0.381, gz.getValue(20.0), 0.001)
        assertEquals(0.495, gz.getValue(30.0), 0.001)
        assertEquals(0.480, gz.getValue(40.0), 0.001)
        assertEquals(0.329, gz.getValue(50.0), 0.001)
        assertEquals(0.096, gz.getValue(60.0), 0.001)
    }

    @Test
    fun areasMatchWorkedExampleTwo() {
        assertEquals(0.147, r.area030, 0.001)
        assertEquals(0.234, r.area040, 0.001)
        assertEquals(0.087, r.area3040, 0.001)
    }

    @Test
    fun maximumAndRangeMatchTheLesson() {
        assertEquals(0.50, r.maxGz, 0.01)
        assertEquals(33.0, r.maxAngle, 1.0)
        assertNull(r.vanishingAngle)
        assertTrue(GzCurve.allPass(r))
    }

    @Test
    fun simpsonOnAStraightLineIsExact() {
        // y = x over 0..2 rad: area 2.
        assertEquals(2.0, GzCurve.simpson(1.0, listOf(0.0, 1.0, 2.0)), 1e-12)
    }

    @Test
    fun highKgFailsAndFindsVanishingAngle() {
        val bad = GzCurve.compute(GzCurve.EXAMPLE_KN, 4.0, 0.10)!!
        assertFalse(GzCurve.allPass(bad))
        assertEquals(false, bad.criteria.first { it.kind == Criterion.Kind.GM }.pass)
        // GZ at 50 = 2.88 - 4 sin 50 = -0.184, at 40 = 2.62 - 4 sin 40 = 0.049
        assertEquals(42.1, bad.vanishingAngle!!, 0.2)
    }

    @Test
    fun downfloodingCutsTheAreas() {
        val cut = GzCurve.compute(GzCurve.EXAMPLE_KN, GzCurve.EXAMPLE_KG, GzCurve.EXAMPLE_GM, downflooding = 35.0)!!
        assertEquals(35.0, cut.areaLimit, 1e-9)
        assertTrue(cut.area040 < r.area040)
        assertTrue(cut.area040 > r.area030)
    }

    @Test
    fun missingAnglesGiveNothing() {
        assertNull(GzCurve.compute(GzCurve.EXAMPLE_KN - 15.0, 3.33))
    }
}
