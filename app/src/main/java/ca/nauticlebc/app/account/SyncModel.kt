package ca.nauticlebc.app.account

import ca.nauticlebc.app.progress.ProgressCodec
import ca.nauticlebc.app.logbook.LogEntry
import ca.nauticlebc.app.logbook.Logbook
import ca.nauticlebc.app.seatime.SeaTimeEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One SharedPreferences value with its type: b (Boolean), i (Int), l (Long), f (Float), s (String). */
@Serializable
data class PrefValue(val t: String, val v: String)

/**
 * Everything the learner owns that is kept in their account: the study-progress preference files and the
 * sea time log. Pure data, so the merge rules can be unit tested.
 */
@Serializable
data class LocalSnapshot(
    val version: Int = 1,
    val prefs: Map<String, Map<String, PrefValue>> = emptyMap(),
    val seaTime: List<SeaTimeEntry> = emptyList(),
    val log: List<LogEntry> = emptyList(),
) {
    /** No study progress, no missed questions and no sea time: nothing worth keeping yet. */
    val isEmpty: Boolean
        get() = prefs[PROGRESS].isNullOrEmpty() && prefs[RECALL].isNullOrEmpty() && seaTime.isEmpty() && log.none { !it.deleted }

    /** Stable text form: maps sorted by key, so equal data always gives equal text. */
    fun canonical(): String = SyncModel.json.encodeToString(
        serializer(),
        copy(prefs = prefs.mapValues { it.value.toSortedMap() }.toSortedMap(), seaTime = seaTime.sortedBy { it.id }, log = log.sortedBy { it.id }),
    )

    companion object {
        const val PROGRESS = "lesson_progress"
        const val RECALL = "recall_memory"
        const val READING = "reading_prefs"
        const val TICKET = "ticket_choice"
        const val KNOTS = "knot_practice"
        const val ORAL = "oral_practice"
        const val EXAM_PLAN = "exam_plan"

        /** The preference files that travel with the account. Sync bookkeeping itself does not. */
        val FILES = listOf(PROGRESS, RECALL, READING, TICKET, KNOTS, ORAL, EXAM_PLAN)
    }
}

enum class SyncAction { NOTHING, PUSH, PULL, MERGE }

object SyncModel {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun decode(text: String): LocalSnapshot? = runCatching { json.decodeFromString(LocalSnapshot.serializer(), text) }.getOrNull()

    /**
     * What to do when this phone and the account may both have changed since the last sync.
     * [firstForUser] is true the first time this account syncs on this phone.
     */
    fun decide(
        cloudExists: Boolean,
        firstForUser: Boolean,
        localEmpty: Boolean,
        localChanged: Boolean,
        cloudChanged: Boolean,
    ): SyncAction = when {
        !cloudExists -> SyncAction.PUSH
        firstForUser -> if (localEmpty) SyncAction.PULL else SyncAction.MERGE
        !localChanged && !cloudChanged -> SyncAction.NOTHING
        !localChanged -> SyncAction.PULL
        !cloudChanged -> SyncAction.PUSH
        else -> SyncAction.MERGE
    }

    /**
     * Combines two copies without losing study work: a lesson done on either is done, the better quiz score is
     * kept, missed questions and sea time trips from both are kept. Where both have the same item, this phone's
     * copy ([local]) wins, and this phone's reading and ticket choices win.
     */
    fun merge(local: LocalSnapshot, cloud: LocalSnapshot): LocalSnapshot {
        val files = (local.prefs.keys + cloud.prefs.keys)
        val prefs = files.associateWith { file ->
            val a = local.prefs[file].orEmpty()
            val b = cloud.prefs[file].orEmpty()
            when (file) {
                LocalSnapshot.PROGRESS -> mergeProgress(a, b)
                LocalSnapshot.ORAL -> mergeOral(a, b)
                else -> b + a
            }
        }
        val trips = (cloud.seaTime.associateBy { it.id } + local.seaTime.associateBy { it.id }).values
            .sortedWith(compareBy({ it.signedOn }, { it.id }))
        return LocalSnapshot(prefs = prefs, seaTime = trips, log = Logbook.merge(local.log, cloud.log))
    }

    /** Oral scenarios: the better mark from either phone, and a pass on either counts. */
    private fun mergeOral(local: Map<String, PrefValue>, cloud: Map<String, PrefValue>): Map<String, PrefValue> {
        val out = (cloud + local).toMutableMap()
        for (key in local.keys intersect cloud.keys) {
            val a = local.getValue(key)
            val b = cloud.getValue(key)
            out[key] = when {
                key.startsWith("pass.") -> PrefValue("b", (a.v == "true" || b.v == "true").toString())
                key.startsWith("best.") -> if ((b.v.toIntOrNull() ?: 0) > (a.v.toIntOrNull() ?: 0)) b else a
                else -> a
            }
        }
        return out
    }

    private fun mergeProgress(local: Map<String, PrefValue>, cloud: Map<String, PrefValue>): Map<String, PrefValue> {
        val out = (cloud + local).toMutableMap()
        for (key in local.keys intersect cloud.keys) {
            val a = local.getValue(key)
            val b = cloud.getValue(key)
            if (key.startsWith("done.")) {
                out[key] = PrefValue("b", (a.v == "true" || b.v == "true").toString())
            } else if (key.startsWith("best.")) {
                val sa = ProgressCodec.decodeBest(a.v)
                val sb = ProgressCodec.decodeBest(b.v)
                out[key] = if (sa == null || (sb != null && sb.isBetterThan(sa))) b else a
            }
        }
        return out
    }
}
