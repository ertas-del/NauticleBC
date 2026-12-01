package ca.nauticlebc.app.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TicketSectionsTest {
    private fun lesson(id: String, module: String, order: Int = 50) = Lesson(
        id = id, title = id, module = module, tickets = listOf("med-dvs"), order = order, summary = "",
        objectives = emptyList(), estimatedMinutes = 5, sourceIds = emptyList(), reviewStatus = "needs_expert_review", body = "",
    )

    @Test
    fun medLessonsMoveIntoCourseTopicsInTeachingOrder() {
        val lessons = listOf(
            lesson("seamanship.fire-response", "seamanship", 200),
            lesson("machinery.safety.fire-hazards-and-storage", "machinery", 10),
            lesson("med-dvs.helicopter-rescue", "med-dvs", 30),
            lesson("seamanship.something-new", "seamanship", 99),
        )
        val out = TicketSections.regroup("med-dvs", lessons).associateBy { it.id }
        assertEquals("med-dvs.fire", out.getValue("seamanship.fire-response").module)
        assertEquals(30, out.getValue("seamanship.fire-response").order)
        assertEquals(10, out.getValue("machinery.safety.fire-hazards-and-storage").order)
        assertEquals("med-dvs.rescue", out.getValue("med-dvs.helicopter-rescue").module)
        // a lesson the map does not list keeps its own module
        assertEquals("seamanship", out.getValue("seamanship.something-new").module)
    }

    @Test
    fun otherTicketsAreUntouched() {
        val lessons = listOf(lesson("seamanship.fire-response", "seamanship"))
        assertEquals(lessons, TicketSections.regroup("master-limited-60gt", lessons))
    }

    @Test
    fun everyMappedLessonIsListedOnce() {
        val ids = TicketSections.sections.getValue("med-dvs").flatMap { it.second }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.size == 19)
    }
}
