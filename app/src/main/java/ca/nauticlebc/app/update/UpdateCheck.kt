package ca.nauticlebc.app.update

import android.content.Context
import ca.nauticlebc.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/** What the alpha release says about itself (alpha.json, written by .github/workflows/alpha-release.yml). */
@Serializable
data class ReleaseInfo(val versionCode: Int, val versionName: String = "", val built: String = "", val commit: String = "")

/**
 * Checks GitHub for a newer alpha build. The app is not on the Play Store yet, so an update means downloading
 * the new APK from the release page and installing it over this one (same signing key, so data is kept).
 */
object UpdateCheck {
    private const val INFO_URL = "https://github.com/ertas-del/NauticleBC/releases/download/alpha/alpha.json"
    const val APK_URL = "https://github.com/ertas-del/NauticleBC/releases/download/alpha/NauticleBC-alpha.apk"
    private const val PREFS = "app_updates"
    private const val RECHECK_MS = 15 * 60 * 1000L
    private val json = Json { ignoreUnknownKeys = true }

    val installedCode: Int get() = BuildConfig.VERSION_CODE
    val installedName: String get() = BuildConfig.VERSION_NAME

    fun parse(text: String): ReleaseInfo? = runCatching { json.decodeFromString(ReleaseInfo.serializer(), text) }.getOrNull()

    fun isNewer(remote: ReleaseInfo?, installed: Int = installedCode): Boolean = remote != null && remote.versionCode > installed

    /** Fetches alpha.json. Returns null with no signal or on any error; the app works the same either way. */
    suspend fun fetch(): ReleaseInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(INFO_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode != 200) null else parse(conn.inputStream.bufferedReader().readText())
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    /** Checks at most every 15 minutes on its own (alpha builds can land several times a day); [force] (the button) always checks. Remembers the last answer. */
    suspend fun check(context: Context, force: Boolean = false): ReleaseInfo? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong("checked_at", 0L) < RECHECK_MS) {
            return prefs.getString("last", null)?.let(::parse)
        }
        val info = fetch() ?: return prefs.getString("last", null)?.let(::parse)
        prefs.edit().putLong("checked_at", now).putString("last", json.encodeToString(ReleaseInfo.serializer(), info)).apply()
        return info
    }
}
