package ca.nauticlebc.app.drills

import androidx.annotation.StringRes
import ca.nauticlebc.app.R
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.random.Random

/** A value slotted into a drill string. Direction and operation words come from string resources at display time. */
sealed interface DrillArg {
    data class Num(val value: Number) : DrillArg
    data class Str(val value: String) : DrillArg
    data class Dir(val east: Boolean) : DrillArg
    data class Op(val add: Boolean) : DrillArg
}

/** A string resource and its arguments, so no user-facing English lives in code. */
data class DrillText(@StringRes val res: Int, val args: List<DrillArg> = emptyList())

enum class DrillKind(@StringRes val label: Int) {
    TrueToCompass(R.string.drill_kind_true_to_compass),
    CompassToTrue(R.string.drill_kind_compass_to_true),
    DepthAndClearance(R.string.drill_kind_depth),
    DryingRock(R.string.drill_kind_rock),
    RuleOfTwelfths(R.string.drill_kind_twelfths),
    SpeedDistanceTime(R.string.drill_kind_sdt),
    Stability(R.string.drill_kind_stability),
    LightRange(R.string.drill_kind_light_range),
    CourseMadeGood(R.string.drill_kind_cmg),
    AngleOnTheBow(R.string.drill_kind_bow_angle),
}

/** One generated question with its answer and the working shown after the learner checks. */
data class Drill(
    val kind: DrillKind,
    val prompt: DrillText,
    val answer: Double,
    val tolerance: Double,
    val circular: Boolean,
    @StringRes val unit: Int,
    val steps: List<DrillText>,
) {
    fun isCorrect(input: Double): Boolean {
        var diff = abs(input - answer)
        if (circular) {
            diff = diff % 360.0
            diff = minOf(diff, 360.0 - diff)
        }
        return diff <= tolerance + 1e-9
    }
}

/**
 * Random practice sums that need no chart: compass conversion, depth and clearance, drying rocks, the rule of
 * twelfths and speed, distance and time. All numbers are invented. The same seed always gives the same question.
 */
object Drills {
    private val TWELFTHS_CUMULATIVE = intArrayOf(0, 1, 3, 6, 9, 11, 12)

    fun forSeed(kind: DrillKind?, seed: Long): Drill {
        val random = Random(seed)
        val chosen = kind ?: DrillKind.entries[random.nextInt(DrillKind.entries.size)]
        return generate(chosen, random)
    }

    fun generate(kind: DrillKind, random: Random): Drill = when (kind) {
        DrillKind.TrueToCompass -> trueToCompass(random)
        DrillKind.CompassToTrue -> compassToTrue(random)
        DrillKind.DepthAndClearance -> depthAndClearance(random)
        DrillKind.DryingRock -> dryingRock(random)
        DrillKind.RuleOfTwelfths -> ruleOfTwelfths(random)
        DrillKind.SpeedDistanceTime -> speedDistanceTime(random)
        DrillKind.Stability -> stability(random)
        DrillKind.LightRange -> lightRange(random)
        DrillKind.CourseMadeGood -> courseMadeGood(random)
        DrillKind.AngleOnTheBow -> angleOnTheBow(random)
    }

    private fun wrap(v: Int): Int = ((v % 360) + 360) % 360

    private fun num(v: Number) = DrillArg.Num(v)

