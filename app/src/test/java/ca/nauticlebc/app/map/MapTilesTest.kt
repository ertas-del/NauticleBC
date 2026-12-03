package ca.nauticlebc.app.map

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapTilesTest {
    // Written by tools/map/tilecodec.py, so this checks the Python writer and the Kotlin reader agree.
    private val tiles = MapTiles(javaClass.classLoader!!.getResourceAsStream("map-fixture.bin")!!.readBytes())

    @Test
    fun readsTheIndex() {
        assertEquals(5, tiles.minZoom)
        assertEquals(12, tiles.maxZoom)
        assertEquals(2, tiles.tileCount)
        assertTrue(tiles.has(12, 650, 1350))
        assertNull(tiles.tile(12, 651, 1350))
    }

    @Test
    fun decodesRingsLinesAndNegativeBufferPoints() {
        val t = tiles.tile(12, 650, 1350)!!
        assertFalse(t.fullLand)
        assertEquals(2, t.rings.size)
        assertArrayEquals(intArrayOf(0, 0, 4096, 0, 4096, 2000, 0, 2100), t.rings[0])
        assertArrayEquals(intArrayOf(100, 100, 200, 100, 150, 300), t.rings[1])
        assertArrayEquals(intArrayOf(-64, 2100, 4160, 2000), t.lines[0])
    }

    @Test
    fun fullLandTile() {
        val t = tiles.tile(5, 4, 10)!!
        assertTrue(t.fullLand)
        assertTrue(t.rings.isEmpty() && t.lines.isEmpty())
    }

    @Test
    fun mercatorRoundTrips() {
        for (lat in listOf(48.4, 52.0, 54.3)) assertEquals(lat, Mercator.lat(Mercator.y(lat)), 1e-9)
        assertEquals(-130.0, Mercator.lon(Mercator.x(-130.0)), 1e-9)
        assertEquals(0.5, Mercator.y(0.0), 1e-12)
    }
}

class MapNamesTest {
    @Test
    fun parsesAndFiltersByZoom() {
        val text = """{"attribution":"x","names":[{"n":"Prince Rupert","k":"town","lat":54.31,"lon":-130.32,"z":6,"s":0.0},{"n":"Cape Caution","k":"point","lat":52.0,"lon":-128.0,"z":12}]}"""
        val names = MapNames.parse(text)
        assertEquals(2, names.size)
        assertEquals(listOf("Prince Rupert"), MapNames.visibleAt(names, 6.0).map { it.n })
        assertEquals(2, MapNames.visibleAt(names, 11.8).size)
        assertTrue(MapNames.parse("not json").isEmpty())
    }
}
