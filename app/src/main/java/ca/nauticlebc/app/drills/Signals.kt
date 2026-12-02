package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import kotlin.random.Random

/**
 * The International Code single-letter flags taught in seamanship.flags-and-single-letter-signals. R is left out
 * because that lesson has no sourced meaning for it. The drawing for each letter is in ui/SignalFlagDrawing.kt.
 */
enum class SignalFlag(val letter: Char, @StringRes val word: Int, @StringRes val meaning: Int, @StringRes val look: Int) {
    A('A', R.string.phon_a, R.string.flag_mean_a, R.string.flag_look_a),
    B('B', R.string.phon_b, R.string.flag_mean_b, R.string.flag_look_b),
    C('C', R.string.phon_c, R.string.flag_mean_c, R.string.flag_look_c),
    D('D', R.string.phon_d, R.string.flag_mean_d, R.string.flag_look_d),
    E('E', R.string.phon_e, R.string.flag_mean_e, R.string.flag_look_e),
    F('F', R.string.phon_f, R.string.flag_mean_f, R.string.flag_look_f),
    G('G', R.string.phon_g, R.string.flag_mean_g, R.string.flag_look_g),
    H('H', R.string.phon_h, R.string.flag_mean_h, R.string.flag_look_h),
    I('I', R.string.phon_i, R.string.flag_mean_i, R.string.flag_look_i),
    J('J', R.string.phon_j, R.string.flag_mean_j, R.string.flag_look_j),
    K('K', R.string.phon_k, R.string.flag_mean_k, R.string.flag_look_k),
    L('L', R.string.phon_l, R.string.flag_mean_l, R.string.flag_look_l),
    M('M', R.string.phon_m, R.string.flag_mean_m, R.string.flag_look_m),
    N('N', R.string.phon_n, R.string.flag_mean_n, R.string.flag_look_n),
    O('O', R.string.phon_o, R.string.flag_mean_o, R.string.flag_look_o),
    P('P', R.string.phon_p, R.string.flag_mean_p, R.string.flag_look_p),
    Q('Q', R.string.phon_q, R.string.flag_mean_q, R.string.flag_look_q),
    S('S', R.string.phon_s, R.string.flag_mean_s, R.string.flag_look_s),
    T('T', R.string.phon_t, R.string.flag_mean_t, R.string.flag_look_t),
    U('U', R.string.phon_u, R.string.flag_mean_u, R.string.flag_look_u),
    V('V', R.string.phon_v, R.string.flag_mean_v, R.string.flag_look_v),
    W('W', R.string.phon_w, R.string.flag_mean_w, R.string.flag_look_w),
    X('X', R.string.phon_x, R.string.flag_mean_x, R.string.flag_look_x),
    Y('Y', R.string.phon_y, R.string.flag_mean_y, R.string.flag_look_y),
    Z('Z', R.string.phon_z, R.string.flag_mean_z, R.string.flag_look_z),
}

enum class LightColour { WHITE, RED, GREEN }

/** One stretch of a light's cycle: lit or dark, for a number of seconds. */
data class LightStep(val on: Boolean, val seconds: Double)

/**
 * Light rhythms from seamanship.light-characteristics and seamanship.buoyage-cardinal-and-other-marks. Each list
 * of steps adds up to exactly one period. Nothing flashes faster than twice a second.
 */
enum class LightRhythm(
    @StringRes val label: Int,
    @StringRes val explain: Int,
    val colour: LightColour,
    val steps: List<LightStep>,
) {
    FIXED(R.string.light_f, R.string.light_f_explain, LightColour.WHITE, listOf(on(1.0))),
    FLASH_5(R.string.light_fl5, R.string.light_fl5_explain, LightColour.WHITE, listOf(on(0.5), off(4.5))),
    FLASH_RED_4(R.string.light_flr4, R.string.light_flr4_explain, LightColour.RED, listOf(on(0.5), off(3.5))),
    FLASH_GREEN_4(R.string.light_flg4, R.string.light_flg4_explain, LightColour.GREEN, listOf(on(0.5), off(3.5))),
    GROUP_2(R.string.light_fl2, R.string.light_fl2_explain, LightColour.WHITE, listOf(on(0.5), off(1.0), on(0.5), off(8.0))),
    COMPOSITE(
        R.string.light_fl21, R.string.light_fl21_explain, LightColour.WHITE,
        listOf(on(0.5), off(0.7), on(0.5), off(1.5), on(0.5), off(6.3)),
    ),
    LONG_FLASH(R.string.light_lfl, R.string.light_lfl_explain, LightColour.WHITE, listOf(on(2.0), off(8.0))),
    OCCULTING(R.string.light_oc, R.string.light_oc_explain, LightColour.WHITE, listOf(on(3.0), off(1.0))),
    ISOPHASE(R.string.light_iso, R.string.light_iso_explain, LightColour.WHITE, listOf(on(2.0), off(2.0))),
    QUICK(R.string.light_q, R.string.light_q_explain, LightColour.WHITE, listOf(on(0.4), off(0.6))),
    VERY_QUICK(R.string.light_vq, R.string.light_vq_explain, LightColour.WHITE, listOf(on(0.25), off(0.25))),
    EAST(R.string.light_q3, R.string.light_q3_explain, LightColour.WHITE, quick(3) + off(7.0)),
    SOUTH(R.string.light_q6, R.string.light_q6_explain, LightColour.WHITE, quick(6) + on(2.0) + off(7.0)),
    WEST(R.string.light_q9, R.string.light_q9_explain, LightColour.WHITE, quick(9) + off(6.0)),
    MORSE_A(R.string.light_moa, R.string.light_moa_explain, LightColour.WHITE, listOf(on(0.5), off(0.5), on(1.5), off(5.5))),
    ;

    val periodSeconds: Double get() = steps.sumOf { it.seconds }
    val steady: Boolean get() = steps.all { it.on }
}