    private fun trueToCompass(random: Random): Drill {
        val t = random.nextInt(0, 360)
        val vDeg = random.nextInt(1, 26)
        val vEast = random.nextBoolean()
        val dDeg = random.nextInt(0, 9)
        val dEast = random.nextBoolean()
        val rawMag = t - (if (vEast) vDeg else -vDeg)
        val mag = wrap(rawMag)
        val rawComp = mag - (if (dEast) dDeg else -dDeg)
        val comp = wrap(rawComp)
        val steps = mutableListOf(
            DrillText(R.string.drill_step_down_memory),
            DrillText(R.string.drill_step_true_to_magnetic, listOf(num(vDeg), DrillArg.Dir(vEast), DrillArg.Op(add = !vEast), num(mag))),
            DrillText(R.string.drill_step_magnetic_to_compass, listOf(num(dDeg), DrillArg.Dir(dEast), DrillArg.Op(add = !dEast), num(comp))),
        )
        if (rawMag !in 0..359 || rawComp !in 0..359) steps += DrillText(R.string.drill_step_wrap)
        return Drill(
            DrillKind.TrueToCompass,
            DrillText(R.string.drill_prompt_true_to_compass, listOf(num(t), num(vDeg), DrillArg.Dir(vEast), num(dDeg), DrillArg.Dir(dEast))),
            comp.toDouble(), 0.5, true, R.string.drill_unit_degrees, steps,
        )
    }

    private fun compassToTrue(random: Random): Drill {
        val c = random.nextInt(0, 360)
        val dDeg = random.nextInt(0, 9)
        val dEast = random.nextBoolean()
        val vDeg = random.nextInt(1, 26)
        val vEast = random.nextBoolean()
        val rawMag = c + (if (dEast) dDeg else -dDeg)
        val mag = wrap(rawMag)
        val rawTrue = mag + (if (vEast) vDeg else -vDeg)
        val tru = wrap(rawTrue)
        val steps = mutableListOf(
            DrillText(R.string.drill_step_up_memory),
            DrillText(R.string.drill_step_compass_to_magnetic, listOf(num(dDeg), DrillArg.Dir(dEast), DrillArg.Op(add = dEast), num(mag))),
            DrillText(R.string.drill_step_magnetic_to_true, listOf(num(vDeg), DrillArg.Dir(vEast), DrillArg.Op(add = vEast), num(tru))),
        )
        if (rawMag !in 0..359 || rawTrue !in 0..359) steps += DrillText(R.string.drill_step_wrap)
        return Drill(
            DrillKind.CompassToTrue,
            DrillText(R.string.drill_prompt_compass_to_true, listOf(num(c), num(dDeg), DrillArg.Dir(dEast), num(vDeg), DrillArg.Dir(vEast))),
            tru.toDouble(), 0.5, true, R.string.drill_unit_degrees, steps,
        )
    }

    private fun depthAndClearance(random: Random): Drill {
        val charted = random.nextInt(20, 121)  // tenths of a metre
        val tide = random.nextInt(2, 51)
        // Keep at least half a metre under the keel so the answer is never negative.
        val draught = random.nextInt(8, minOf(30, charted + tide - 5) + 1)
        val depth = charted + tide
        val clearance = depth - draught
        return Drill(
            DrillKind.DepthAndClearance,
            DrillText(R.string.drill_prompt_depth, listOf(num(charted / 10.0), num(tide / 10.0), num(draught / 10.0))),
            clearance / 10.0, 0.05, false, R.string.drill_unit_metres,
            listOf(
                DrillText(R.string.drill_step_depth, listOf(num(charted / 10.0), num(tide / 10.0), num(depth / 10.0))),
                DrillText(R.string.drill_step_clearance, listOf(num(depth / 10.0), num(draught / 10.0), num(clearance / 10.0))),
            ),
        )
    }

    private fun dryingRock(random: Random): Drill {
        val drying = random.nextInt(5, 31)
        val tide = drying + random.nextInt(1, 31)
        val over = tide - drying
        return Drill(
            DrillKind.DryingRock,
            DrillText(R.string.drill_prompt_rock, listOf(num(drying / 10.0), num(tide / 10.0))),
            over / 10.0, 0.05, false, R.string.drill_unit_metres,
            listOf(
                DrillText(R.string.drill_step_rock, listOf(num(tide / 10.0), num(drying / 10.0), num(over / 10.0))),
                DrillText(R.string.drill_step_rock_showing),
            ),
        )
    }

