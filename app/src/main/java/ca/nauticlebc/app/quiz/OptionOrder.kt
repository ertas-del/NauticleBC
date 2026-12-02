package ca.nauticlebc.app.quiz

import ca.nauticlebc.app.content.Question
import kotlin.random.Random

/**
 * Shows each question's options in a fresh order for every quiz attempt, so a learner cannot learn where the
 * right answer sits instead of what it says. Two kinds of question keep the written order:
 *  - an option that points at other options ("A and C", "all of the above"), which would stop making sense;
 *  - every option starting with a number, where an ordered list (5, 10, 15, 20) is easier to read.
 */
object OptionOrder {
    private val pointsAtOthers = Regex(
        """(?i)\b(of the above|all of these|none of these|any of these)\b|^\s*[A-D](\s*,\s*[A-D])*\s+(and|or)\s+[A-D]\b""",
    )
    private val startsWithNumber = Regex("""^\s*[~<>≈+\-−]?\s*\d""")

    fun isLocked(question: Question): Boolean =
        question.options.any { pointsAtOthers.containsMatchIn(it) } ||
            question.options.all { startsWithNumber.containsMatchIn(it) }

    /** [question] with its options in an order fixed by [round] and the question id. */
    fun shuffle(question: Question, round: Int): Question {
        if (isLocked(question) || question.options.size < 2) return question
        if (question.correctIndex !in question.options.indices) return question
        val order = question.options.indices.toMutableList()
        order.shuffle(Random(round * 31 + question.id.hashCode()))
        return question.copy(
            options = order.map { question.options[it] },
            correctIndex = order.indexOf(question.correctIndex),
        )
    }

    fun shuffleAll(questions: List<Question>, round: Int): List<Question> = questions.map { shuffle(it, round) }
}
