package ca.nauticlebc.app.content

/** One search hit: the lesson and a short plain-text line showing where the words were found. */
data class SearchHit(val lesson: Lesson, val snippet: String, val score: Int)

/**
 * Finds lessons by the words a learner types. Every word must appear somewhere in the lesson; a word in the title
 * counts most, then the exam focus facts, the summary and the body. Works offline on the bundled content.
 */
object LessonSearch {
    private val markup = Regex("""\{\{figure:[^}]*}}|==|\*\*|\*|`|^#+\s*|\|""", RegexOption.MULTILINE)
    private val splitter = Regex("""[^\p{L}\p{N}]+""")

    fun words(query: String): List<String> =
        query.lowercase().split(splitter).filter { it.length >= 2 }.distinct()

    fun plain(text: String): String = text.replace(markup, "").replace(Regex("""\s+"""), " ").trim()

    /** A lesson's text, lower-cased and stripped of markup once, so typing stays quick. */
    class Entry(val lesson: Lesson) {
        val title = lesson.title.lowercase()
        val facts = lesson.keyFacts.joinToString(" ").lowercase()
        val summary = lesson.summary.lowercase()
        val body = plain(lesson.body).lowercase()
    }

    fun index(lessons: List<Lesson>): List<Entry> = lessons.map(::Entry)

    @JvmName("searchLessons")
    fun search(lessons: List<Lesson>, query: String, limit: Int = 40): List<SearchHit> = search(index(lessons), query, limit)

    fun search(index: List<Entry>, query: String, limit: Int = 40): List<SearchHit> {
        val terms = words(query)
        if (terms.isEmpty()) return emptyList()
        return index.mapNotNull { e ->
            val lesson = e.lesson
            val title = e.title
            val facts = e.facts
            val summary = e.summary
            val body = e.body
            var score = 0
            for (t in terms) {
                val s = 8 * count(title, t) + 4 * count(facts, t) + 3 * count(summary, t) + minOf(count(body, t), 10)
                if (s == 0) return@mapNotNull null
                score += s
            }
            lesson to score
        }.sortedWith(compareByDescending<Pair<Lesson, Int>> { it.second }.thenBy { it.first.title })
            .take(limit)
            .map { (lesson, score) -> SearchHit(lesson, snippet(lesson, terms), score) }
    }

    private fun count(haystack: String, needle: String): Int {
        var n = 0
        var i = haystack.indexOf(needle)
        while (i >= 0) { n++; i = haystack.indexOf(needle, i + needle.length) }
        return n
    }

    /** The first exam fact or body sentence that holds the most search words, trimmed to a readable length. */
    fun snippet(lesson: Lesson, terms: List<String>, max: Int = 160): String {
        val sentences = lesson.keyFacts.map(::plain) +
            plain(lesson.body).split(Regex("""(?<=[.!?])\s+""")).filter { it.length > 20 }
        val best = sentences.maxByOrNull { s -> terms.count { s.lowercase().contains(it) } }
            ?.takeIf { s -> terms.any { s.lowercase().contains(it) } }
            ?: plain(lesson.summary)
        return if (best.length <= max) best else best.take(max).substringBeforeLast(' ') + "…"
    }
}
