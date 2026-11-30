package ca.nauticlebc.app.seatime

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.min

/**
 * The learner's own sea time log. It is a personal record kept on the phone, not an official discharge book:
 * the examiner goes by signed testimonials and discharge books (Marine Personnel Regulations s. 110(2)).
 */
@Serializable
enum class Duty { DECK, BRIDGE_WATCH, ENGINE_ROOM, OTHER }

/** One stint on one vessel. Field names follow the testimonial items in MPR Schedules 4 and 5. */
@Serializable
data class SeaTimeEntry(
    val id: String,
    val vesselName: String,
    val officialNumber: String = "",
    val portOfRegistry: String = "",
    val vesselType: String = "",
    val grossTonnage: Double? = null,
    val lengthMetres: Double? = null,
    val fishingVessel: Boolean = false,
    val motorVessel: Boolean = true,
    val voyageClass: String = "",
    val rank: String = "",
    val duty: Duty = Duty.DECK,
    val juniorOfficer: Boolean = false,
    /** ISO date, for example 2026-05-01. */
    val signedOn: String,
    val signedOff: String,
    val daysUnderway: Int,
    val hoursPerDay: Double,
    val drills: Int = 0,
    val description: String = "",
    val owner: String = "",
    val testimonialSigned: Boolean = false,
    val signedBy: String = "",
    val notes: String = "",
)

@Serializable
data class SeaTimeLog(val version: Int = 1, val entries: List<SeaTimeEntry> = emptyList())

/** How far the log goes toward one ticket's sea time. Days are credited days (MPR s. 115). */
data class TicketSeaTime(
    val ticketId: String,
    val counted: Double,
    val needed: Double,
    /** The shorter requirement after an approved training program, if the ticket has one. */
    val neededWithProgram: Double?,
    /** Trips left out because a size the rule depends on (GT or length) is blank. */
    val tripsMissingSize: Int,
) {
    val remaining: Double get() = (needed - counted).coerceAtLeast(0.0)
    val fraction: Float get() = if (needed <= 0) 0f else (counted / needed).coerceIn(0.0, 1.0).toFloat()
}

object SeaTime {
    /** MPR s. 115(1): 8 hours of service is one day. */
    const val HOURS_PER_CREDITED_DAY = 8.0

    /** MPR s. 115(2): prorated to a maximum of 12 hours in a calendar day (12 hours = 1.5 days). */
    const val MAX_HOURS_PER_DAY = 12.0

    /** MPR s. 115(3): months = credited days / 30. */
    const val DAYS_PER_MONTH = 30.0

    /** MPR s. 117: junior officer service counts two thirds, up to 9 months, toward a Master or Mate certificate. */
    const val JUNIOR_OFFICER_RATIO = 2.0 / 3.0
    const val JUNIOR_OFFICER_CAP_DAYS = 9 * DAYS_PER_MONTH

    /** Tickets that have a sea time target in [progress]. SVOP and PCOC have none here. */
    val ticketsWithTarget = listOf("bridge-watch-rating", "master-limited-60gt", "fishing-master-4", "master-150gt-domestic", "svmo")

    /** Credited days for one calendar day of [hours] (a straight-line reading of "prorated"). */
    fun creditPerDay(hours: Double): Double = hours.coerceIn(0.0, MAX_HOURS_PER_DAY) / HOURS_PER_CREDITED_DAY

    /** Credited days for a trip, before any junior officer ratio. */
    fun credited(entry: SeaTimeEntry): Double = entry.daysUnderway.coerceAtLeast(0) * creditPerDay(entry.hoursPerDay)

    fun credited(days: Int, hours: Double): Double = days.coerceAtLeast(0) * creditPerDay(hours)

    fun months(creditedDays: Double): Double = creditedDays / DAYS_PER_MONTH

    fun total(entries: List<SeaTimeEntry>): Double = entries.sumOf { credited(it) }

