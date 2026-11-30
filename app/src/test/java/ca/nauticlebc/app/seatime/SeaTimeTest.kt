package ca.nauticlebc.app.seatime

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeaTimeTest {
    private fun trip(
        days: Int,
        hours: Double,
        duty: Duty = Duty.DECK,
        gt: Double? = 14.0,
        length: Double? = 12.0,
        fishing: Boolean = false,
        junior: Boolean = false,
        motor: Boolean = true,
    ) = SeaTimeEntry(
        id = "t$days-$hours-$duty", vesselName = "Test", grossTonnage = gt, lengthMetres = length, fishingVessel = fishing,
        motorVessel = motor, duty = duty, juniorOfficer = junior, signedOn = "2026-05-01", signedOff = "2026-09-30",
        daysUnderway = days, hoursPerDay = hours,
    )

    @Test
    fun creditFollowsSection115() {
        assertEquals(1.0, SeaTime.creditPerDay(8.0), 1e-9)
        assertEquals(1.5, SeaTime.creditPerDay(12.0), 1e-9)
        assertEquals(1.5, SeaTime.creditPerDay(14.0), 1e-9) // capped at 12 hours
        assertEquals(1.25, SeaTime.creditPerDay(10.0), 1e-9)
        assertEquals(0.75, SeaTime.creditPerDay(6.0), 1e-9)
        assertEquals(2.0, SeaTime.months(60.0), 1e-9)
    }

    @Test
    fun matchesTheLessonWorkedExamples() {
        // Example 3: mixed log = 70 credited days.
        val mixed = listOf(trip(20, 8.0), trip(25, 12.0), trip(10, 10.0))
        assertEquals(70.0, SeaTime.total(mixed), 1e-9)
        // Example 5: 39 credited days, 21 short of 60, which is 14 more 12-hour days or 21 more 8-hour days.
        val short = listOf(trip(15, 8.0), trip(12, 12.0), trip(8, 6.0))
        val p = SeaTime.progress("master-limited-60gt", short)!!
        assertEquals(39.0, p.counted, 1e-9)
        assertEquals(21.0, p.remaining, 1e-9)
        assertEquals(14, SeaTime.daysToGo(p.remaining, 12.0))
        assertEquals(21, SeaTime.daysToGo(p.remaining, 8.0))
        assertNull(SeaTime.daysToGo(5.0, 0.0))
    }

    @Test
    fun bridgeWatchCountsOnlyBridgeWatchkeeping() {
        val log = listOf(trip(40, 12.0, Duty.BRIDGE_WATCH), trip(40, 12.0, Duty.DECK), trip(10, 8.0, Duty.ENGINE_ROOM))
        val p = SeaTime.progress("bridge-watch-rating", log)!!
        assertEquals(60.0, p.counted, 1e-9)
        assertEquals(180.0, p.needed, 1e-9)
        assertEquals(60.0, p.neededWithProgram!!, 1e-9)
    }

    @Test
    fun fishingMasterTakesAtMostHalfFromOtherVesselsAndNeedsSixMetres() {
        val log = listOf(
            trip(100, 12.0, fishing = true, length = 18.0), // 150
            trip(200, 12.0, fishing = false, length = 30.0), // 300, capped at 180
            trip(10, 8.0, fishing = true, length = 5.5), // under 6 m: not counted
            trip(10, 8.0, fishing = true, length = null), // length blank: flagged
        )
        val p = SeaTime.progress("fishing-master-4", log)!!
        assertEquals(330.0, p.counted, 1e-9)
        assertEquals(360.0, p.needed, 1e-9)
        assertEquals(1, p.tripsMissingSize)
    }

    @Test
    fun master150NeedsFiveTonnesAndCreditsJuniorOfficerAtTwoThirds() {
        val log = listOf(
            trip(100, 12.0, gt = 20.0), // 150
            trip(30, 12.0, gt = 3.0), // under 5 GT: not counted
            trip(30, 8.0, gt = null), // GT blank: flagged
            trip(90, 8.0, gt = 40.0, junior = true), // 90 x 2/3 = 60
        )
        val p = SeaTime.progress("master-150gt-domestic", log)!!
        assertEquals(210.0, p.counted, 1e-9)
        assertEquals(720.0, p.needed, 1e-9)
        assertEquals(360.0, p.neededWithProgram!!, 1e-9)
        assertEquals(1, p.tripsMissingSize)
    }

    @Test
    fun juniorOfficerCreditIsCappedAtNineMonths() {
        val log = listOf(trip(600, 12.0, gt = 40.0, junior = true)) // 900 x 2/3 = 600, capped at 270
        assertEquals(270.0, SeaTime.progress("master-150gt-domestic", log)!!.counted, 1e-9)
    }

    @Test
    fun svmoCountsEngineRoomOnMotorVessels() {
        val log = listOf(trip(20, 12.0, Duty.ENGINE_ROOM), trip(20, 12.0, Duty.ENGINE_ROOM, motor = false), trip(20, 12.0))
        assertEquals(30.0, SeaTime.progress("svmo", log)!!.counted, 1e-9)
        assertNull(SeaTime.progress("svop", log))
        assertNull(SeaTime.progress("pcoc", log))
    }

    @Test
    fun calendarDaysCountBothEnds() {
        assertEquals(31, SeaTime.calendarDays("2026-07-01", "2026-07-31"))
        assertEquals(1, SeaTime.calendarDays("2026-07-01", "2026-07-01"))
        assertNull(SeaTime.calendarDays("2026-07-02", "2026-07-01"))
        assertNull(SeaTime.calendarDays("July 1", "2026-07-01"))
    }

    @Test
    fun logSurvivesASaveAndLoadRoundTrip() {
        val log = SeaTimeLog(entries = listOf(trip(12, 12.0, Duty.BRIDGE_WATCH, fishing = true)))
        val text = SeaTimeStore.json.encodeToString(SeaTimeLog.serializer(), log)
        assertEquals(log, Json { ignoreUnknownKeys = true }.decodeFromString(SeaTimeLog.serializer(), text))
    }
}
