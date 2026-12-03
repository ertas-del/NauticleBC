package ca.nauticlebc.app.drills

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrimCalcTest {
    private val h = TrimHydro(TrimCalc.EX_LBP, TrimCalc.EX_TPC, TrimCalc.EX_MCTC, TrimCalc.EX_LCF)

    @Test
    fun workedExampleOneMatchesTheLesson() {
        val r = TrimCalc.compute(TrimCalc.EX_FWD, TrimCalc.EX_AFT, h, TrimCalc.example)!!
        assertEquals(6.3, r.sinkageCm, 0.05)
        assertEquals(103.7, r.trimmingMoment, 0.05)
        assertEquals(24.5, r.changeOfTrimCm, 0.05)
        assertEquals(2.49, r.newForward, 0.005)
        assertEquals(2.55, r.newAft, 0.005)
        assertEquals(0.06, r.newTrimByStern, 0.006)
    }

    @Test
    fun shiftHasNoSinkage() {
        // 6 t moved 7.1 m aft: off at 20.0 m, on at 12.9 m.
        val r = TrimCalc.compute(2.0, 2.0, h, listOf(TrimWeight("off", -6.0, 20.0), TrimWeight("on", 6.0, 12.9)))!!
        assertEquals(0.0, r.sinkageCm, 1e-9)
        assertEquals(-10.07, r.changeOfTrimCm, 0.01)
        assertEquals(0.1007, r.newTrimByStern, 0.0005)
    }

    @Test
    fun weightAtTheLcfOnlySinks() {
        val r = TrimCalc.compute(2.0, 2.4, h, listOf(TrimWeight("x", 19.1, TrimCalc.EX_LCF)))!!
        assertEquals(0.0, r.changeOfTrimCm, 1e-9)
        assertEquals(2.10, r.newForward, 1e-9)
        assertEquals(2.50, r.newAft, 1e-9)
    }

    @Test
    fun shiftDistanceMatchesExampleTwo() {
        assertEquals(-7.05, TrimCalc.shiftFor(6.0, -10.0, 4.23)!!, 0.01)
    }

    @Test
    fun badHydrostaticsGiveNothing() {
        assertNull(TrimCalc.compute(2.0, 2.0, h.copy(lcfFromAp = 30.0), TrimCalc.example))
        assertNull(TrimCalc.compute(2.0, 2.0, h.copy(mctc = 0.0), TrimCalc.example))
        assertNull(TrimCalc.compute(2.0, 2.0, h, emptyList()))
    }
}
