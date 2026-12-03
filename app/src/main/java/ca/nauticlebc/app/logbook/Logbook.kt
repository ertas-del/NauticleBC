package ca.nauticlebc.app.logbook

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

/** The kinds of entry in the learner's own vessel logbook. */
@Serializable
enum class LogKind { PASSAGE, FISHING, MAINTENANCE, FUEL, DRILL, SAFETY_CHECK, NOTE }

/** Which part of the boat a maintenance entry is about. */
@Serializable
enum class LogSystem { MAIN_ENGINE, GENERATOR, HYDRAULICS, ELECTRICAL, STEERING, HULL_DECK, FISHING_GEAR, SAFETY_GEAR, OTHER }

@Serializable
enum class DrillType { FIRE, ABANDON, MAN_OVERBOARD, FLOODING, OTHER }

/**
 * One logbook entry. Fields that do not apply to a kind stay empty. [updatedAt] and [deleted] let two phones'
 * copies be merged without losing an edit or bringing back a deleted entry.
 */
@Serializable
data class LogEntry(
    val id: String,
    val kind: LogKind,
    /** ISO date, for example 2026-07-14. */
    val date: String,
    /** 24-hour clock, for example 06:30, or blank. */
    val time: String = "",
    val vessel: String = "",
    val title: String = "",
    val notes: String = "",
    val engineHours: Double? = null,
    // Passage
    val from: String = "",
    val to: String = "",
    val crew: Int? = null,
    val weather: String = "",
    // Fishing
    val area: String = "",
    val sets: Int? = null,
    val catch: String = "",
    // Maintenance and safety checks
    val system: LogSystem? = null,
    val parts: String = "",
    val nextDueDate: String = "",
    val nextDueHours: Double? = null,
    // Fuel
    val litres: Double? = null,
    val place: String = "",
    // Drill
    val drill: DrillType? = null,
    val updatedAt: Long = 0L,
    val deleted: Boolean = false,
)

@Serializable
data class LogFile(val version: Int = 1, val entries: List<LogEntry> = emptyList())

/** Something coming due, worked out from the latest maintenance or safety check of the same item. */
data class DueItem(val entry: LogEntry, val daysLeft: Long?, val hoursLeft: Double?) {
    val overdue: Boolean get() = (daysLeft != null && daysLeft < 0) || (hoursLeft != null && hoursLeft < 0)
}

object Logbook {
    const val SOON_DAYS = 30L
    const val SOON_HOURS = 25.0

    fun visible(entries: List<LogEntry>): List<LogEntry> =
        entries.filterNot { it.deleted }.sortedWith(compareByDescending<LogEntry> { it.date }.thenByDescending { it.time })

    /** The highest engine hours written anywhere in the log: the best guess at the meter now. */
    fun engineHours(entries: List<LogEntry>): Double? = visible(entries).mapNotNull { it.engineHours }.maxOrNull()

    /**
     * Reminders: for each item (kind, system, title), only its most recent entry counts, so logging the job again
     * clears the old reminder. Shows anything overdue or due within 30 days or 25 engine hours.
     */
    fun due(entries: List<LogEntry>, today: LocalDate): List<DueItem> {
        val hoursNow = engineHours(entries)
        return visible(entries)
            .filter { it.kind == LogKind.MAINTENANCE || it.kind == LogKind.SAFETY_CHECK }
            .groupBy { Triple(it.kind, it.system, it.title.trim().lowercase()) }
            .values.map { it.first() }
            .mapNotNull { e ->
                val days = runCatching { LocalDate.parse(e.nextDueDate) }.getOrNull()?.let { today.until(it, java.time.temporal.ChronoUnit.DAYS) }
                val hours = if (e.nextDueHours != null && hoursNow != null) e.nextDueHours - hoursNow else null
                val soon = (days != null && days <= SOON_DAYS) || (hours != null && hours <= SOON_HOURS)
                if (soon) DueItem(e, days, hours) else null
            }
            .sortedWith(compareBy({ !it.overdue }, { it.daysLeft ?: Long.MAX_VALUE }, { it.hoursLeft ?: Double.MAX_VALUE }))
    }

    /** Combines two copies: every entry from both, and where both have one, the later edit wins. */
    fun merge(a: List<LogEntry>, b: List<LogEntry>): List<LogEntry> =
        (a + b).groupBy { it.id }.values.map { copies -> copies.maxBy { it.updatedAt } }.sortedBy { it.id }
}

/** Keeps the logbook in one JSON file in the app's private storage. */
class LogbookStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "logbook.json")

    fun load(): List<LogEntry> {
        if (!file.exists()) return emptyList()
        return runCatching { json.decodeFromString(LogFile.serializer(), file.readText()).entries }.getOrElse {
            file.copyTo(File(file.parentFile, "logbook.unreadable.json"), overwrite = true)
            emptyList()
        }
    }

    fun save(entries: List<LogEntry>) {
        val tmp = File(file.parentFile, "logbook.json.tmp")
        tmp.writeText(json.encodeToString(LogFile.serializer(), LogFile(entries = entries)))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }
}
