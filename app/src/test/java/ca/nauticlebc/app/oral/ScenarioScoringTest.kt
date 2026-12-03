package ca.nauticlebc.app.oral

import ca.nauticlebc.app.content.ExpectedPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioScoringTest {
    private val alarm = ExpectedPoint("Sound the general alarm", required = true, keywords = listOf("alarm"))
    private val mcts = ExpectedPoint("Call MCTS", required = true, keywords = listOf("mcts", "coast guard radio"))
    private val log = ExpectedPoint("Record it in the log", required = false, keywords = listOf("log"))
    private val talk = ExpectedPoint("Reassure the crew", required = false)

    @Test
    fun matchesWordStartsCaseAndPunctuationFree() {
        assertTrue(ScenarioScoring.heard(alarm, "First I'd sound the ALARM!"))
        assertTrue(ScenarioScoring.heard(alarm, "general alarms ring"))
        assertTrue(ScenarioScoring.heard(mcts, "call Coast-Guard radio on 16"))
        assertTrue(ScenarioScoring.heard(log, "write it in the logbook"))
    }

    @Test
    fun doesNotMatchInsideOtherWords() {
        assertFalse(ScenarioScoring.heard(log, "the catalogue of gear"))
        assertFalse(ScenarioScoring.heard(alarm, ""))
    }

    @Test
    fun pointWithoutKeywordsIsNeverAutoMarked() {
        assertFalse(ScenarioScoring.heard(talk, "reassure the crew"))
    }

    @Test
    fun resultNeedsEveryRequiredPointAndSeventyPercent() {
        val points = listOf(alarm, mcts, log, talk)
        val partial = ScenarioScoring.result(points, setOf(0, 2, 3))
        assertEquals(listOf(1), partial.requiredMissed)
        assertFalse(partial.pass)
        val good = ScenarioScoring.result(points, setOf(0, 1, 2))
        assertEquals(75, good.percent)
        assertTrue(good.pass)
        val thin = ScenarioScoring.result(points, setOf(0, 1))
        assertFalse(thin.pass)
    }

    @Test
    fun autoMarksCollectsHeardPoints() {
        val points = listOf(alarm, mcts, log, talk)
        assertEquals(setOf(0, 2), ScenarioScoring.autoMarks(points, "Alarm first, then log it"))
    }
}
