package ca.nauticlebc.app.account

import android.content.Context
import android.content.SharedPreferences
import ca.nauticlebc.app.logbook.LogbookStore
import ca.nauticlebc.app.seatime.SeaTimeStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest

/** Reads and writes the learner's own data on this phone as one [LocalSnapshot]. */
object LocalData {
    fun read(context: Context): LocalSnapshot {
        val app = context.applicationContext
        val prefs = LocalSnapshot.FILES.associateWith { name ->
            app.getSharedPreferences(name, Context.MODE_PRIVATE).all.mapNotNull { (k, v) ->
                when (v) {
                    is Boolean -> k to PrefValue("b", v.toString())
                    is Int -> k to PrefValue("i", v.toString())
                    is Long -> k to PrefValue("l", v.toString())
                    is Float -> k to PrefValue("f", v.toString())
                    is String -> k to PrefValue("s", v)
                    else -> null
                }
            }.toMap()
        }.filterValues { it.isNotEmpty() }
        return LocalSnapshot(prefs = prefs, seaTime = SeaTimeStore(app).load(), log = LogbookStore(app).load())
    }

    /** Replaces this phone's copy with [snapshot]. Callers recreate the screen afterwards so it reloads. */
    fun write(context: Context, snapshot: LocalSnapshot) {
        val app = context.applicationContext
        for (name in LocalSnapshot.FILES) {
            val editor = app.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            snapshot.prefs[name].orEmpty().forEach { (k, p) -> put(editor, k, p) }
            editor.commit()
        }
        SeaTimeStore(app).save(snapshot.seaTime)
        LogbookStore(app).save(snapshot.log)
    }

    private fun put(e: SharedPreferences.Editor, key: String, p: PrefValue) {
        when (p.t) {
            "b" -> e.putBoolean(key, p.v == "true")
            "i" -> p.v.toIntOrNull()?.let { e.putInt(key, it) }
            "l" -> p.v.toLongOrNull()?.let { e.putLong(key, it) }
            "f" -> p.v.toFloatOrNull()?.let { e.putFloat(key, it) }
            "s" -> e.putString(key, p.v)
        }
    }

    fun hash(snapshot: LocalSnapshot): String =
        MessageDigest.getInstance("SHA-256").digest(snapshot.canonical().toByteArray()).joinToString("") { "%02x".format(it) }
}

/** The result of one sync, for the account screen and for deciding whether to reload. */
data class SyncResult(val ok: Boolean, val localReplaced: Boolean, val action: SyncAction? = null)

/**
 * Keeps one Firestore document per person, users/{uid}, holding their [LocalSnapshot] as JSON text.
 * Only that person can read or write it (see firestore.rules). The phone stays the working copy; the
 * account is the backup and the way to move between phones.
 */
object CloudSync {
    private const val STATE = "cloud_sync"
    private val lock = Mutex()

    fun lastSyncedAt(context: Context): Long =
        context.applicationContext.getSharedPreferences(STATE, Context.MODE_PRIVATE).getLong("synced_at", 0L)

    /** Runs [block] while no sync can start, for steps that must not be interleaved with one. */
    suspend fun <T> exclusive(block: suspend () -> T): T = lock.withLock { block() }

    /** Forget which account this phone last synced with (on sign-out), so the next sign-in merges. */
    fun forget(context: Context) {
        context.applicationContext.getSharedPreferences(STATE, Context.MODE_PRIVATE).edit().clear().apply()
    }

    /**
     * Brings this phone and the account into line. With [pushOnly] (used when the app goes to the background)
     * it only uploads local changes and never rewrites this phone's data.
     */
    suspend fun sync(context: Context, pushOnly: Boolean = false): SyncResult = lock.withLock {
        if (!Cloud.init(context)) return SyncResult(ok = false, localReplaced = false)
        val user = FirebaseAuth.getInstance().currentUser ?: return SyncResult(ok = false, localReplaced = false)
        val app = context.applicationContext
        val state = app.getSharedPreferences(STATE, Context.MODE_PRIVATE)
        val doc = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        try { withTimeout(25_000) {
            val local = LocalData.read(app)
            val localHash = LocalData.hash(local)
            val remote = doc.get(Source.SERVER).await()
            val cloud = if (remote.exists()) remote.getString("data")?.let { SyncModel.decode(it) } else null
            val cloudStamp = remote.getLong("updatedAt") ?: 0L
            val firstForUser = state.getString("uid", null) != user.uid
            val action = SyncModel.decide(
                cloudExists = cloud != null,
                firstForUser = firstForUser,
                localEmpty = local.isEmpty,
                localChanged = localHash != state.getString("hash", null),
                cloudChanged = cloudStamp != state.getLong("stamp", -1L),
            )
            if (pushOnly && action != SyncAction.PUSH) return@withTimeout SyncResult(ok = true, localReplaced = false, action = action)
            var replaced = false
            var stamp = cloudStamp
            val final: LocalSnapshot = when (action) {
                SyncAction.NOTHING -> local
                SyncAction.PUSH -> {
                    stamp = upload(doc, local)
                    local
                }
                SyncAction.PULL -> {
                    val c = cloud!!
                    if (LocalData.hash(c) != localHash) {
                        LocalData.write(app, c); replaced = true
                    }
                    c
                }
                SyncAction.MERGE -> {
                    val merged = SyncModel.merge(local, cloud!!)
                    if (LocalData.hash(merged) != localHash) {
                        LocalData.write(app, merged); replaced = true
                    }
                    stamp = upload(doc, merged)
                    merged
                }
            }
            state.edit()
                .putString("uid", user.uid)
                .putString("hash", LocalData.hash(final))
                .putLong("stamp", stamp)
                .putLong("synced_at", System.currentTimeMillis())
                .apply()
            SyncResult(ok = true, localReplaced = replaced, action = action)
        } } catch (e: Exception) {
            // No signal, or the server said no. The phone copy is untouched; try again next time.
            SyncResult(ok = false, localReplaced = false)
        }
    }

    private suspend fun upload(doc: com.google.firebase.firestore.DocumentReference, snapshot: LocalSnapshot): Long {
        val stamp = System.currentTimeMillis()
        doc.set(
            mapOf("schema" to 1, "updatedAt" to stamp, "data" to snapshot.canonical()),
            SetOptions.merge(),
        ).await()
        return stamp
    }
}