    private fun ruleOfTwelfths(random: Random): Drill {
        val lowH = random.nextInt(2, 16)               // tenths of a metre
        val rangeUnits = random.nextInt(4, 9)          // range = 0.6 m x units, so every twelfth is a clean 0.05 step
        val rangeTenths = rangeUnits * 6
        val highH = lowH + rangeTenths
        val lwHour = random.nextInt(3, 10)
        val k = random.nextInt(1, 6)
        val cumulative = TWELFTHS_CUMULATIVE[k]
        val riseHundredths = rangeUnits * 5 * cumulative   // 0.05 m x units x twelfths
        val heightHundredths = lowH * 10 + riseHundredths
        return Drill(
            DrillKind.RuleOfTwelfths,
            DrillText(
                R.string.drill_prompt_twelfths,
                listOf(DrillArg.Str(hour(lwHour)), num(lowH / 10.0), DrillArg.Str(hour(lwHour + 6)), num(highH / 10.0), DrillArg.Str(hour(lwHour + k))),
            ),
            heightHundredths / 100.0, 0.05, false, R.string.drill_unit_metres,
            listOf(
                DrillText(R.string.drill_step_range, listOf(num(highH / 10.0), num(lowH / 10.0), num(rangeTenths / 10.0))),
                DrillText(R.string.drill_step_twelfths, listOf(num(k), num(cumulative))),
                DrillText(R.string.drill_step_rise, listOf(num(rangeTenths / 10.0), num(cumulative), num(riseHundredths / 100.0))),
                DrillText(R.string.drill_step_height, listOf(num(lowH / 10.0), num(riseHundredths / 100.0), num(heightHundredths / 100.0))),
            ),
        )
    }

    private fun hour(h: Int) = "%02d:00".format(h)

    private fun plain(v: Double): String =
        BigDecimal(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private val MINUTES = intArrayOf(30, 36, 45, 48, 54, 60, 72, 90, 120)

    private fun speedDistanceTime(random: Random): Drill {
        val speed = random.nextInt(4, 13)
        val minutes = MINUTES[random.nextInt(MINUTES.size)]
        val hours = minutes / 60.0
        val distance = speed * minutes / 60.0
        return when (random.nextInt(3)) {
            0 -> Drill(
                DrillKind.SpeedDistanceTime,
                DrillText(R.string.drill_prompt_sdt_distance, listOf(DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()))),
                distance, 0.05, false, R.string.drill_unit_nm,
                listOf(
                    DrillText(R.string.drill_step_sdt_time, listOf(DrillArg.Str(minutes.toString()), DrillArg.Str(plain(hours)))),
                    DrillText(R.string.drill_step_sdt_distance, listOf(DrillArg.Str(speed.toString()), DrillArg.Str(plain(hours)), DrillArg.Str(plain(distance)))),
                ),
            )
            1 -> Drill(
                DrillKind.SpeedDistanceTime,
                DrillText(R.string.drill_prompt_sdt_time, listOf(DrillArg.Str(plain(distance)), DrillArg.Str(speed.toString()))),
                minutes.toDouble(), 1.0, false, R.string.drill_unit_minutes,
                listOf(
                    DrillText(R.string.drill_step_sdt_hours, listOf(DrillArg.Str(plain(distance)), DrillArg.Str(speed.toString()), DrillArg.Str(plain(hours)))),
                    DrillText(R.string.drill_step_sdt_minutes, listOf(DrillArg.Str(plain(hours)), DrillArg.Str(minutes.toString()))),
                ),
            )
            else -> Drill(
                DrillKind.SpeedDistanceTime,
                DrillText(R.string.drill_prompt_sdt_speed, listOf(DrillArg.Str(plain(distance)), DrillArg.Str(minutes.toString()))),
                speed.toDouble(), 0.05, false, R.string.drill_unit_knots,
                listOf(
                    DrillText(R.string.drill_step_sdt_time, listOf(DrillArg.Str(minutes.toString()), DrillArg.Str(plain(hours)))),
                    DrillText(R.string.drill_step_sdt_speed, listOf(DrillArg.Str(plain(distance)), DrillArg.Str(plain(hours)), DrillArg.Str(speed.toString()))),
                ),
            )
        }
    }

