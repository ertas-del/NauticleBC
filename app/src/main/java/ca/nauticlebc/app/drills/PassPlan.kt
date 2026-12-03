package ca.nauticlebc.app.drills

import kotlin.random.Random

/**
 * Timing a tidal pass (tides.tides-08-planning-a-pass): the current table gives slack in standard time; correct to
 * the clock, take off the early-arrival margin, then take off the time to get there. The wrong choices are the
 * usual slips: forgetting daylight time, taking the hour off instead of adding it, and forgetting the margin.
 */
data class PassPlan(
    val slackPst: Int,          // minutes after midnight, standard time
    val daylight: Boolean,
    val marginMinutes: Int,
    val distanceTenths: Int,    // nautical miles × 10
    val speed: Int,             // knots made good
    val travelMinutes: Int,
    val answer: Int,            // departure, minutes after midnight, clock time
    val choices: List<Int>,
) {
    val slackClock: Int get() = slackPst + if (daylight) 60 else 0
    val arrive: Int get() = slackClock - marginMinutes
}

object PassPlans {
    fun clock(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        return "%02d:%02d".format(m / 60, m % 60)
    }

    fun next(random: Random): PassPlan {
        while (true) {
            val slack = random.nextInt(9 * 12, 19 * 12) * 5            // 09:00 to 18:55 standard time
            val daylight = random.nextBoolean()
            val margin = listOf(15, 20, 30).random(random)
            val speed = random.nextInt(6, 11)
            // Pick a travel time that makes a clean distance: speed × minutes ÷ 60 to one decimal.
            val travel = (random.nextInt(6, 26) * 6)                   // 36 minutes to 2.5 hours
            val tenths = speed * travel / 6
            val answer = slack + (if (daylight) 60 else 0) - margin - travel
            val noDst = slack - margin - travel
            val wrongDst = slack - (if (daylight) 60 else 0) - margin - travel
            val noMargin = slack + (if (daylight) 60 else 0) - travel
            val slips = (listOf(noDst, wrongDst, noMargin) + listOf(answer - 60, answer + 60, answer - margin)).distinct()
                .filter { it != answer }.take(3)
            if (slips.size < 3) continue
            val choices = (slips + answer).shuffled(random)
            return PassPlan(slack, daylight, margin, tenths, speed, travel, answer, choices)
        }
    }
}
