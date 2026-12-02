package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import kotlin.random.Random

/** Which way the other vessel is pointing, as you see her. */
enum class Aspect(@StringRes val label: Int) {
    AHEAD(R.string.aspect_ahead),
    STARBOARD(R.string.aspect_starboard),
    PORT(R.string.aspect_port),
    ASTERN(R.string.aspect_astern),
}

enum class NavLightColour { WHITE, RED, GREEN, YELLOW }

/** Where a light shows. MASTHEAD and SIDE arcs are forward; STERN arcs aft; ALL_ROUND everywhere. */
enum class Arc { MASTHEAD, STARBOARD_SIDE, PORT_SIDE, STERN, ALL_ROUND }

/**
 * One light on the vessel. [x] runs from aft (-) to forward (+) along the hull; [y] is height, 0 at the water.
 * Sidelights carry a small sideways offset so that, head-on, green shows on the viewer's left and red on the right.
 */
data class NavLight(val colour: NavLightColour, val arc: Arc, val x: Float, val y: Float)

/** A light as it appears on screen: across from -1 (left) to 1 (right), and up from 0 to 1. */
data class SeenLight(val colour: NavLightColour, val across: Float, val up: Float)

private fun mast1() = NavLight(NavLightColour.WHITE, Arc.MASTHEAD, 0.30f, 0.50f)
private fun mast2() = NavLight(NavLightColour.WHITE, Arc.MASTHEAD, -0.20f, 0.66f)
private fun sides() = listOf(
    NavLight(NavLightColour.GREEN, Arc.STARBOARD_SIDE, 0.10f, 0.30f),
    NavLight(NavLightColour.RED, Arc.PORT_SIDE, 0.10f, 0.30f),
)
private fun stern() = NavLight(NavLightColour.WHITE, Arc.STERN, -0.45f, 0.24f)
private fun round(c: NavLightColour, y: Float, x: Float = 0.05f) = NavLight(c, Arc.ALL_ROUND, x, y)

/**
 * Night lights for each status, from colregs rules 23 to 27, 29 and 30. Vessels under 50 m unless stated.
 * Rule 28 (constrained by draught) is left out: in Canadian harbours and inland waters it may not be shown.
 */
enum class VesselLights(@StringRes val label: Int, @StringRes val explain: Int, val lights: List<NavLight>) {
    POWER(R.string.vl_power, R.string.vl_power_explain, listOf(mast1()) + sides() + stern()),
    POWER_LONG(R.string.vl_power_long, R.string.vl_power_long_explain, listOf(mast1(), mast2()) + sides() + stern()),
    SAILING(R.string.vl_sailing, R.string.vl_sailing_explain, sides() + stern()),
    ANCHOR(R.string.vl_anchor, R.string.vl_anchor_explain, listOf(round(NavLightColour.WHITE, 0.62f, 0.30f))),
    NUC_STOPPED(R.string.vl_nuc_stopped, R.string.vl_nuc_stopped_explain, listOf(round(NavLightColour.RED, 0.84f), round(NavLightColour.RED, 0.74f))),
    NUC_WAY(R.string.vl_nuc_way, R.string.vl_nuc_way_explain, listOf(round(NavLightColour.RED, 0.84f), round(NavLightColour.RED, 0.74f)) + sides() + stern()),
    RAM(
        R.string.vl_ram, R.string.vl_ram_explain,
        listOf(round(NavLightColour.RED, 0.90f), round(NavLightColour.WHITE, 0.80f), round(NavLightColour.RED, 0.70f), mast1()) + sides() + stern(),
    ),
    TRAWLING(R.string.vl_trawling, R.string.vl_trawling_explain, listOf(round(NavLightColour.GREEN, 0.84f), round(NavLightColour.WHITE, 0.74f)) + sides() + stern()),
    FISHING(R.string.vl_fishing, R.string.vl_fishing_explain, listOf(round(NavLightColour.RED, 0.84f), round(NavLightColour.WHITE, 0.74f)) + sides() + stern()),
    TOWING(
        R.string.vl_towing, R.string.vl_towing_explain,
        listOf(mast1(), NavLight(NavLightColour.WHITE, Arc.MASTHEAD, 0.30f, 0.60f)) + sides() + stern() +
            NavLight(NavLightColour.YELLOW, Arc.STERN, -0.45f, 0.34f),
    ),
    AGROUND(
        R.string.vl_aground, R.string.vl_aground_explain,
        listOf(round(NavLightColour.WHITE, 0.62f, 0.30f), round(NavLightColour.RED, 0.84f), round(NavLightColour.RED, 0.74f)),
    ),
    PILOT(R.string.vl_pilot, R.string.vl_pilot_explain, listOf(round(NavLightColour.WHITE, 0.84f), round(NavLightColour.RED, 0.74f)) + sides() + stern()),
    ;