    /** Calendar days from sign-on to sign-off, counting both, or null if a date is missing or backwards. */
    fun calendarDays(signedOn: String, signedOff: String): Int? {
        val on = parseDate(signedOn) ?: return null
        val off = parseDate(signedOff) ?: return null
        if (off.isBefore(on)) return null
        return ChronoUnit.DAYS.between(on, off).toInt() + 1
    }

    fun parseDate(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim()) }.getOrNull()

    /** How many more calendar days at [hours] a day to make up [remaining] credited days; null if [hours] earns nothing. */
    fun daysToGo(remaining: Double, hours: Double): Int? {
        val perDay = creditPerDay(hours)
        if (perDay <= 0.0) return null
        if (remaining <= 0.0) return 0
        return ceil(remaining / perDay - 1e-9).toInt()
    }

    private fun isDeck(e: SeaTimeEntry) = e.duty == Duty.DECK || e.duty == Duty.BRIDGE_WATCH

    /** Deck credit for a Master certificate: junior officer service at two thirds, capped at 9 months (s. 117). */
    private fun masterDeckCredit(entries: List<SeaTimeEntry>): Double {
        val full = entries.filter { !it.juniorOfficer }.sumOf { credited(it) }
        val junior = entries.filter { it.juniorOfficer }.sumOf { credited(it) * JUNIOR_OFFICER_RATIO }
        return full + min(junior, JUNIOR_OFFICER_CAP_DAYS)
    }

    /**
     * Progress toward one ticket, or null if this app sets no sea time target for it.
     * Targets (MPR): Bridge Watch Rating 6 months of bridge watchkeeping or 2 after an approved program;
     * Master < 60 GT (s. 131) 2 months of deck duties or 1 with a program; Fishing Master 4 (s. 142) 12 months of
     * deck duties on fishing vessels of 6 m or more, up to half on other vessels of 6 m or more; Master 150 GT
     * (s. 129) 24 months of deck duties on vessels of 5 GT or more, or 12 after a program; SVMO (s. 151) at least
     * 1 month of engine-room sea service on motor vessels, inside 2 months of qualifying service.
     */
    fun progress(ticketId: String, entries: List<SeaTimeEntry>): TicketSeaTime? = when (ticketId) {
        "bridge-watch-rating" -> TicketSeaTime(
            ticketId, entries.filter { it.duty == Duty.BRIDGE_WATCH }.sumOf { credited(it) },
            needed = 6 * DAYS_PER_MONTH, neededWithProgram = 2 * DAYS_PER_MONTH, tripsMissingSize = 0,
        )
        "master-limited-60gt" -> TicketSeaTime(
            ticketId, masterDeckCredit(entries.filter(::isDeck)),
            needed = 2 * DAYS_PER_MONTH, neededWithProgram = 1 * DAYS_PER_MONTH, tripsMissingSize = 0,
        )
        "fishing-master-4" -> {
            val deck = entries.filter(::isDeck)
            val sized = deck.filter { (it.lengthMetres ?: 0.0) >= 6.0 }
            val needed = 12 * DAYS_PER_MONTH
            val fishing = sized.filter { it.fishingVessel }.sumOf { credited(it) }
            val other = sized.filter { !it.fishingVessel }.sumOf { credited(it) }
            TicketSeaTime(
                ticketId, fishing + min(other, needed / 2),
                needed = needed, neededWithProgram = null, tripsMissingSize = deck.count { it.lengthMetres == null },
            )
        }
        "master-150gt-domestic" -> {
            val deck = entries.filter(::isDeck)
            TicketSeaTime(
                ticketId, masterDeckCredit(deck.filter { (it.grossTonnage ?: 0.0) >= 5.0 }),
                needed = 24 * DAYS_PER_MONTH, neededWithProgram = 12 * DAYS_PER_MONTH,
                tripsMissingSize = deck.count { it.grossTonnage == null },
            )
        }
        "svmo" -> TicketSeaTime(
            ticketId, entries.filter { it.duty == Duty.ENGINE_ROOM && it.motorVessel }.sumOf { credited(it) },
            needed = 1 * DAYS_PER_MONTH, neededWithProgram = null, tripsMissingSize = 0,
        )
        else -> null
    }
}