    /**
     * Distance off a light as it first rises or just dips, from chartwork.distance-off-lights:
     * 2.08 x (square root of the light's height + square root of the eye's height), heights in metres.
     */
    private fun lightRange(random: Random): Drill {
        val light = random.nextInt(8, 61)
        val eye = random.nextInt(2, 16)
        val a = kotlin.math.sqrt(light.toDouble())
        val b = kotlin.math.sqrt(eye.toDouble())
        val d = 2.08 * (a + b)
        val answer = BigDecimal(d).setScale(1, RoundingMode.HALF_UP).toDouble()
        return Drill(
            DrillKind.LightRange,
            DrillText(R.string.drill_prompt_light_range, listOf(DrillArg.Str(light.toString()), DrillArg.Str(eye.toString()))),
            answer, 0.15, false, R.string.drill_unit_nm,
            listOf(
                DrillText(R.string.drill_step_light_roots, listOf(DrillArg.Str(light.toString()), s(a), DrillArg.Str(eye.toString()), s(b))),
                DrillText(R.string.drill_step_light_range, listOf(s(a + b), DrillArg.Str(plain(answer)))),
            ),
        )
    }

    /**
     * Course and speed made good from the heading and speed through the water plus the current, from
     * chartwork.set-and-drift: add one hour of each as vectors.
     */
    private fun courseMadeGood(random: Random): Drill {
        val heading = random.nextInt(0, 72) * 5
        val speed = random.nextInt(5, 11)
        var set = random.nextInt(0, 36) * 10
        if (set == heading || set == wrap(heading + 180)) set = wrap(set + 40)
        val rate = random.nextInt(1, 7) * 0.5
        val hr = Math.toRadians(heading.toDouble())
        val sr = Math.toRadians(set.toDouble())
        val e1 = speed * kotlin.math.sin(hr)
        val n1 = speed * kotlin.math.cos(hr)
        val e2 = rate * kotlin.math.sin(sr)
        val n2 = rate * kotlin.math.cos(sr)
        val e = e1 + e2
        val n = n1 + n2
        val cmg = wrap(Math.round(Math.toDegrees(kotlin.math.atan2(e, n))).toInt())
        val smg = BigDecimal(kotlin.math.hypot(e, n)).setScale(1, RoundingMode.HALF_UP).toDouble()
        val askSpeed = random.nextBoolean()
        val steps = listOf(
            DrillText(R.string.drill_step_cmg_draw, listOf(DrillArg.Str(heading.toString()), DrillArg.Str(speed.toString()), DrillArg.Str(set.toString()), s(rate))),
            DrillText(R.string.drill_step_cmg_parts, listOf(s(e1), s(n1), s(e2), s(n2))),
            DrillText(R.string.drill_step_cmg_result, listOf(s(e), s(n), DrillArg.Str(cmg.toString().padStart(3, '0')), DrillArg.Str(plain(smg)))),
        )
        return if (askSpeed) {
            Drill(
                DrillKind.CourseMadeGood,
                DrillText(R.string.drill_prompt_smg, listOf(DrillArg.Str(heading.toString().padStart(3, '0')), DrillArg.Str(speed.toString()), DrillArg.Str(set.toString().padStart(3, '0')), s(rate))),
                smg, 0.2, false, R.string.drill_unit_knots, steps,
            )
        } else {
            Drill(
                DrillKind.CourseMadeGood,
                DrillText(R.string.drill_prompt_cmg, listOf(DrillArg.Str(heading.toString().padStart(3, '0')), DrillArg.Str(speed.toString()), DrillArg.Str(set.toString().padStart(3, '0')), s(rate))),
                cmg.toDouble(), 2.0, true, R.string.drill_unit_degrees, steps,
            )
        }
    }

