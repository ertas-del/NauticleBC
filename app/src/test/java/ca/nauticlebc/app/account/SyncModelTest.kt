package ca.nauticlebc.app.account

import ca.nauticlebc.app.seatime.SeaTimeEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncModelTest {
    private fun trip(id: String, vessel: String, on: String = "2026-06-01") =
        SeaTimeEntry(id = id, vesselName = vessel, signedOn = on, signedOff = on, daysUnderway = 1, hoursPerDay = 12.0)

    private fun snap(progress: Map<String, PrefValue> = emptyMap(), recall: Map<String, PrefValue> = emptyMap(),
                     reading: Map<String, PrefValue> = emptyMap(), trips: List<SeaTimeEntry> = emptyList()) =
        LocalSnapshot(prefs = mapOf(LocalSnapshot.PROGRESS to progress, LocalSnapshot.RECALL to recall, LocalSnapshot.READING to reading)
            .filterValues { it.isNotEmpty() }, seaTime = trips)

    @Test
    fun decideCoversEveryCase() {
        assertEquals(SyncAction.PUSH, SyncModel.decide(cloudExists = false, firstForUser = true, localEmpty = true, localChanged = true, cloudChanged = true))
        assertEquals(SyncAction.PULL, SyncModel.decide(true, firstForUser = true, localEmpty = true, localChanged = false, cloudChanged = false))
        assertEquals(SyncAction.MERGE, SyncModel.decide(true, firstForUser = true, localEmpty = false, localChanged = false, cloudChanged = false))
        assertEquals(SyncAction.NOTHING, SyncModel.decide(true, false, false, localChanged = false, cloudChanged = false))
        assertEquals(SyncAction.PULL, SyncModel.decide(true, false, false, localChanged = false, cloudChanged = true))
        assertEquals(SyncAction.PUSH, SyncModel.decide(true, false, false, localChanged = true, cloudChanged = false))
        assertEquals(SyncAction.MERGE, SyncModel.decide(true, false, false, localChanged = true, cloudChanged = true))
    }

    @Test
    fun mergeKeepsWorkFromBothPhones() {
        val local = snap(
            progress = mapOf("done.a" to PrefValue("b", "true"), "best.a" to PrefValue("s", "6/10"), "done.b" to PrefValue("b", "false")),
            recall = mapOf("recall.q1" to PrefValue("s", "2026-11-01")),
            reading = mapOf("size_step" to PrefValue("i", "2")),
            trips = listOf(trip("t1", "Northern Dawn (phone)"), trip("t2", "Ocean Packer", "2026-07-01")),
        )
        val cloud = snap(
            progress = mapOf("done.a" to PrefValue("b", "true"), "best.a" to PrefValue("s", "9/10"), "done.b" to PrefValue("b", "true"), "done.c" to PrefValue("b", "true")),
            recall = mapOf("recall.q2" to PrefValue("s", "")),
            reading = mapOf("size_step" to PrefValue("i", "0"), "relaxed" to PrefValue("b", "true")),
            trips = listOf(trip("t1", "Northern Dawn (cloud)"), trip("t0", "Sea Lark", "2026-05-01")),
        )
        val m = SyncModel.merge(local, cloud)
        val p = m.prefs.getValue(LocalSnapshot.PROGRESS)
        assertEquals("9/10", p.getValue("best.a").v)          // better score kept
        assertEquals("true", p.getValue("done.b").v)          // done on either phone counts
        assertEquals("true", p.getValue("done.c").v)          // cloud-only lesson kept
        assertEquals(setOf("recall.q1", "recall.q2"), m.prefs.getValue(LocalSnapshot.RECALL).keys)
        assertEquals("2", m.prefs.getValue(LocalSnapshot.READING).getValue("size_step").v)   // this phone's setting wins
        assertEquals("true", m.prefs.getValue(LocalSnapshot.READING).getValue("relaxed").v)
        assertEquals(listOf("t0", "t1", "t2"), m.seaTime.map { it.id })                   // union, sorted by sign-on
        assertEquals("Northern Dawn (phone)", m.seaTime.first { it.id == "t1" }.vesselName)
    }

    @Test
    fun oralResultsKeepTheBetterMarkAndAnyPass() {
        val local = LocalSnapshot(prefs = mapOf(LocalSnapshot.ORAL to mapOf(
            "best.s1" to PrefValue("i", "60"), "pass.s2" to PrefValue("b", "true"), "best.s3" to PrefValue("i", "90"),
        )))
        val cloud = LocalSnapshot(prefs = mapOf(LocalSnapshot.ORAL to mapOf(
            "best.s1" to PrefValue("i", "80"), "pass.s1" to PrefValue("b", "true"), "pass.s2" to PrefValue("b", "false"), "best.s3" to PrefValue("i", "40"),
        )))
        val o = SyncModel.merge(local, cloud).prefs.getValue(LocalSnapshot.ORAL)
        assertEquals("80", o.getValue("best.s1").v)
        assertEquals("true", o.getValue("pass.s1").v)
        assertEquals("true", o.getValue("pass.s2").v)
        assertEquals("90", o.getValue("best.s3").v)
    }

    @Test
    fun canonicalTextIgnoresOrderAndRoundTrips() {
        val a = snap(progress = mapOf("done.a" to PrefValue("b", "true"), "done.b" to PrefValue("b", "true")), trips = listOf(trip("t2", "B"), trip("t1", "A")))
        val b = snap(progress = mapOf("done.b" to PrefValue("b", "true"), "done.a" to PrefValue("b", "true")), trips = listOf(trip("t1", "A"), trip("t2", "B")))
        assertEquals(a.canonical(), b.canonical())
        val back = SyncModel.decode(a.canonical())!!
        assertEquals(a.canonical(), back.canonical())
    }

    @Test
    fun emptyMeansNoStudyAndNoSeaTime() {
        assertTrue(snap(reading = mapOf("size_step" to PrefValue("i", "1"))).isEmpty)
        assertFalse(snap(trips = listOf(trip("t1", "A"))).isEmpty)
    }
}
