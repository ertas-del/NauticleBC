package ca.nauticlebc.app.content

/**
 * Some tickets borrow lessons from other courses. On those tickets the lessons are regrouped under the
 * ticket's own course topics, so the screen shows "Fire prevention and firefighting" instead of the name of the
 * course the lesson came from. Section ids are module ids that exist only inside that ticket.
 */
object TicketSections {
    /** ticket id -> ordered sections, each with its lessons in teaching order. */
    val sections: Map<String, List<Pair<String, List<String>>>> = mapOf(
        "med-dvs" to listOf(
            "med-dvs.course" to listOf(
                "med-dvs.dvs-course-overview",
                "canadian-regulations.crew-training-and-first-aid",
            ),
            "med-dvs.fire" to listOf(
                "machinery.safety.fire-hazards-and-storage",
                "machinery.safety.fire-and-watertight-equipment",
                "seamanship.fire-response",
            ),
            "med-dvs.emergencies" to listOf(
                "bridge-watch.emergency-alarms-and-muster",
                "seamanship.drills-and-emergency-procedures",
                "seamanship.flooding-and-damage-control",
                "seamanship.passenger-safety-management",
            ),
            "med-dvs.survival" to listOf(
                "machinery.safety.lifesaving-and-abandoning-vessel",
                "bridge-watch.survival-craft-and-rescue-boats",
                "seamanship.abandon-ship-cold-water",
                "med-dvs.survival-in-the-water-and-liferafts",
                "first-aid.cold-water-and-hypothermia",
            ),
            "med-dvs.rescue" to listOf(
                "bridge-watch.distress-recognition",
                "bridge-watch.pyrotechnics-epirb-sart",
                "bridge-watch.man-overboard",
                "seamanship.man-overboard-recovery",
                "med-dvs.helicopter-rescue",
            ),
        ),
    )

    /** Section order for the ticket screen, after the ordinary modules. */
    val order: List<String> = sections.values.flatten().map { it.first }

    /**
     * Moves each listed lesson into its ticket section and numbers it in teaching order. Lessons the ticket's
     * map does not list keep their own module, so a new lesson tagged for the ticket is never lost.
     */
    fun regroup(ticket: String, lessons: List<Lesson>): List<Lesson> {
        val plan = sections[ticket] ?: return lessons
        val place = HashMap<String, Pair<String, Int>>()
        plan.forEach { (section, ids) -> ids.forEachIndexed { i, id -> place[id] = section to (i + 1) * 10 } }
        return lessons.map { lesson ->
            val p = place[lesson.id] ?: return@map lesson
            lesson.copy(module = p.first, order = p.second)
        }
    }
}
