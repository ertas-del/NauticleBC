package ca.nauticlebc.app.account

import org.junit.Assert.assertEquals
import org.junit.Test

class TestersTest {
    @Test
    fun cleanTrimsAndSquashesSpaces() {
        assertEquals("Deckhand Dave", Testers.clean("  Deckhand    Dave \n"))
    }

    @Test
    fun cleanCapsAtThirtyAndLeavesNoTrailingSpace() {
        val long = "A".repeat(29) + " BCDEF"
        val cleaned = Testers.clean(long)
        assertEquals("A".repeat(29), cleaned)
        assertEquals(true, Testers.clean("x".repeat(50)).length <= 30)
    }

    @Test
    fun blankStaysBlank() {
        assertEquals("", Testers.clean("   "))
    }
}
