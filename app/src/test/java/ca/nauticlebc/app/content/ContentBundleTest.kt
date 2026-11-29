package ca.nauticlebc.app.content

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ContentBundleTest {
    private val sample = """
        {
          "format_version": 1,
          "sources": [
            {"id": "s1", "title": "T", "publisher": "P", "kind": "regulation",
             "reproduction": "unclear", "read_directly": false}
          ],
          "lessons": [
            {"id": "colregs.rule-05.lookout", "title": "Rule 5", "module": "colregs",
             "tickets": ["bridge-watch-rating"], "order": 5, "summary": "s",
             "objectives": ["o"], "estimated_minutes": 8, "source_ids": ["s1"],
             "review_status": "needs_expert_review", "body": "text", "extra_future_field": 1}
          ],
          "questions": [
            {"id": "q1", "module": "colregs", "lesson_id": "colregs.rule-05.lookout",
             "tickets": ["bridge-watch-rating"], "difficulty": "easy", "stem": "?",
             "options": ["a", "b", "c"], "correct_index": 1, "explanation": "e",
             "source_ids": ["s1"], "review_status": "needs_expert_review"}
          ],
          "mock_exams": []
        }
    """.trimIndent()

    @Test
    fun parsesBundleAndIgnoresUnknownFields() {
        val bundle = ContentBundle.parse(sample)
        assertEquals(1, bundle.lessons.size)
        assertEquals(8, bundle.lessons.first().estimatedMinutes)
        assertEquals(1, bundle.questions.first().correctIndex)
        assertEquals(false, bundle.sources.first().readDirectly)
    }

    @Test
    fun rejectsUnsupportedFormatVersion() {
        assertThrows(IllegalArgumentException::class.java) {
            ContentBundle.parse("""{"format_version": 99}""")
        }
    }

    @Test
    fun parsesPathwaysAndFindsThemByTicket() {
        val text = """
            {
              "format_version": 1,
              "pathways": [
                {"id": "pathway.a.to.b", "from": "fishing-master-4", "to": "master-150gt-domestic",
                 "title": "Up", "summary": "S",
                 "groups": [{"kind": "carry", "items": [{"name": "NS1", "detail": "Same exam."}]}],
                 "notes": ["n"], "source_ids": ["s1"], "review_status": "needs_expert_review"}
              ]
            }
        """.trimIndent()
        val bundle = ContentBundle.parse(text)
        assertEquals(1, bundle.pathwaysFrom("fishing-master-4").size)
        assertEquals(1, bundle.pathwaysTo("master-150gt-domestic").size)
        assertEquals(0, bundle.pathwaysFrom("svop").size)
        val group = bundle.pathways.first().groups.first()
        assertEquals("carry", group.kind)
        assertEquals("NS1", group.items.first().name)
    }
}
