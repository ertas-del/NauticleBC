package ca.nauticlebc.app.map

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapSstTest {
    private val text = """{"source":"x","licence":"y","stations":[
        {"name":"Bonilla Island","lat":53.4928,"lon":-130.6358,"from":1960,"to":2026,
         "normal":[7.0,6.8,7.0,8.1,9.7,11.3,12.4,12.6,12.3,10.8,8.9,null],
         "recent":[{"y":2026,"m":7,"t":12.9,"s":31.0},{"y":2026,"m":8,"t":12.3,"s":null}]},
        {"name":"Pine Island","lat":50.97,"lon":-127.72,"normal":[],"recent":[{"y":2024,"m":12,"t":8.0}]}]}"""

    @Test
    fun parsesStationsAndComparesTheLatestMonthWithItsNormal() {
        val f = MapSst.parse(text)!!
        assertEquals(2, f.stations.size)
        val b = f.stations[0]
        assertEquals(8, b.latest!!.m)
        assertNull(b.latest!!.s)
        assertEquals(12.6, b.normalFor(8)!!, 1e-9)
        assertEquals(-0.3, b.latestDifference()!!, 1e-9)
        assertNull(b.normalFor(12))
        assertNull(f.stations[1].latestDifference())
        assertNull(MapSst.parse("nope"))
    }
}
