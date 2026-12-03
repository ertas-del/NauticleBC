package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import kotlin.random.Random

/** The eight points a forecast wind blows from (meteorology.bc-marine-forecasts). */
enum class WindDir(@StringRes val word: Int) {
    N(R.string.dir_n), NE(R.string.dir_ne), E(R.string.dir_e), SE(R.string.dir_se),
    S(R.string.dir_s), SW(R.string.dir_sw), W(R.string.dir_w), NW(R.string.dir_nw),
}

/** Forecast time words and the hour each starts, counted from midnight today (24 = midnight tonight). */
enum class TimeTerm(@StringRes val word: Int, val startHour: Int) {
    MORNING(R.string.tt_morning, 6),
    AFTERNOON(R.string.tt_afternoon, 12),
    EVENING(R.string.tt_evening, 18),
    OVERNIGHT(R.string.tt_overnight, 24),
}

/** One wind in the forecast: from [from] at [low] to [high] knots (a single speed when they are equal). */
data class ForecastWind(val dir: WindDir, val low: Int, val high: Int) {
    val strongest: Int get() = high
}

/** A change later in the day, such as "increasing to northwest 30 this evening". */
data class WindChange(val term: TimeTerm, val wind: ForecastWind)

enum class WarningKind(@StringRes val label: Int) {
    NONE(R.string.warn_none),
    STRONG(R.string.warn_strong),
    GALE(R.string.warn_gale),
    STORM(R.string.warn_storm),
}

/** Areas where strong wind warnings are issued in season (meteorology.marine-warnings). */
enum class ForecastArea(@StringRes val label: Int, val strongWindArea: Boolean) {
    JOHNSTONE(R.string.area_johnstone, true),
    GEORGIA(R.string.area_georgia, true),
    QC_STRAIT(R.string.area_qc_strait, true),
    JUAN_DE_FUCA(R.string.area_jdf, true),
    HECATE(R.string.area_hecate, false),
    CENTRAL_COAST(R.string.area_central, false),
    WCVI_NORTH(R.string.area_wcvi_north, false),
}

enum class ForecastAsk { WARNING, WIND_AT }

data class ForecastProblem(
    val area: ForecastArea,
    val inSeason: Boolean,
    val month: Int,
    val day: Int,
    val start: ForecastWind,
    val changes: List<WindChange>,
    val ask: ForecastAsk,
    val askHour: Int,
    val warning: WarningKind,
    val windOptions: List<ForecastWind>,
    val windAnswer: ForecastWind,
)

object ForecastDrills {
    /** Mean wind decides the category (gusts never do); winds here stay under hurricane force. Strong wind only in season and in the listed areas. */
    fun warningFor(strongest: Int, area: ForecastArea, inSeason: Boolean): WarningKind = when {
        strongest >= 48 -> WarningKind.STORM
        strongest >= 34 -> WarningKind.GALE
        strongest >= 20 && area.strongWindArea && inSeason -> WarningKind.STRONG
        else -> WarningKind.NONE
    }

    /** Strong wind warnings run from March 20 to November 11. */
    fun inSeason(month: Int, day: Int): Boolean = when (month) {
        in 4..10 -> true
        3 -> day >= 20
        11 -> day <= 11
        else -> false
    }

    /** The wind at [hour]: the last change that has started, or the opening wind. Unchanged winds persist. */
    fun windAt(start: ForecastWind, changes: List<WindChange>, hour: Int): ForecastWind =
        changes.lastOrNull { it.term.startHour <= hour }?.wind ?: start

    private fun wind(random: Random, dir: WindDir, around: Int): ForecastWind {
        val lo = (around / 5) * 5
        return if (random.nextBoolean()) ForecastWind(dir, lo, lo) else ForecastWind(dir, lo, lo + 10)
    }

    fun next(random: Random): ForecastProblem {
        val area = ForecastArea.entries.random(random)
        val month = random.nextInt(1, 13)
        val day = random.nextInt(1, 29)
        val season = inSeason(month, day)
        val dir = WindDir.entries.random(random)
        val start = wind(random, dir, random.nextInt(5, 26))
        // Two or three changes in time order, each a real change (10 knots or a new direction).
        val terms = listOf(TimeTerm.MORNING, TimeTerm.AFTERNOON, TimeTerm.EVENING, TimeTerm.OVERNIGHT)
            .shuffled(random).take(random.nextInt(2, 4)).sortedBy { it.startHour }
        var last = start
        val changes = terms.map { t ->
            val turn = if (random.nextInt(3) == 0) WindDir.entries[(last.dir.ordinal + if (random.nextBoolean()) 2 else 6) % 8] else last.dir
            var speed: Int
            do { speed = random.nextInt(5, 46) } while (kotlin.math.abs(speed - last.low) < 10)
            val w = wind(random, turn, speed)
            last = w
            WindChange(t, w)
        }
        val strongest = (listOf(start) + changes.map { it.wind }).maxOf { it.strongest }
        val warning = warningFor(strongest, area, season)
        val ask = ForecastAsk.entries.random(random)
        val askHour = listOf(9, 14, 20, 22, 27).random(random)  // 27 = 3 a.m. tomorrow
        val answer = windAt(start, changes, askHour)
        val pool = (listOf(start) + changes.map { it.wind }).distinct().toMutableList()
        while (pool.size < 4) {
            val extra = wind(random, WindDir.entries.random(random), random.nextInt(5, 50))
            if (extra !in pool) pool += extra
        }
        val options = (listOf(answer) + pool.filter { it != answer }.shuffled(random).take(3)).shuffled(random)
        return ForecastProblem(area, season, month, day, start, changes, ask, askHour, warning, options, answer)
    }
}