    /** The lights you would see from [aspect], placed on screen. */
    fun seenFrom(aspect: Aspect): List<SeenLight> = lights.mapNotNull { l ->
        val shows = when (l.arc) {
            Arc.ALL_ROUND -> true
            Arc.MASTHEAD -> aspect != Aspect.ASTERN
            Arc.STARBOARD_SIDE -> aspect == Aspect.AHEAD || aspect == Aspect.STARBOARD
            Arc.PORT_SIDE -> aspect == Aspect.AHEAD || aspect == Aspect.PORT
            Arc.STERN -> aspect == Aspect.ASTERN
        }
        if (!shows) return@mapNotNull null
        val across = when (aspect) {
            Aspect.STARBOARD -> l.x
            Aspect.PORT -> -l.x
            Aspect.AHEAD -> when (l.arc) {
                Arc.STARBOARD_SIDE -> -0.12f
                Arc.PORT_SIDE -> 0.12f
                else -> 0f
            }
            Aspect.ASTERN -> 0f
        }
        SeenLight(l.colour, across, l.y)
    }.distinct()

    /** What the screen shows, for telling apart two statuses that would look the same. */
    fun signature(aspect: Aspect): Set<SeenLight> = seenFrom(aspect).toSet()
}

/** Day shapes from rules 24, 25, 26, 27 and 30, hung in a vertical line from top to bottom. */
enum class Shape { BALL, DIAMOND, CONE_UP, CONE_DOWN }

enum class VesselShapes(@StringRes val label: Int, @StringRes val explain: Int, val shapes: List<Shape>) {
    ANCHOR(R.string.vs_anchor, R.string.vs_anchor_explain, listOf(Shape.BALL)),
    NUC(R.string.vs_nuc, R.string.vs_nuc_explain, listOf(Shape.BALL, Shape.BALL)),
    RAM(R.string.vs_ram, R.string.vs_ram_explain, listOf(Shape.BALL, Shape.DIAMOND, Shape.BALL)),
    FISHING(R.string.vs_fishing, R.string.vs_fishing_explain, listOf(Shape.CONE_DOWN, Shape.CONE_UP)),
    AGROUND(R.string.vs_aground, R.string.vs_aground_explain, listOf(Shape.BALL, Shape.BALL, Shape.BALL)),
    MOTOR_SAILING(R.string.vs_motor_sailing, R.string.vs_motor_sailing_explain, listOf(Shape.CONE_DOWN)),
    LONG_TOW(R.string.vs_long_tow, R.string.vs_long_tow_explain, listOf(Shape.DIAMOND)),
}

data class LightsRound(val aspect: Aspect, val choices: Choices<VesselLights>)

object VesselDrills {
    /** Aspects from which no other status looks the same, so the answer can be worked out. */
    fun clearAspects(v: VesselLights): List<Aspect> = Aspect.entries.filter { a ->
        VesselLights.entries.none { it != v && it.signature(a) == v.signature(a) }
    }

    fun lightsRound(random: Random): LightsRound {
        val answer = VesselLights.entries.filter { clearAspects(it).isNotEmpty() }.random(random)
        val aspect = clearAspects(answer).random(random)
        return LightsRound(aspect, SignalDrills.choices(VesselLights.entries, answer, random))
    }

    fun shapesRound(random: Random): Choices<VesselShapes> =
        SignalDrills.choices(VesselShapes.entries, VesselShapes.entries.random(random), random)
}
