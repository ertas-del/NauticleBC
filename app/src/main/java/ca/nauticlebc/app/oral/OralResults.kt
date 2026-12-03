package ca.nauticlebc.app.oral

import android.content.Context

/**
 * The learner's best mark on each oral scenario, and whether they have ever passed it. Kept with the study
 * progress, so it travels with the account. Keys: "best.<scenario id>" (Int, per cent) and "pass.<scenario id>".
 */
class OralResultStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun best(scenarioId: String): Int? =
        if (prefs.contains(BEST + scenarioId)) prefs.getInt(BEST + scenarioId, 0) else null

    fun passed(scenarioId: String): Boolean = prefs.getBoolean(PASS + scenarioId, false)

    /** Keeps the better mark, and a pass once earned stays earned. */
    fun record(scenarioId: String, result: ScenarioScoring.Result) {
        val old = best(scenarioId)
        prefs.edit().apply {
            if (old == null || result.percent > old) putInt(BEST + scenarioId, result.percent)
            if (result.pass) putBoolean(PASS + scenarioId, true)
        }.apply()
    }

    companion object {
        const val FILE = "oral_practice"
        const val BEST = "best."
        const val PASS = "pass."
    }
}
