package ca.nauticlebc.app.map

/**
 * A light's characteristic as printed on a chart or in the List of Lights ("Fl(2) R 6s", "Q(6)+LFl W 15s",
 * "Mo(A) W 6s"), read into its parts, with a plausible timing so the app can show the rhythm. Where the list gives
 * exact flash lengths they win; otherwise typical values are used and the app says the timing is approximate.
 */
data class LightCharacter(
    val kind: Kind,
    /** Flashes or eclipses in each group: [2] for Fl(2), [2, 1] for Fl(2+1), empty when not grouped. */
    val groups: List<Int>,
    /** Morse letters for Mo(..). */
    val morse: String,
    /** Colour letters in order, as printed: "W", "R", "G", "Y", or two for alternating lights. */
    val colours: List<String>,
    /** Period in seconds, when given. */
    val period: Double?,
    /** For Q(6)+LFl: a long flash follows the quick group. */
    val plusLongFlash: Boolean,
) {
    enum class Kind { FIXED, FLASHING, LONG_FLASHING, QUICK, VERY_QUICK, ISOPHASE, OCCULTING, MORSE, ALTERNATING, UNKNOWN }

    /** One step of the rhythm: the colour shown (null = dark) for [seconds]. */
    data class Phase(val colour: String?, val seconds: Double)

    /** One full period of the light as on/off steps; a fixed light is one long "on" step. */
    fun timeline(): List<Phase> {
        val c = colours.firstOrNull() ?: "W"
        val out = ArrayList<Phase>()
        fun flashes(n: Int, on: Double, gap: Double) {
            repeat(n) { i ->
                out.add(Phase(c, on))
                if (i < n - 1) out.add(Phase(null, gap))
            }
        }
        when (kind) {
            Kind.FIXED, Kind.UNKNOWN -> return listOf(Phase(c, period ?: 4.0))
            Kind.ALTERNATING -> {
                val p = (period ?: 4.0) / colours.size.coerceAtLeast(1)
                return colours.ifEmpty { listOf(c) }.map { Phase(it, p) }
            }
            Kind.FLASHING -> {
                if (groups.isEmpty()) flashes(1, 0.5, 0.0) else groups.forEachIndexed { i, n ->
                    if (i > 0) out.add(Phase(null, 2.0))
                    flashes(n, 0.5, 1.0)
                }
            }
            Kind.LONG_FLASHING -> flashes(groups.firstOrNull() ?: 1, 2.0, 2.0)
            Kind.QUICK -> {
                flashes(groups.firstOrNull() ?: 1, 0.3, 0.7)
                if (plusLongFlash) { out.add(Phase(null, 0.7)); out.add(Phase(c, 2.0)) }
                if (groups.isEmpty() && period == null) out.add(Phase(null, 0.7))
            }
            Kind.VERY_QUICK -> {
                flashes(groups.firstOrNull() ?: 1, 0.2, 0.4)
                if (plusLongFlash) { out.add(Phase(null, 0.4)); out.add(Phase(c, 2.0)) }
                if (groups.isEmpty() && period == null) out.add(Phase(null, 0.4))
            }
            Kind.ISOPHASE -> {
                val half = (period ?: 4.0) / 2
                return listOf(Phase(c, half), Phase(null, half))
            }
            Kind.OCCULTING -> {
                val n = groups.firstOrNull() ?: 1
                repeat(n) { i ->
                    out.add(Phase(null, 1.0))
                    if (i < n - 1) out.add(Phase(c, 1.0))
                }
                val used = out.sumOf { it.seconds }
                out.add(Phase(c, ((period ?: (used + 3.0)) - used).coerceAtLeast(1.0)))
                return out
            }
            Kind.MORSE -> {
                morse.uppercase().forEachIndexed { li, letter ->
                    if (li > 0) out.add(Phase(null, 1.5))
                    val code = MORSE[letter] ?: return@forEachIndexed
                    code.forEachIndexed { i, ch ->
                        if (i > 0) out.add(Phase(null, 0.5))
                        out.add(Phase(c, if (ch == '.') 0.5 else 1.5))
                    }
                }
            }
        }
        val used = out.sumOf { it.seconds }
        val p = period
        if (p != null && p > used) out.add(Phase(null, p - used))
        else if (p == null && kind != Kind.QUICK && kind != Kind.VERY_QUICK) out.add(Phase(null, 3.0))
        return out
    }

    /**
     * The exact rhythm when the List of Lights remarks spell it out ("Flash 0.5 s; eclipse 2 s; flash 0.5 s;
     * eclipse 6.5 s"), or null when they do not.
     */
    fun exactTimeline(remarks: String): List<Phase>? {
        val c = colours.firstOrNull() ?: "W"
        val steps = TIMING.findAll(remarks).map {
            Phase(if (it.groupValues[1].equals("flash", true) || it.groupValues[1].equals("light", true)) c else null, it.groupValues[2].toDouble())
        }.toList()
        return steps.takeIf { s -> s.size >= 2 && s.any { it.colour != null } && s.any { it.colour == null } }
    }

    companion object {
        private val TIMING = Regex("""(?i)\b(flash|light|eclipse)\s+(\d+(?:\.\d+)?)\s*s\b""")

        private val MORSE = mapOf(
            'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.", 'G' to "--.",
            'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.",
            'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-", 'U' to "..-",
            'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--", 'Z' to "--..",
        )

        private val COLOUR = Regex("""\b(W|R|G|Y|Bu|Vi|Or)\b""")
        private val PERIOD = Regex("""(\d+(?:\.\d+)?)\s*s(?:ec)?\b""")
        private val GROUP = Regex("""\(([\d+]+)\)""")
        private val MORSE_RE = Regex("""Mo\s*\(([A-Za-z]+)\)""")

        fun parse(text: String): LightCharacter {
            val t = text.trim()
            val head = t.substringBefore(' ').substringBefore('.')
            val kind = when {
                head.startsWith("Al") || t.startsWith("Al.") -> Kind.ALTERNATING
                head.startsWith("Mo") -> Kind.MORSE
                head.startsWith("LFl") || head.startsWith("L.Fl") -> Kind.LONG_FLASHING
                head.startsWith("VQ") || head.startsWith("V.Q") -> Kind.VERY_QUICK
                head.startsWith("Q") -> Kind.QUICK
                head.startsWith("Fl") || head.startsWith("Gp.Fl") -> Kind.FLASHING
                head.startsWith("Iso") -> Kind.ISOPHASE
                head.startsWith("Oc") || head.startsWith("Gp.Oc") -> Kind.OCCULTING
                head == "F" || head.startsWith("F(") -> Kind.FIXED
                else -> Kind.UNKNOWN
            }
            val groups = GROUP.find(t)?.groupValues?.get(1)
                ?.split('+')?.mapNotNull { it.toIntOrNull() }?.takeIf { kind != Kind.MORSE } ?: emptyList()
            val morse = MORSE_RE.find(t)?.groupValues?.get(1).orEmpty()
            val afterKind = t.substringAfter(' ', "")
            val colours = COLOUR.findAll(afterKind).map { it.value }.toList().ifEmpty {
                // "Al WR" style: colours run together.
                Regex("""\b([WRGY]{2,3})\b""").find(afterKind)?.value?.map { it.toString() } ?: emptyList()
            }
            val period = PERIOD.find(t)?.groupValues?.get(1)?.toDoubleOrNull()
            return LightCharacter(kind, groups, morse, colours, period, t.contains("+LFl") || t.contains("+ LFl"))
        }
    }
}
