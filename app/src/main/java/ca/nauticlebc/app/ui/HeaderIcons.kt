package ca.nauticlebc.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The top bar's small icons, drawn here so the app needs no icon library. Each button is labelled for TalkBack. */
enum class HeaderIcon { SEARCH, COLOURS, ACCOUNT }

@Composable
fun HeaderButton(icon: HeaderIcon, label: String, onClick: () -> Unit, tint: Color = Color.White) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Canvas(Modifier.size(24.dp)) {
            when (icon) {
                HeaderIcon.SEARCH -> search(tint)
                HeaderIcon.COLOURS -> colours(tint)
                HeaderIcon.ACCOUNT -> account(tint)
            }
        }
    }
}

private fun DrawScope.search(c: Color) {
    val w = size.width
    val stroke = w * 0.1f
    drawCircle(c, radius = w * 0.3f, center = Offset(w * 0.42f, w * 0.42f), style = Stroke(stroke))
    drawLine(c, Offset(w * 0.64f, w * 0.64f), Offset(w * 0.9f, w * 0.9f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
}

/** A circle half filled: light and dark, the usual sign for a colour or contrast setting. */
private fun DrawScope.colours(c: Color) {
    val w = size.width
    val r = w * 0.4f
    val centre = Offset(w / 2, w / 2)
    drawCircle(c, radius = r, center = centre, style = Stroke(w * 0.09f))
    drawArc(c, startAngle = 90f, sweepAngle = 180f, useCenter = true, topLeft = Offset(centre.x - r, centre.y - r), size = Size(r * 2, r * 2))
}

private fun DrawScope.account(c: Color) {
    val w = size.width
    drawCircle(c, radius = w * 0.18f, center = Offset(w / 2, w * 0.32f))
    drawArc(
        c, startAngle = 180f, sweepAngle = 180f, useCenter = true,
        topLeft = Offset(w * 0.18f, w * 0.58f), size = Size(w * 0.64f, w * 0.6f),
    )
}