    private val BOW_ANGLES = intArrayOf(20, 25, 30, 35, 40)

    /**
     * Distance off without a plot, from chartwork.running-fix: when the angle on the bow doubles, the run equals
     * the distance off at the second bearing, and the distance abeam is that times the sine of the second angle.
     * The four-point bearing (45° then abeam) gives the distance abeam as the run.
     */
    private fun angleOnTheBow(random: Random): Drill {
        val speed = random.nextInt(5, 13)
        val minutes = MINUTES[random.nextInt(MINUTES.size)] / 3 // 10 to 40 minutes
        val run = speed * minutes / 60.0
        return when (random.nextInt(3)) {
            0 -> Drill(
                DrillKind.AngleOnTheBow,
                DrillText(R.string.drill_prompt_four_point, listOf(DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()))),
                round2(run), 0.05, false, R.string.drill_unit_nm,
                listOf(
                    DrillText(R.string.drill_step_bow_run, listOf(DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()), s(run))),
                    DrillText(R.string.drill_step_four_point, listOf(s(run))),
                ),
            )
            1 -> {
                val a = BOW_ANGLES[random.nextInt(BOW_ANGLES.size)]
                Drill(
                    DrillKind.AngleOnTheBow,
                    DrillText(R.string.drill_prompt_doubling, listOf(DrillArg.Str(a.toString()), DrillArg.Str((2 * a).toString()), DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()))),
                    round2(run), 0.05, false, R.string.drill_unit_nm,
                    listOf(
                        DrillText(R.string.drill_step_bow_run, listOf(DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()), s(run))),
                        DrillText(R.string.drill_step_doubling, listOf(s(run))),
                    ),
                )
            }
            else -> {
                val a = BOW_ANGLES[random.nextInt(BOW_ANGLES.size)]
                val sine = kotlin.math.sin(Math.toRadians(2.0 * a))
                val abeam = run * sine
                Drill(
                    DrillKind.AngleOnTheBow,
                    DrillText(R.string.drill_prompt_doubling_abeam, listOf(DrillArg.Str(a.toString()), DrillArg.Str((2 * a).toString()), DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()))),
                    round2(abeam), 0.05, false, R.string.drill_unit_nm,
                    listOf(
                        DrillText(R.string.drill_step_bow_run, listOf(DrillArg.Str(speed.toString()), DrillArg.Str(minutes.toString()), s(run))),
                        DrillText(R.string.drill_step_doubling, listOf(s(run))),
                        DrillText(R.string.drill_step_abeam, listOf(s(run), DrillArg.Str((2 * a).toString()), s(sine), s(abeam))),
                    ),
                )
            }
        }
    }

    private fun round2(v: Double): Double = BigDecimal(v).setScale(2, RoundingMode.HALF_UP).toDouble()
    private fun s(v: Double) = DrillArg.Str(plain(v))

    /**
     * Stability sums from the FM4 stability lessons: KG after loading or discharging (moments about the keel),
     * GM with a free surface correction, and the angle of list from shifting a weight across the deck.
     */
    private fun stability(random: Random): Drill {
        val disp = random.nextInt(6, 25) * 5.0               // 30 to 120 t
        val kg = random.nextInt(250, 421) / 100.0            // 2.50 to 4.20 m
        return when (random.nextInt(4)) {
            0 -> {
                val w = random.nextInt(2, 13).toDouble()
                val at = random.nextInt(10, 61) / 10.0
                val m1 = round2(disp * kg)
                val m2 = round2(w * at)
                val newKg = round2((m1 + m2) / (disp + w))
                Drill(
                    DrillKind.Stability,
                    DrillText(R.string.drill_prompt_kg_load, listOf(s(disp), s(kg), s(w), s(at))),
                    newKg, 0.015, false, R.string.drill_unit_metres,
                    listOf(
                        DrillText(R.string.drill_step_moment, listOf(s(disp), s(kg), s(m1))),
                        DrillText(R.string.drill_step_moment, listOf(s(w), s(at), s(m2))),
                        DrillText(R.string.drill_step_kg_load, listOf(s(m1), s(m2), s(round2(m1 + m2)), s(disp), s(w), s(disp + w), s(newKg))),
                    ),
                )
            }
            1 -> {
                val w = random.nextInt(2, 11).toDouble()
                val at = random.nextInt(5, 41) / 10.0
                val m1 = round2(disp * kg)
                val m2 = round2(w * at)
                val newKg = round2((m1 - m2) / (disp - w))
                Drill(
                    DrillKind.Stability,
                    DrillText(R.string.drill_prompt_kg_discharge, listOf(s(disp), s(kg), s(w), s(at))),
                    newKg, 0.015, false, R.string.drill_unit_metres,
                    listOf(
                        DrillText(R.string.drill_step_moment, listOf(s(disp), s(kg), s(m1))),
                        DrillText(R.string.drill_step_moment, listOf(s(w), s(at), s(m2))),
                        DrillText(R.string.drill_step_kg_discharge, listOf(s(m1), s(m2), s(round2(m1 - m2)), s(disp), s(w), s(disp - w), s(newKg))),
                    ),
                )
            }
            2 -> {
                val km = round2(kg + random.nextInt(30, 91) / 100.0)
                val solid = round2(km - kg)
                // Free surface moment in t·m, kept small enough that the fluid GM stays positive.
                val fsm = random.nextInt(1, maxOf(2, (disp * solid * 0.6).toInt()) + 1).toDouble()
                val fsc = round2(fsm / disp)
                val fluid = round2(solid - fsc)
                Drill(
                    DrillKind.Stability,
                    DrillText(R.string.drill_prompt_gm_fluid, listOf(s(disp), s(kg), s(km), s(fsm))),
                    fluid, 0.015, false, R.string.drill_unit_metres,
                    listOf(
                        DrillText(R.string.drill_step_gm_solid, listOf(s(km), s(kg), s(solid))),
                        DrillText(R.string.drill_step_fsc, listOf(s(fsm), s(disp), s(fsc))),
                        DrillText(R.string.drill_step_gm_fluid, listOf(s(solid), s(fsc), s(fluid))),
                    ),
                )
            }
            else -> {
                val gm = random.nextInt(35, 91) / 100.0
                val w = random.nextInt(1, 7).toDouble()
                val d = random.nextInt(10, 41) / 10.0
                val gg1 = w * d / disp
                val tan = gg1 / gm
                val angle = BigDecimal(Math.toDegrees(kotlin.math.atan(tan))).setScale(1, RoundingMode.HALF_UP).toDouble()
                Drill(
                    DrillKind.Stability,
                    DrillText(R.string.drill_prompt_list, listOf(s(disp), s(gm), s(w), s(d))),
                    angle, 0.3, false, R.string.drill_unit_degrees,
                    listOf(
                        DrillText(R.string.drill_step_gg1, listOf(s(w), s(d), s(disp), DrillArg.Str(BigDecimal(gg1).setScale(3, RoundingMode.HALF_UP).toPlainString()))),
                        DrillText(R.string.drill_step_tan, listOf(DrillArg.Str(BigDecimal(gg1).setScale(3, RoundingMode.HALF_UP).toPlainString()), s(gm), DrillArg.Str(BigDecimal(tan).setScale(3, RoundingMode.HALF_UP).toPlainString()), s(angle))),
                    ),
                )
            }
        }
    }

    /** The answer as the learner would write it: whole numbers without decimals, otherwise up to two places. */
    fun formatAnswer(value: Double): String = plain(value)
}
