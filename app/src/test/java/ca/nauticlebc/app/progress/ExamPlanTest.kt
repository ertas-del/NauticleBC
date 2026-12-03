package ca.nauticlebc.app.progress

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ExamPlanTest {
    private val today = LocalDate.of(2026, 12, 3)

    @Test
    fun leavesTheLastWeekForReview() {
        // 37 days, 60 lessons left: 30 study days, 2 a day.
        val a = ExamPlan.advise(today.plusDays(37), today, lessonsTotal = 80, lessonsDone = 20)
        assertEquals(ExamPlan.Phase.LESSONS, a.phase)
        assertEquals(37L, a.daysLeft)
        assertEquals(60, a.lessonsLeft)
        assertEquals(2, a.lessonsPerDay)
    }

    @Test
    fun roundsUpSoTheLessonsGetDone() {
        val a = ExamPlan.advise(today.plusDays(17), today, lessonsTotal = 31, lessonsDone = 0)
        assertEquals(4, a.lessonsPerDay) // 31 over 10 days
    }

    @Test
    fun finalWeekAndAfter() {
        assertEquals(ExamPlan.Phase.FINAL_WEEK, ExamPlan.advise(today.plusDays(5), today, 10, 6).phase)
        assertEquals(1, ExamPlan.advise(today.plusDays(5), today, 10, 6).lessonsPerDay)
        assertEquals(ExamPlan.Phase.REVISE, ExamPlan.advise(today.plusDays(20), today, 10, 10).phase)
        assertEquals(ExamPlan.Phase.TODAY, ExamPlan.advise(today, today, 10, 3).phase)
        assertEquals(ExamPlan.Phase.PASSED, ExamPlan.advise(today.minusDays(1), today, 10, 3).phase)
    }
}
