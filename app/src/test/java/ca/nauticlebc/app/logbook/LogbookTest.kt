package ca.nauticlebc.app.logbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogbookTest {
    private val today = LocalDate.of(2026, 7, 1)

    private fun e(id: String, kind: LogKind, date: String, title: String = "", hours: Double? = null, dueDate: String = "", dueHours: Double? = null, updated: Long = 1, deleted: Boolean = false) =
        LogEntry(id = id, kind = kind, date = date, title = title, engineHours = hours, system = if (kind == LogKind.MAINTENANCE) LogSystem.MAIN_ENGINE else null,
            nextDueDate = dueDate, nextDueHours = dueHours, updatedAt = updated, deleted = deleted)

    @Test
    fun dueByDateAndByHours() {
        val log = listOf(
            e("a", LogKind.MAINTENANCE, "2026-05-01", "Oil change", hours = 1200.0, dueHours = 1250.0),
            e("b", LogKind.SAFETY_CHECK, "2026-01-10", "Flares", dueDate = "2026-06-20"),
            e("c", LogKind.SAFETY_CHECK, "2026-01-10", "Liferaft", dueDate = "2027-01-10"),
            e("d", LogKind.FUEL, "2026-06-28", hours = 1240.0),
        )
        val due = Logbook.due(log, today)
        assertEquals(listOf("b", "a"), due.map { it.entry.id })      // overdue first
        assertTrue(due.first().overdue)
        assertEquals(10.0, due[1].hoursLeft!!, 1e-9)                 // 1250 - latest 1240
    }

    @Test
    fun loggingTheJobAgainClearsTheOldReminder() {
        val log = listOf(
            e("old", LogKind.MAINTENANCE, "2026-01-01", "Oil change", dueDate = "2026-06-01"),
            e("new", LogKind.MAINTENANCE, "2026-06-15", " oil change ", dueDate = "2026-12-15"),
        )
        assertTrue(Logbook.due(log, today).isEmpty())
    }

    @Test
    fun deletedEntriesAreHiddenAndStayDeletedAfterMerge() {
        val phone = listOf(e("x", LogKind.NOTE, "2026-06-01", updated = 5, deleted = true))
        val cloud = listOf(e("x", LogKind.NOTE, "2026-06-01", updated = 2), e("y", LogKind.NOTE, "2026-06-02"))
        val merged = Logbook.merge(phone, cloud)
        assertEquals(listOf("x", "y"), merged.map { it.id })
        assertTrue(merged.first { it.id == "x" }.deleted)
        assertEquals(listOf("y"), Logbook.visible(merged).map { it.id })
    }

    @Test
    fun laterEditWinsEitherWay() {
        val a = listOf(e("x", LogKind.NOTE, "2026-06-01", title = "phone", updated = 1))
        val b = listOf(e("x", LogKind.NOTE, "2026-06-01", title = "cloud", updated = 9))
        assertEquals("cloud", Logbook.merge(a, b).single().title)
        assertEquals("cloud", Logbook.merge(b, a).single().title)
    }
}
