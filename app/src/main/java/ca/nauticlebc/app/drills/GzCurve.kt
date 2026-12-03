package ca.nauticlebc.app.drills

import kotlin.math.sin

/**
 * The GZ curve sums from m150.scs.gz-from-cross-curves, for practice: GZ = KN - KG sin(heel) at the booklet's
 * angles, the maximum GZ, the angle of vanishing stability, the areas by Simpson's first rule and a check
 * against the general intact criteria. A study tool only; a real vessel uses her approved stability booklet.
 */
data class GzPoint(val heel: Double, val kn: Double, val gz: Double)

data class Criterion(
    val kind: Kind,
    val minimum: Double,
    val value: Double?,
) {
    enum class Kind { AREA_0_30, AREA_0_40, AREA_30_40, GZ_30, MAX_ANGLE, GM }
    val pass: Boolean? get() = value?.let { it >= minimum - 1e-9 }
}

data class GzResult(
    val points: List<GzPoint>,
    val maxGz: Double,
    val maxAngle: Double,
    /** Null when GZ is still positive at the last angle given. */
    val vanishingAngle: Double?,
    /** The upper limit used for the 40-degree areas: 40, or the downflooding angle when it is less. */
    val areaLimit: Double,
    val area030: Double,
    val area040: Double,
    val area3040: Double,
    val criteria: List<Criterion>,
)

object GzCurve {
    /** The heel angles the calculator asks for, as in the lesson's table. 0 is always KN 0. */
    val ANGLES = listOf(0.0, 10.0, 15.0, 20.0, 30.0, 40.0, 50.0, 60.0)

    /** The angles needed for the areas and criteria. */
    val REQUIRED = setOf(10.0, 15.0, 20.0, 30.0, 40.0)

    fun gz(kn: Double, kg: Double, heelDeg: Double): Double = kn - kg * sin(Math.toRadians(heelDeg))

    /** Simpson's first rule over evenly spaced ordinates; [h] in radians. Needs an odd number of ordinates. */
    fun simpson(h: Double, y: List<Double>): Double {
        require(y.size >= 3 && y.size % 2 == 1) { "Simpson's first rule needs an even number of intervals" }
        var sum = y.first() + y.last()
        for (i in 1 until y.lastIndex) sum += if (i % 2 == 1) 4 * y[i] else 2 * y[i]
        return h / 3.0 * sum
    }

    /** GZ at any angle, straight-line between the given points. */
    fun interpolate(points: List<GzPoint>, heel: Double): Double {
        val sorted = points.sortedBy { it.heel }
        if (heel <= sorted.first().heel) return sorted.first().gz
        for (i in 1 until sorted.size) {
            val a = sorted[i - 1]
            val b = sorted[i]
            if (heel <= b.heel) return a.gz + (b.gz - a.gz) * (heel - a.heel) / (b.heel - a.heel)
        }
        return sorted.last().gz
    }

    /**
     * [kn] maps heel angle to KN; it must hold every angle in [REQUIRED]. [gm] is optional and only feeds the
     * GM criterion. A [downflooding] angle under 40 cuts the 40-degree areas short; those areas are then found
     * with GZ read off straight lines between the points, so they are a close estimate rather than exact.
     */
    fun compute(kn: Map<Double, Double>, kg: Double, gm: Double? = null, downflooding: Double? = null): GzResult? {
        if (!REQUIRED.all { it in kn } || kg <= 0) return null
        val points = (listOf(0.0) + kn.keys.filter { it > 0 }.sorted()).distinct().map { a ->
            val k = if (a == 0.0) 0.0 else kn.getValue(a)
            GzPoint(a, k, if (a == 0.0) 0.0 else gz(k, kg, a))
        }
        val at = points.associate { it.heel to it.gz }

        val area030 = simpson(Math.toRadians(15.0), listOf(at.getValue(0.0), at.getValue(15.0), at.getValue(30.0)))
        val limit = downflooding?.takeIf { it > 0 && it < 40 } ?: 40.0
        val area040 = if (limit == 40.0) {
            simpson(Math.toRadians(10.0), listOf(0.0, 10.0, 20.0, 30.0, 40.0).map { at.getValue(it) })
        } else {
            simpson(Math.toRadians(limit / 8), (0..8).map { interpolate(points, limit * it / 8) })
        }
        val area030Capped = if (limit < 30) {
            simpson(Math.toRadians(limit / 8), (0..8).map { interpolate(points, limit * it / 8) })
        } else area030
        val area3040 = (area040 - area030Capped).coerceAtLeast(0.0)

        // Maximum: the biggest reading, refined by a parabola through it and its neighbours.
        val iMax = points.indices.maxBy { points[it].gz }
        var maxAngle = points[iMax].heel
        var maxGz = points[iMax].gz
        if (iMax in 1 until points.lastIndex) {
            val (x0, y0) = points[iMax - 1].let { it.heel to it.gz }
            val (x1, y1) = points[iMax].let { it.heel to it.gz }
            val (x2, y2) = points[iMax + 1].let { it.heel to it.gz }
            val d0 = (y1 - y0) / (x1 - x0)
            val d1 = (y2 - y1) / (x2 - x1)
            val c = (d1 - d0) / (x2 - x0)
            if (c < 0) {
                val b = d0 - c * (x0 + x1)
                val xv = -b / (2 * c)
                if (xv in x0..x2) {
                    maxAngle = xv
                    maxGz = y0 + d0 * (xv - x0) + c * (xv - x0) * (xv - x1)
                }
            }
        }

        var vanishing: Double? = null
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            if (a.heel > 0 && a.gz > 0 && b.gz <= 0) {
                vanishing = a.heel + (b.heel - a.heel) * a.gz / (a.gz - b.gz)
                break
            }
        }

        val gz30Plus = points.filter { it.heel >= 30 }.maxOf { it.gz }
        val criteria = listOf(
            Criterion(Criterion.Kind.AREA_0_30, 0.055, area030Capped),
            Criterion(Criterion.Kind.AREA_0_40, 0.090, area040),
            Criterion(Criterion.Kind.AREA_30_40, 0.030, area3040),
            Criterion(Criterion.Kind.GZ_30, 0.20, gz30Plus),
            Criterion(Criterion.Kind.MAX_ANGLE, 25.0, maxAngle),
            Criterion(Criterion.Kind.GM, 0.15, gm),
        )
        return GzResult(points, maxGz, maxAngle, vanishing, limit, area030Capped, area040, area3040, criteria)
    }

    fun allPass(r: GzResult): Boolean = r.criteria.all { it.pass != false }

    /** The training vessel from the lesson: 310 t, fluid KG 3.33 m, GM 0.77 m. */
    val EXAMPLE_KN = mapOf(10.0 to 0.78, 15.0 to 1.16, 20.0 to 1.52, 30.0 to 2.16, 40.0 to 2.62, 50.0 to 2.88, 60.0 to 2.98)
    const val EXAMPLE_KG = 3.33
    const val EXAMPLE_GM = 0.77
}
