package ca.nauticlebc.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import ca.nauticlebc.app.drills.SignalFlag

private val FlagRed = Color(0xFFC8282A)
private val FlagBlue = Color(0xFF1D4F9C)
private val FlagYellow = Color(0xFFF5C518)
private val FlagBlack = Color(0xFF151515)
private val FlagWhite = Color(0xFFFBF8F0)
private val FlagEdge = Color(0xFF1B2630)

/**
 * One International Code flag, drawn to the same patterns as the seam-signal-flags figure (hoist on the left).
 * The caller gives the content description, so a screen reader hears a plain description of the cloth.
 */
@Composable
fun SignalFlagDrawing(flag: SignalFlag, modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(1.45f)) { drawFlag(flag) }
}

private fun outline(flag: SignalFlag, w: Float, h: Float): Path = Path().apply {
    moveTo(0f, 0f)
    lineTo(w, 0f)
    if (flag == SignalFlag.A || flag == SignalFlag.B) lineTo(w * 0.74f, h / 2f)
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

private fun DrawScope.drawFlag(flag: SignalFlag) {
    val w = size.width
    val h = size.height
    val shape = outline(flag, w, h)
    fun rect(x: Float, y: Float, rw: Float, rh: Float, c: Color) =
        drawRect(c, topLeft = Offset(x, y), size = Size(rw + 0.5f, rh + 0.5f))
    fun poly(c: Color, vararg pts: Pair<Float, Float>) {
        val p = Path()
        pts.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
        p.close()
        drawPath(p, c)
    }
    fun saltire(c: Color) {
        val sw = h * 0.2f
        drawLine(c, Offset(0f, 0f), Offset(w, h), strokeWidth = sw)
        drawLine(c, Offset(w, 0f), Offset(0f, h), strokeWidth = sw)
    }
    fun cross(c: Color) {
        rect(0f, h * 0.4f, w, h * 0.2f, c)
        rect(w / 2f - h * 0.1f, 0f, h * 0.2f, h, c)
    }

    clipPath(shape) {
        when (flag) {
            SignalFlag.A -> { rect(0f, 0f, w / 2, h, FlagWhite); rect(w / 2, 0f, w / 2, h, FlagBlue) }
            SignalFlag.B -> rect(0f, 0f, w, h, FlagRed)
            SignalFlag.C -> listOf(FlagBlue, FlagWhite, FlagRed, FlagWhite, FlagBlue)
                .forEachIndexed { i, c -> rect(0f, i * h / 5, w, h / 5, c) }
            SignalFlag.D -> { rect(0f, 0f, w, h, FlagYellow); rect(0f, h / 4, w, h / 2, FlagBlue) }
            SignalFlag.E -> { rect(0f, 0f, w, h / 2, FlagBlue); rect(0f, h / 2, w, h / 2, FlagRed) }
            SignalFlag.F -> { rect(0f, 0f, w, h, FlagWhite); poly(FlagRed, w / 2 to 0f, w to h / 2, w / 2 to h, 0f to h / 2) }
            SignalFlag.G -> for (i in 0 until 6) rect(i * w / 6, 0f, w / 6, h, if (i % 2 == 0) FlagYellow else FlagBlue)
            SignalFlag.H -> { rect(0f, 0f, w / 2, h, FlagWhite); rect(w / 2, 0f, w / 2, h, FlagRed) }
            SignalFlag.I -> { rect(0f, 0f, w, h, FlagYellow); drawCircle(FlagBlack, h * 0.22f, Offset(w / 2, h / 2)) }
            SignalFlag.J -> { rect(0f, 0f, w, h, FlagBlue); rect(0f, h / 3, w, h / 3, FlagWhite) }
            SignalFlag.K -> { rect(0f, 0f, w / 2, h, FlagYellow); rect(w / 2, 0f, w / 2, h, FlagBlue) }
            SignalFlag.L -> {
                rect(0f, 0f, w / 2, h / 2, FlagYellow); rect(w / 2, 0f, w / 2, h / 2, FlagBlack)
                rect(0f, h / 2, w / 2, h / 2, FlagBlack); rect(w / 2, h / 2, w / 2, h / 2, FlagYellow)
            }
            SignalFlag.M -> { rect(0f, 0f, w, h, FlagBlue); saltire(FlagWhite) }
            SignalFlag.N -> for (i in 0 until 4) for (j in 0 until 4) {
                rect(j * w / 4, i * h / 4, w / 4, h / 4, if ((i + j) % 2 == 0) FlagBlue else FlagWhite)
            }
            SignalFlag.O -> { poly(FlagYellow, 0f to 0f, w to h, 0f to h); poly(FlagRed, 0f to 0f, w to 0f, w to h) }
            SignalFlag.P -> { rect(0f, 0f, w, h, FlagBlue); rect(w / 3, h / 3, w / 3, h / 3, FlagWhite) }
            SignalFlag.Q -> rect(0f, 0f, w, h, FlagYellow)
            SignalFlag.S -> { rect(0f, 0f, w, h, FlagWhite); rect(w / 3, h / 3, w / 3, h / 3, FlagBlue) }
            SignalFlag.T -> { rect(0f, 0f, w / 3, h, FlagRed); rect(w / 3, 0f, w / 3, h, FlagWhite); rect(2 * w / 3, 0f, w / 3, h, FlagBlue) }
            SignalFlag.U -> {
                rect(0f, 0f, w / 2, h / 2, FlagRed); rect(w / 2, 0f, w / 2, h / 2, FlagWhite)
                rect(0f, h / 2, w / 2, h / 2, FlagWhite); rect(w / 2, h / 2, w / 2, h / 2, FlagRed)
            }
            SignalFlag.V -> { rect(0f, 0f, w, h, FlagWhite); saltire(FlagRed) }
            SignalFlag.W -> {
                rect(0f, 0f, w, h, FlagBlue)
                rect(w * 0.18f, h * 0.18f, w * 0.64f, h * 0.64f, FlagWhite)
                rect(w * 0.34f, h * 0.34f, w * 0.32f, h * 0.32f, FlagRed)
            }
            SignalFlag.X -> { rect(0f, 0f, w, h, FlagWhite); cross(FlagBlue) }
            SignalFlag.Y -> {
                rect(0f, 0f, w, h, FlagYellow)
                for (k in -5..6) {
                    val o = k * w / 5
                    poly(FlagRed, o to h, o + h to 0f, o + h + w / 10 to 0f, o + w / 10 to h)
                }
            }
            SignalFlag.Z -> {
                val c = w / 2 to h / 2
                poly(FlagYellow, 0f to 0f, w to 0f, c)
                poly(FlagBlack, 0f to 0f, c, 0f to h)
                poly(FlagRed, 0f to h, c, w to h)
                poly(FlagBlue, w to 0f, w to h, c)
            }
        }
    }
    drawPath(shape, FlagEdge, style = Stroke(width = 2f))
}