private fun on(s: Double) = LightStep(true, s)
private fun off(s: Double) = LightStep(false, s)
private fun quick(n: Int) = List(n) { listOf(on(0.4), off(0.6)) }.flatten()

/** The parts of a MAYDAY, in the order the RAMN gives them (radio.distress-urgency-safety). */
enum class MaydayPart(@StringRes val label: Int) {
    MAYDAY_3(R.string.mayday_part_mayday3),
    THIS_IS(R.string.mayday_part_this_is),
    NAME_3(R.string.mayday_part_name3),
    CALL_SIGN(R.string.mayday_part_call_sign),
    MAYDAY_1(R.string.mayday_part_mayday1),
    NAME_1(R.string.mayday_part_name1),
    POSITION(R.string.mayday_part_position),
    NATURE(R.string.mayday_part_nature),
    ASSISTANCE(R.string.mayday_part_help),
    OTHER(R.string.mayday_part_other),
    OVER(R.string.mayday_part_over),
}

/** An invented emergency to build a call for. All names and places are made up for practice. */
enum class MaydayScenario(
    @StringRes val brief: Int,
    @StringRes val vessel: Int,
    @StringRes val position: Int,
    @StringRes val nature: Int,
    @StringRes val help: Int,
    @StringRes val other: Int,
) {
    FLOODING(R.string.mayday_s1_brief, R.string.mayday_s1_name, R.string.mayday_s1_pos, R.string.mayday_s1_nature, R.string.mayday_s1_help, R.string.mayday_s1_other),
    FIRE(R.string.mayday_s2_brief, R.string.mayday_s2_name, R.string.mayday_s2_pos, R.string.mayday_s2_nature, R.string.mayday_s2_help, R.string.mayday_s2_other),
    HOLED(R.string.mayday_s3_brief, R.string.mayday_s3_name, R.string.mayday_s3_pos, R.string.mayday_s3_nature, R.string.mayday_s3_help, R.string.mayday_s3_other),
    AGROUND(R.string.mayday_s4_brief, R.string.mayday_s4_name, R.string.mayday_s4_pos, R.string.mayday_s4_nature, R.string.mayday_s4_help, R.string.mayday_s4_other),
}

/** Building the call one part at a time. Pure state, so the rules can be tested. */
data class MaydayBuild(val placed: List<MaydayPart> = emptyList(), val slips: Int = 0) {
    val next: MaydayPart? get() = MaydayPart.entries.getOrNull(placed.size)
    val done: Boolean get() = next == null

    /** Places [part] if it is the next one; otherwise counts a slip and leaves the call as it was. */
    fun tap(part: MaydayPart): MaydayBuild = if (part == next) copy(placed = placed + part) else copy(slips = slips + 1)
}

/** A multiple-choice round: one right answer and three others, in random order. */
data class Choices<T>(val answer: T, val options: List<T>)

object SignalDrills {
    fun <T> choices(all: List<T>, answer: T, random: Random, prefer: (T) -> Boolean = { true }): Choices<T> {
        val others = all.filter { it != answer }.shuffled(random)
        val picked = (others.filter(prefer) + others.filterNot(prefer)).take(3)
        return Choices(answer, (picked + answer).shuffled(random))
    }

    fun flagRound(random: Random): Choices<SignalFlag> =
        choices(SignalFlag.entries, SignalFlag.entries.random(random), random)

    /**
     * Prefers wrong answers of the same kind (white with white, coloured with coloured), so the choice turns on
     * rhythm and period rather than colour alone.
     */
    fun lightRound(random: Random): Choices<LightRhythm> {
        val answer = LightRhythm.entries.random(random)
        val white = answer.colour == LightColour.WHITE
        return choices(LightRhythm.entries, answer, random) { (it.colour == LightColour.WHITE) == white }
    }
}
