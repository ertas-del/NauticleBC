package ca.nauticlebc.app.gallery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryListTest {
    @Test
    fun keepsOnlyImageFilesInNameOrderIgnoringCase() {
        val picked = GalleryList.pick(listOf("b.JPG", "notes.txt", "A.png", ".hidden.jpg", "c.webp", "d.jpeg", "e"))
        assertEquals(listOf("A.png", "b.JPG", "c.webp", "d.jpeg"), picked.map { it.name })
    }

    @Test
    fun stopsAtOneHundredPhotos() {
        val names = (1..150).map { "boat%03d.jpg".format(it) }
        val picked = GalleryList.pick(names)
        assertEquals(GalleryList.MAX_PHOTOS, picked.size)
        assertEquals("boat001.jpg", picked.first().name)
        assertEquals("boat100.jpg", picked.last().name)
    }

    @Test
    fun emptyFolderGivesEmptyList() {
        assertTrue(GalleryList.pick(emptyList()).isEmpty())
    }
}
