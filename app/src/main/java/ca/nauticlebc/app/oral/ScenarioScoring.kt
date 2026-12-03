package ca.nauticlebc.app.oral

import ca.nauticlebc.app.content.ExpectedPoint

/**
 * Marks a typed (or dictated) oral answer against a scenario's expected points.
 * A point counts as heard when any of its keywords appears in the answer. The learner can then
 * tick or untick points themselves, because people say the same thing many ways.
 */
object ScenarioScoring {
    /** Lower case, apostrophes dropped, every other non-letter or digit turned into a single space. */
    fun normalize(text: String): String =
        text.lowercase().replace("'", "").replace("’", "").replace(Regex("[^a-z0-9]+"), " ").trim()

    /** True if any keyword (a word or a short phrase) appears in the answer, matched on word starts. */
    fun heard(point: ExpectedPoint, answer: String): Boolean {
        if (point.keywords.isEmpty()) return false
        val padded = " " + normalize(answer) + " "
        return point.keywords.any { kw ->
            val k = normalize(kw)
            k.isNotEmpty() && padded.contains(" $k")
        }
    }

    /** Indexes of the points the answer appears to cover. */
    fun autoMarks(points: List<ExpectedPoint>, answer: String): Set<Int> =
        points.indices.filter { heard(points[it], answer) }.toSet()

    data class Result(val covered: Int, val total: Int, val requiredMissed: List<Int>) {
        val percent: Int get() = if (total == 0) 0 else covered * 100 / total
        /** A pass needs every required point and at least 70 per cent overall. */
        val pass: Boolean get() = requiredMissed.isEmpty() && percent >= PASS_PERCENT
    }

    const val PASS_PERCENT = 70

    fun result(points: List<ExpectedPoint>, ticked: Set<Int>): Result =
        Result(
            covered = ticked.count { it in points.indices },
            total = points.size,
            requiredMissed = points.indices.filter { points[it].required && it !in ticked },
        )
}
