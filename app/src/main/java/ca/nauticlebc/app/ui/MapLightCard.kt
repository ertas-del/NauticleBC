package ca.nauticlebc.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.map.LightCharacter
import ca.nauticlebc.app.map.LightCharacter.Kind
import ca.nauticlebc.app.map.MapLight

internal fun lightColour(letter: String?): Color = when (letter) {
    "R" -> Color(0xFFE53935)
    "G" -> Color(0xFF2E9E44)
    "Y" -> Color(0xFFF2C200)
    null -> Color(0xFF26323A)
    else -> Color(0xFFFFF4B0)
}

@Composable
private fun colourWord(letter: String): String = stringResource(
    when (letter) {
        "R" -> R.string.light_colour_r
        "G" -> R.string.light_colour_g
        "Y" -> R.string.light_colour_y
        else -> R.string.light_colour_w
    },
)

/** The characteristic in plain words. */
@Composable
internal fun describeLight(c: LightCharacter): String {
    val colour = colourWord(c.colours.firstOrNull() ?: "W")
    val n = c.groups.firstOrNull()
    val main = when (c.kind) {
        Kind.FIXED -> stringResource(R.string.light_kind_fixed, colour)
        Kind.FLASHING -> when {
            c.groups.size >= 2 -> stringResource(R.string.light_kind_composite, colour, c.groups[0], c.groups[1])
            n != null && n > 1 -> stringResource(R.string.light_kind_group, colour, n)
            else -> stringResource(R.string.light_kind_flashing, colour)
        }
        Kind.LONG_FLASHING -> stringResource(R.string.light_kind_long, colour)
        Kind.QUICK -> if (n != null) stringResource(R.string.light_kind_quick_group, colour, n) else stringResource(R.string.light_kind_quick, colour)
        Kind.VERY_QUICK -> if (n != null) stringResource(R.string.light_kind_vquick_group, colour, n) else stringResource(R.string.light_kind_vquick, colour)
        Kind.ISOPHASE -> stringResource(R.string.light_kind_iso, colour)
        Kind.OCCULTING -> if (n != null && n > 1) stringResource(R.string.light_kind_occ_group, colour, n) else stringResource(R.string.light_kind_occ, colour)
        Kind.MORSE -> stringResource(R.string.light_kind_morse, colour, c.morse)
        Kind.ALTERNATING -> stringResource(R.string.light_kind_alt, c.colours.map { colourWord(it) }.joinToString(" / "))
        Kind.UNKNOWN -> stringResource(R.string.light_kind_unknown)
    }
    val parts = mutableListOf(main)
    if (c.plusLongFlash) parts.add(stringResource(R.string.light_plus_long))
    c.period?.let { parts.add(stringResource(R.string.light_period, if (it % 1.0 == 0.0) it.toInt().toString() else it.toString())) }
    when {
        c.kind == Kind.MORSE && c.morse.equals("A", true) -> parts.add(stringResource(R.string.light_hint_safe_water))
        (c.kind == Kind.QUICK || c.kind == Kind.VERY_QUICK) && n == 3 -> parts.add(stringResource(R.string.light_hint_east))
        (c.kind == Kind.QUICK || c.kind == Kind.VERY_QUICK) && n == 6 && c.plusLongFlash -> parts.add(stringResource(R.string.light_hint_south))
        (c.kind == Kind.QUICK || c.kind == Kind.VERY_QUICK) && n == 9 -> parts.add(stringResource(R.string.light_hint_west))
    }
    return parts.joinToString(" ")
}

/** Shows the light's rhythm by switching a lamp on and off in time with its characteristic. */
@Composable
private fun Lamp(c: LightCharacter, exact: List<LightCharacter.Phase>?) {
    val steps = remember(c, exact) { exact ?: c.timeline() }
    val total = remember(steps) { steps.sumOf { it.seconds }.coerceAtLeast(0.1) }
    var colour by remember(c) { mutableStateOf<String?>(steps.firstOrNull()?.colour) }
    LaunchedEffect(c) {
        val start = withFrameMillis { it }
        while (true) {
            val t = ((withFrameMillis { it } - start) / 1000.0) % total
            var acc = 0.0
            for (s in steps) {
                acc += s.seconds
                if (t < acc) { colour = s.colour; break }
            }
        }
    }
    Canvas(Modifier.size(44.dp)) {
        drawCircle(Color(0xFF26323A))
        if (colour != null) {
            drawCircle(lightColour(colour).copy(alpha = 0.35f), radius = size.minDimension / 2)
            drawCircle(lightColour(colour), radius = size.minDimension / 3)
        }
    }
}

/** The details of one light, with its rhythm and what the characteristic means. */
@Composable
internal fun LightCard(light: MapLight, positionText: String, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val c = remember(light) { light.character }
    val exact = remember(light) { c.exactTimeline(light.rem) }
    val meaning = describeLight(c)
    Card(modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp).heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val lampWords = stringResource(R.string.light_lamp_description, light.ch)
                Column(Modifier.semantics { contentDescription = lampWords }) { Lamp(c, exact) }
                Column(Modifier.weight(1f)) {
                    Text(light.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                    Text(light.ch, style = MaterialTheme.typography.titleSmall)
                }
                TextButton(onClick = onClose) { Text(stringResource(R.string.light_close)) }
            }
            if (light.loc.isNotBlank()) Text(light.loc, style = MaterialTheme.typography.bodyMedium)
            Text(meaning, style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(if (exact != null) R.string.light_timing_exact else R.string.light_timing_note), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.light_number, light.no), style = MaterialTheme.typography.bodyMedium)
            Text(positionText, style = MaterialTheme.typography.bodyMedium)
            light.h?.let { Text(stringResource(R.string.light_height, fmtNum(it)), style = MaterialTheme.typography.bodyMedium) }
            light.r?.let { Text(stringResource(R.string.light_range, fmtNum(it)), style = MaterialTheme.typography.bodyMedium) }
            if (light.desc.isNotBlank()) Text(light.desc, style = MaterialTheme.typography.bodyMedium)
            if (light.rem.isNotBlank()) Text(light.rem, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.light_source_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun fmtNum(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
