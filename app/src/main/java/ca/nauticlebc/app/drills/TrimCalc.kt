package ca.nauticlebc.app.drills

/**
 * The trim sums from m150.scs.trim-and-drafts, for practice: sinkage from TPC, the trimming moment about the
 * LCF, the change of trim from MCTC, and how it is shared between the ends by the LCF's position. A study
 * tool only; a real vessel uses her approved stability booklet and hydrostatic data.
 */
data class TrimWeight(
    val name: String,
    val weight: Double,   // tonnes; negative for a weight discharged
    val fromAp: Double,   // metres forward of the aft perpendicular
)

data class TrimHydro(
    val lbp: Double,      // m
    val tpc: Double,      // tonnes per cm immersion
    val mctc: Double,     // tonne-metres per cm of trim
    val lcfFromAp: Double, // m forward of the AP
)

data class TrimResult(
    val netWeight: Double,
    val sinkageCm: Double,
    /** Positive by the head, negative by the stern. */
    val trimmingMoment: Double,
    /** Positive by the head, negative by the stern. */
    val changeOfTrimCm: Double,
    /** Change at each end in cm, positive deeper. */
    val changeForwardCm: Double,
    val changeAftCm: Double,
    val newForward: Double,
    val newAft: Double,
) {
    /** Positive by the stern, the usual way trim is quoted. */
    val newTrimByStern: Double get() = newAft - newForward
}

object TrimCalc {
    fun valid(h: TrimHydro): Boolean =
        h.lbp > 0 && h.tpc > 0 && h.mctc > 0 && h.lcfFromAp > 0 && h.lcfFromAp < h.lbp

    fun compute(draftForward: Double, draftAft: Double, h: TrimHydro, weights: List<TrimWeight>): TrimResult? {
        if (!valid(h) || weights.isEmpty()) return null
        val w = weights.sumOf { it.weight }
        val sinkage = w / h.tpc
        val tm = weights.sumOf { it.weight * (it.fromAp - h.lcfFromAp) }
        val cot = tm / h.mctc
        val aft = -cot * h.lcfFromAp / h.lbp
        val fwd = cot * (h.lbp - h.lcfFromAp) / h.lbp
        return TrimResult(
            netWeight = w,
            sinkageCm = sinkage,
            trimmingMoment = tm,
            changeOfTrimCm = cot,
            changeForwardCm = sinkage + fwd,
            changeAftCm = sinkage + aft,
            newForward = draftForward + (sinkage + fwd) / 100.0,
            newAft = draftAft + (sinkage + aft) / 100.0,
        )
    }

    /** How far a weight must move (m, forward positive) to change the trim by [cmByHead] centimetres. */
    fun shiftFor(weight: Double, cmByHead: Double, mctc: Double): Double? =
        if (weight == 0.0 || mctc <= 0) null else cmByHead * mctc / weight

    /** Worked example 1 from the lesson. */
    const val EX_LBP = 28.0
    const val EX_TPC = 1.91
    const val EX_MCTC = 4.23
    const val EX_LCF = 13.36
    const val EX_FWD = 2.30
    const val EX_AFT = 2.60
    val example = listOf(TrimWeight("Load", 12.0, 22.0))
}
