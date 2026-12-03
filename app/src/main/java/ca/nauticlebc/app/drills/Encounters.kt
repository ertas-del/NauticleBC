package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Who the vessels are, for Rule 18. Own vessel is either power-driven or engaged in fishing. */
enum class Craft(@StringRes val label: Int, val rank: Int) {
    POWER(R.string.enc_craft_power, 0),
    SAILING(R.string.enc_craft_sailing, 1),
    FISHING(R.string.enc_craft_fishing, 2),
    RAM(R.string.enc_craft_ram, 3),
    NUC(R.string.enc_craft_nuc, 3),
}

/** What your vessel should do. The same five answers are offered every time. */
enum class EncounterVerdict(@StringRes val label: Int) {
    GIVE_WAY_CROSSING(R.string.enc_v_give_way),
    HEAD_ON(R.string.enc_v_head_on),
    STAND_ON(R.string.enc_v_stand_on),
    OVERTAKING(R.string.enc_v_overtaking),
    KEEP_CLEAR_RULE18(R.string.enc_v_rule18),
}

/** Why: which rule decided it. Shown after answering. */
enum class EncounterReason(@StringRes val explain: Int) {
    CROSSING_STARBOARD(R.string.enc_why_crossing_stbd),
    CROSSING_PORT(R.string.enc_why_crossing_port),
    HEAD_ON(R.string.enc_why_head_on),
    WE_OVERTAKE(R.string.enc_why_we_overtake),
    THEY_OVERTAKE(R.string.enc_why_they_overtake),
    WE_RANK_LOWER(R.string.enc_why_we_lower),
    THEY_RANK_LOWER(R.string.enc_why_they_lower),
}

/**
 * One encounter, drawn with your vessel heading up the screen. [bearing] is where she is relative to your bow
 * (0 = dead ahead, 90 = on your starboard beam); [heading] is her heading relative to yours; [range] in miles.
 * Both vessels are on a collision course worked out from real geometry, so risk of collision exists.
 */
data class Encounter(
    val own: Craft,
    val other: Craft,
    val bearing: Int,
    val heading: Int,
    val range: Double,
    val verdict: EncounterVerdict,
    val reason: EncounterReason,
)

object EncounterDrills {
    private fun wrap(d: Double) = ((d % 360.0) + 360.0) % 360.0

    /** How far [a] is from [b] around the circle, 0 to 180. */
    private fun apart(a: Double, b: Double): Double {
        val d = abs(wrap(a) - wrap(b))
        return if (d > 180) 360 - d else d
    }

    private fun abaft(relative: Double) = relative > 112.5 && relative < 247.5

    /**
     * Applies rules 13, 14, 15 and 18 to one geometry. Returns null when the picture sits too close to a dividing
     * line (22.5 degrees abaft the beam, or nearly-but-not-quite head-on) to ask fairly.
     */
    fun judge(own: Craft, other: Craft, bearing: Double, heading: Double): Pair<EncounterVerdict, EncounterReason>? {
        // Where we are from her, measured from her bow.
        val usFromHer = wrap(bearing + 180 - heading)
        for (edge in listOf(112.5, 247.5)) {
            if (apart(bearing, edge) < 8 || apart(usFromHer, edge) < 8) return null
        }
        if (abaft(bearing)) return EncounterVerdict.STAND_ON to EncounterReason.THEY_OVERTAKE
        if (abaft(usFromHer)) return EncounterVerdict.OVERTAKING to EncounterReason.WE_OVERTAKE
        val nearlyAhead = apart(bearing, 0.0) <= 6 && apart(heading, 180.0) <= 6
        val roughlyAhead = apart(bearing, 0.0) <= 25 && apart(heading, 180.0) <= 25
        if (own.rank != other.rank) {
            return if (own.rank < other.rank) EncounterVerdict.KEEP_CLEAR_RULE18 to EncounterReason.WE_RANK_LOWER
            else EncounterVerdict.STAND_ON to EncounterReason.THEY_RANK_LOWER
        }
        if (nearlyAhead) return EncounterVerdict.HEAD_ON to EncounterReason.HEAD_ON
        if (roughlyAhead) return null
        return if (bearing < 180) EncounterVerdict.GIVE_WAY_CROSSING to EncounterReason.CROSSING_STARBOARD
        else EncounterVerdict.STAND_ON to EncounterReason.CROSSING_PORT
    }

    /**
     * Builds a real collision course: both vessels reach the same point at the same time. Your vessel heads 000
     * at [ownSpeed]; she heads [heading] at her own speed. Returns her bearing and range from you at the start.
     */
    fun geometry(heading: Double, ownSpeed: Double, herSpeed: Double, minutes: Double): Pair<Double, Double> {
        val t = minutes / 60.0
        val px = 0.0
        val py = ownSpeed * t
        val h = Math.toRadians(heading)
        val sx = px - sin(h) * herSpeed * t
        val sy = py - cos(h) * herSpeed * t
        return wrap(Math.toDegrees(atan2(sx, sy))) to hypot(sx, sy)
    }

    fun next(random: Random): Encounter {
        val wanted = EncounterVerdict.entries.random(random)
        repeat(4000) {
            val own = if (random.nextInt(4) == 0) Craft.FISHING else Craft.POWER
            val other = if (random.nextInt(3) == 0) Craft.entries.random(random) else Craft.POWER
            // Two vessels both engaged in fishing are left out: which steering rule binds them is argued.
            if (own == Craft.FISHING && other == Craft.FISHING) return@repeat
            val heading = when (wanted) {
                EncounterVerdict.HEAD_ON -> 180.0 + random.nextInt(-3, 4)
                EncounterVerdict.OVERTAKING -> random.nextInt(-30, 31).toDouble()
                else -> random.nextInt(0, 360).toDouble()
            }
            val ownSpeed = random.nextInt(6, 13).toDouble()
            val herSpeed = if (other == Craft.NUC) random.nextInt(1, 4).toDouble() else random.nextInt(3, 16).toDouble()
            val (bearing, range) = geometry(wrap(heading), ownSpeed, herSpeed, random.nextInt(12, 30).toDouble())
            if (range < 1.0 || range > 6.0) return@repeat
            val judged = judge(own, other, bearing, wrap(heading)) ?: return@repeat
            if (judged.first != wanted) return@repeat
            return Encounter(own, other, Math.round(bearing).toInt() % 360, Math.round(wrap(heading)).toInt() % 360,
                Math.round(range * 10) / 10.0, judged.first, judged.second)
        }
        return Encounter(Craft.POWER, Craft.POWER, 45, 270, 2.0, EncounterVerdict.GIVE_WAY_CROSSING, EncounterReason.CROSSING_STARBOARD)
    }
}
