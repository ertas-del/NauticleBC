package ca.nauticlebc.app.quiz

import ca.nauticlebc.app.content.testQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionOrderTest {
    private val q = testQuestion("q1", correctIndex = 2, optionCount = 4)

    @Test
    fun keepsTheRightAnswerRight() {
        for (round in 1..200) {
            val s = OptionOrder.shuffle(q, round)
            assertEquals(q.options.toSet(), s.options.toSet())
            assertEquals(q.options[q.correctIndex], s.options[s.correctIndex])
        }
    }

    @Test
    fun sameRoundSameOrder() {
        assertEquals(OptionOrder.shuffle(q, 7), OptionOrder.shuffle(q, 7))
    }

    @Test
    fun rightAnswerMovesAround() {
        val places = (1..200).map { OptionOrder.shuffle(q, it).correctIndex }.toSet()
        assertEquals(setOf(0, 1, 2, 3), places)
    }

    @Test
    fun optionsThatPointAtOthersStayPut() {
        val combo = q.copy(options = listOf("Red", "Green", "A and B", "None of the above"))
        assertTrue(OptionOrder.isLocked(combo))
        assertEquals(combo, OptionOrder.shuffle(combo, 5))
        val all = q.copy(options = listOf("Red", "Green", "White", "All of the above"))
        assertTrue(OptionOrder.isLocked(all))
    }

    @Test
    fun numberListsStayInOrder() {
        val nums = q.copy(options = listOf("5 m", "10 m", "15 m", "20 m"))
        assertTrue(OptionOrder.isLocked(nums))
        assertEquals(nums, OptionOrder.shuffle(nums, 9))
    }

    @Test
    fun plainWordsAreNotLocked() {
        val words = q.copy(options = listOf("Both alter to starboard", "Neither", "Port", "Starboard"))
        assertFalse(OptionOrder.isLocked(words))
        assertNotEquals((1..50).map { OptionOrder.shuffle(words, it).options }.distinct().size, 1)
    }
}
