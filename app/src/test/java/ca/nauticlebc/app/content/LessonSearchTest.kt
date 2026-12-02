package ca.nauticlebc.app.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonSearchTest {
    private val tow = testLesson("tow", title = "Towing lights", body = "A tug shows a ==yellow towing light== above the sternlight.")
    private val loll = testLesson("loll", title = "Free surface and loll", keyFacts = listOf("An angle of loll is caused by negative GM."), body = "Loll is not list.")
    private val anchor = testLesson("anchor", title = "Anchoring", body = "Scope is 5 to 7 times the depth. A towing vessel may anchor too.")

    @Test
    fun everyWordMustMatch() {
        val hits = LessonSearch.search(listOf(tow, loll, anchor), "towing light")
        assertEquals(listOf("tow"), hits.map { it.lesson.id })
    }

    @Test
    fun titleOutranksBody() {
        val hits = LessonSearch.search(listOf(anchor, tow), "towing")
        assertEquals("tow", hits.first().lesson.id)
        assertEquals(2, hits.size)
    }

    @Test
    fun snippetIsPlainText() {
        val hit = LessonSearch.search(listOf(tow), "yellow").single()
        assertFalse(hit.snippet.contains("=="))
        assertTrue(hit.snippet.contains("yellow towing light"))
    }

    @Test
    fun examFactsAreSearched() {
        val hit = LessonSearch.search(listOf(loll, anchor), "negative gm").single()
        assertEquals("loll", hit.lesson.id)
        assertTrue(hit.snippet.startsWith("An angle of loll"))
    }

    @Test
    fun shortOrEmptyQueriesFindNothing() {
        assertTrue(LessonSearch.search(listOf(tow), "").isEmpty())
        assertTrue(LessonSearch.search(listOf(tow), "a ,").isEmpty())
    }
}
