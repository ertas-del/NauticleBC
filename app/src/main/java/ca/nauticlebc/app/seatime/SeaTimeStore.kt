package ca.nauticlebc.app.seatime

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

/** Keeps the sea time log in one JSON file in the app's private storage. Nothing leaves the phone unless shared. */
class SeaTimeStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, "sea_time_log.json")

    fun load(): List<SeaTimeEntry> {
        if (!file.exists()) return emptyList()
        return runCatching { json.decodeFromString(SeaTimeLog.serializer(), file.readText()).entries }
            .getOrElse {
                // Keep an unreadable file aside rather than overwrite the learner's record on the next save.
                file.copyTo(File(file.parentFile, "sea_time_log.unreadable.json"), overwrite = true)
                emptyList()
            }
    }

    fun save(entries: List<SeaTimeEntry>) {
        val tmp = File(file.parentFile, "sea_time_log.json.tmp")
        tmp.writeText(json.encodeToString(SeaTimeLog.serializer(), SeaTimeLog(entries = entries)))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    companion object {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }
}
