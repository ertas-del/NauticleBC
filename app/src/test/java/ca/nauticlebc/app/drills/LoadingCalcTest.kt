package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoadingCalcTest {
    @Test
    fun trainingVesselMatchesTheLesson() {
        val r = LoadingCalc.compute(LoadingCalc.example, LoadingCalc.EXAMPLE_KM)!!
        assertEquals(310.0, r.displacement, 1e-9)
        assertEquals(1012.6, r.verticalMoments, 1e-6)
        assertEquals(3.27, r.kgSolid, 0.005)
        assertEquals(20.3, r.freeSurfaceMoments, 1e-9)
        assertEquals(0.07, r.freeSurfaceCorrection, 0.005)
        assertEquals(3.33, r.kgFluid, 0.005)
        assertEquals(0.77, r.gm!!, 0.005)
        assertEquals(0.0, r.listDegrees!!, 1e-9)
    }

    @Test
    fun listFromTransverseMomentMatchesTheListLesson() {
        // 313 t, net 34 t-m to starboard, GM 0.71 m: about 8.7 degrees.
        val items = listOf(
            LoadItem("Ship", 310.0, 3.33),
            LoadItem("Deck gear", 8.0, 4.20, tcg = 3.0),
            LoadItem("Discharged", -5.0, 1.50, tcg = -2.0),
        )
        val r = LoadingCalc.compute(items, 4.09)!!
        assertEquals(313.0, r.displacement, 1e-9)
        assertEquals(34.0, r.transverseMoment, 1e-9)
        assertEquals(0.71, r.gm!!, 0.01)
        assertEquals(8.7, r.listDegrees!!, 0.15)
    }

    @Test
    fun rectangularTankFsm() {
        assertEquals(18.13, LoadingCalc.rectangularFsm(4.0, 4.0, 0.85), 0.01)
    }

    @Test
    fun emptyOrNegativeGmGivesNoList() {
        assertNull(LoadingCalc.compute(emptyList(), 4.0))
        val r = LoadingCalc.compute(listOf(LoadItem("x", 100.0, 5.0)), 4.0)!!
        assertNull(r.listDegrees)
    }
}
