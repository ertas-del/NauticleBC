package ca.nauticlebc.app.drills

/**
 * The loading-table sums from m150.scs.loading-table and m150.scs.list-and-correction, for practice:
 * displacement, vertical moments, KG, free surface correction, fluid KG and GM, and the list from a
 * net transverse moment. A study tool only; a real vessel uses its approved stability booklet.
 */
data class LoadItem(
    val name: String,
    val weight: Double,          // tonnes
    val kg: Double,              // metres above the keel
    val fsm: Double = 0.0,       // free surface moment, tonne-metres
    val tcg: Double = 0.0,       // metres off the centreline, starboard positive
)

data class LoadResult(
    val displacement: Double,
    val verticalMoments: Double,
    val kgSolid: Double,
    val freeSurfaceMoments: Double,
    val freeSurfaceCorrection: Double,
    val kgFluid: Double,
    val transverseMoment: Double,
    val gm: Double?,             // needs KM
    val listDegrees: Double?,    // starboard positive; null without a positive GM
)

object LoadingCalc {
    fun compute(items: List<LoadItem>, km: Double?): LoadResult? {
        val displacement = items.sumOf { it.weight }
        if (displacement <= 0.0) return null
        val vm = items.sumOf { it.weight * it.kg }
        val fsm = items.sumOf { it.fsm }
        val tm = items.sumOf { it.weight * it.tcg }
        val kgSolid = vm / displacement
        val fsc = fsm / displacement
        val kgFluid = (vm + fsm) / displacement
        val gm = km?.let { it - kgFluid }
        val list = gm?.takeIf { it > 0 }?.let { Math.toDegrees(Math.atan((tm / displacement) / it)) }
        return LoadResult(displacement, vm, kgSolid, fsm, fsc, kgFluid, tm, gm, list)
    }

    /** Free surface moment of a rectangular tank: liquid density x length x breadth cubed / 12. */
    fun rectangularFsm(length: Double, breadth: Double, density: Double): Double =
        density * length * breadth * breadth * breadth / 12.0

    /** The training vessel's loaded condition from the SCS 3 loading-table lesson. */
    val example = listOf(
        LoadItem("Lightship", 260.0, 3.40),
        LoadItem("Fuel", 22.0, 1.10, fsm = 18.1),
        LoadItem("Fresh water", 6.0, 1.60, fsm = 2.2),
        LoadItem("Stores", 4.0, 4.80),
        LoadItem("Deck gear", 18.0, 4.20),
    )
    const val EXAMPLE_KM = 4.10
}
