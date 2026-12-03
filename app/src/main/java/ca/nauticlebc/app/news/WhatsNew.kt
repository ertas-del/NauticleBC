package ca.nauticlebc.app.news

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One entry in assets/whats-new.json. [id] sorts by date (YYYY-MM-DD, with a letter for a second one that day). */
@Serializable
data class NewsEntry(val id: String, val title: String, val items: List<String>)

@Serializable
data class NewsFile(val welcome: String, val entries: List<NewsEntry>)

/**
 * The welcome and "what's new" notes that ship inside the app. The dialog shows once after each update that adds
 * an entry, listing what the learner has not seen yet; on a first install it shows the welcome as well.
 */
object WhatsNew {
    private const val PREFS = "app_news"
    private const val SEEN = "seen_id"
    private const val THANKS = "thanks_pending"
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): NewsFile? = runCatching { json.decodeFromString(NewsFile.serializer(), text) }.getOrNull()

    fun load(context: Context): NewsFile? =
        runCatching { context.assets.open("whats-new.json").bufferedReader().use { it.readText() } }.getOrNull()?.let(::parse)

    /** Entries newer than [seen], newest first; everything when nothing has been seen. */
    fun unseen(file: NewsFile, seen: String?): List<NewsEntry> =
        file.entries.filter { seen == null || it.id > seen }.sortedByDescending { it.id }

    fun seen(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(SEEN, null)

    /** Set when someone makes an account, so the next notes open with a thank-you for beta testing. */
    fun markThanksPending(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(THANKS, true).apply()
    }

    fun thanksPending(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(THANKS, false)

    fun clearThanks(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(THANKS, false).apply()
    }

    fun markSeen(context: Context, file: NewsFile) {
        val newest = file.entries.maxOfOrNull { it.id } ?: return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(SEEN, newest).apply()
    }
}
