package ca.nauticlebc.app.progress

import android.content.Context
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

/** The learner's own exam date for a ticket, kept with the study progress so it travels with the account. */
class ExamDateStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun get(ticketId: String): LocalDate? =
        prefs.getString(KEY + ticketId, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun set(ticketId: String, date: LocalDate?) {
        prefs.edit().apply { if (date == null) remove(KEY + ticketId) else putString(KEY + ticketId, date.toString()) }.apply()
    }

    companion object {
        const val FILE = "exam_plan"
        private const val KEY = "date."
    }
}

/** What to do between now and the exam. Pure, so it can be unit tested. */
object ExamPlan {
    /** The last days before the exam are kept for mock exams, missed questions and the oral. */
    const val REVIEW_DAYS = 7

    enum class Phase { PASSED, TODAY, LESSONS, FINAL_WEEK, REVISE }

    data class Advice(
        val phase: Phase,
        val daysLeft: Long,
        val lessonsLeft: Int,
        /** Lessons a day to finish before the review days start; 0 when there is nothing left or no time. */
        val lessonsPerDay: Int,
    )

    fun advise(exam: LocalDate, today: LocalDate, lessonsTotal: Int, lessonsDone: Int): Advice {
        val days = ChronoUnit.DAYS.between(today, exam)
        val left = (lessonsTotal - lessonsDone).coerceAtLeast(0)
        return when {
            days < 0 -> Advice(Phase.PASSED, days, left, 0)
            days == 0L -> Advice(Phase.TODAY, 0, left, 0)
            left == 0 -> Advice(Phase.REVISE, days, 0, 0)
            days <= REVIEW_DAYS -> Advice(Phase.FINAL_WEEK, days, left, ceil(left.toDouble() / days).toInt())
            else -> Advice(Phase.LESSONS, days, left, ceil(left.toDouble() / (days - REVIEW_DAYS)).toInt())
        }
    }
}
