package ca.nauticlebc.app.drills

import android.content.Context
import androidx.annotation.StringRes
import ca.nauticlebc.app.R

/**
 * The knots from seamanship.knots-bends-hitches that an examiner is most likely to ask a small-vessel candidate to
 * tie, each with its job and a link to its animation on Animated Knots (linked, not copied, as the plan says).
 */
/** [lesson] is the knot's step-by-step page in the Knots module. */
enum class Knot(@StringRes val label: Int, @StringRes val job: Int, val animation: String, val lesson: String) {
    BOWLINE(R.string.knot_bowline, R.string.knot_bowline_job, "https://www.animatedknots.com/bowline-knot", "knots.bowline"),
    BOWLINE_BIGHT(R.string.knot_bowline_bight, R.string.knot_bowline_bight_job, "https://www.animatedknots.com/bowline-on-a-bight-knot", "knots.bowline-on-a-bight"),
    CLOVE(R.string.knot_clove, R.string.knot_clove_job, "https://www.animatedknots.com/clove-hitch-knot-rope-end", "knots.clove-hitch"),
    ROUND_TURN(R.string.knot_round_turn, R.string.knot_round_turn_job, "https://www.animatedknots.com/round-turn-two-half-hitches-knot", "knots.round-turn-two-half-hitches"),
    ROLLING(R.string.knot_rolling, R.string.knot_rolling_job, "https://www.animatedknots.com/rolling-hitch-knot", "knots.rolling-hitch"),
    SHEET_BEND(R.string.knot_sheet_bend, R.string.knot_sheet_bend_job, "https://www.animatedknots.com/sheet-bend-knot", "knots.sheet-bend"),
    REEF(R.string.knot_reef, R.string.knot_reef_job, "https://www.animatedknots.com/square-knot", "knots.reef-knot"),
    FIGURE_EIGHT(R.string.knot_figure_eight, R.string.knot_figure_eight_job, "https://www.animatedknots.com/figure-8-knot", "knots.figure-of-eight"),
    TIMBER(R.string.knot_timber, R.string.knot_timber_job, "https://www.animatedknots.com/timber-hitch-knot", "knots.timber-hitch"),
    SHEEPSHANK(R.string.knot_sheepshank, R.string.knot_sheepshank_job, "https://www.animatedknots.com/sheepshank-knot", "knots.sheepshank"),
    FISHERMANS_BEND(R.string.knot_fishermans_bend, R.string.knot_fishermans_bend_job, "https://www.animatedknots.com/anchor-hitch-knot", "knots.fishermans-bend"),
    CLEAT(R.string.knot_cleat, R.string.knot_cleat_job, "https://www.animatedknots.com/cleat-hitch-knot-dock-line", "knots.cleat-hitch"),
}

/** How well the learner can tie a knot, by their own judgement. */
enum class KnotSkill(@StringRes val label: Int) {
    NOT_YET(R.string.knot_skill_not_yet),
    WITH_HELP(R.string.knot_skill_with_help),
    BLIND(R.string.knot_skill_blind),
}

/** Stored with the study progress, so it travels with the account. */
class KnotStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun get(knot: Knot): KnotSkill = KnotSkill.entries.getOrElse(prefs.getInt(key(knot), 0)) { KnotSkill.NOT_YET }

    fun set(knot: Knot, skill: KnotSkill) {
        prefs.edit().putInt(key(knot), skill.ordinal).apply()
    }

    private fun key(knot: Knot) = "knot." + knot.name.lowercase()

    companion object {
        const val FILE = "knot_practice"
    }
}
