package ca.nauticlebc.app.gallery

import android.content.Context
import ca.nauticlebc.app.account.Cloud
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await
import java.util.concurrent.ConcurrentHashMap

/** One photo in the home-screen gallery. [name] is the file name in the `gallery/` folder of Firebase Storage. */
data class GalleryPhoto(val name: String)

/** Which files in the gallery folder count as photos, and in what order they show. Pure, so it is easy to test. */
object GalleryList {
    /** The home screen never shows more than this many photos. */
    const val MAX_PHOTOS = 100

    /** Folder in Firebase Storage that holds the photos. Upload here and they appear in the app. */
    const val FOLDER = "gallery"

    private val photoExtensions = setOf("jpg", "jpeg", "png", "webp")

    /** Keeps image files only, drops hidden files, sorts by name (ignoring case) and stops at [MAX_PHOTOS]. */
    fun pick(fileNames: List<String>): List<GalleryPhoto> =
        fileNames
            .filter { !it.startsWith(".") && it.substringAfterLast('.', "").lowercase() in photoExtensions }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
            .take(MAX_PHOTOS)
            .map(::GalleryPhoto)
}

/**
 * Reads the gallery from Firebase Storage. Nothing here is needed to use the app: with no Firebase settings,
 * no network or no photos uploaded yet, the list is empty and the home screen shows just the painting.
 */
object GalleryRepository {
    private val urls = ConcurrentHashMap<String, String>()

    /** The photos currently in the gallery folder, or an empty list when they cannot be read. */
    suspend fun list(context: Context): List<GalleryPhoto> {
        if (!Cloud.init(context)) return emptyList()
        return runCatching {
            val result = FirebaseStorage.getInstance().reference.child(GalleryList.FOLDER).listAll().await()
            GalleryList.pick(result.items.map { it.name })
        }.getOrDefault(emptyList())
    }

    /** Web address for one photo, fetched when the slide is about to be seen and remembered after that. Null on failure. */
    suspend fun url(photo: GalleryPhoto): String? {
        urls[photo.name]?.let { return it }
        return runCatching {
            val ref: StorageReference = FirebaseStorage.getInstance().reference.child("${GalleryList.FOLDER}/${photo.name}")
            ref.downloadUrl.await().toString()
        }.getOrNull()?.also { urls[photo.name] = it }
    }
}
