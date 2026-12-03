package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.ForecastAsk
import ca.nauticlebc.app.drills.ForecastDrills
import ca.nauticlebc.app.drills.ForecastProblem
import ca.nauticlebc.app.drills.ForecastWind
import ca.nauticlebc.app.drills.WarningKind
import java.text.DateFormatSymbols
import kotlin.random.Random

@Composable
private fun windWords(w: ForecastWind, withKnots: Boolean): String {
    val dir = stringResource(w.dir.word)
    return when {
        w.low == w.high && withKnots -> stringResource(R.string.fc_wind_one_knots, dir, w.low)
        w.low == w.high -> stringResource(R.string.fc_wind_one, dir, w.low)
        withKnots -> stringResource(R.string.fc_wind_range_knots, dir, w.low, w.high)
        else -> stringResource(R.string.fc_wind_range, dir, w.low, w.high)
    }
}

/** The forecast as ECCC would lay it out: area, the (hidden) warning line, then the wind with its changes. */
@Composable
private fun forecastText(p: ForecastProblem): String {
    val month = DateFormatSymbols.getInstance().months[p.month - 1]
    val header = stringResource(R.string.fc_issued, stringResource(p.area.label), month, p.day)
    val warningLine = if (p.ask == ForecastAsk.WARNING) stringResource(R.string.fc_warning_hidden)
    else p.warning.takeIf { it != WarningKind.NONE }?.let { stringResource(R.string.fc_warning_line, stringResource(it.label)) }
    var previous = p.start
    val changes = p.changes.map { c ->
        val verb = stringResource(
            when {
                c.wind.dir != previous.dir -> R.string.fc_becoming
                c.wind.high > previous.high -> R.string.fc_increasing
                else -> R.string.fc_easing
            },
        )
        previous = c.wind
        stringResource(R.string.fc_change, verb, windWords(c.wind, false), stringResource(c.term.word))
    }
    val wind = stringResource(R.string.fc_wind, (listOf(windWords(p.start, true)) + changes).joinToString(" "))
    return listOfNotNull(header, warningLine, wind).joinToString("\n")
}

@Composable
private fun hourWords(hour: Int): String = when (hour) {
    9 -> stringResource(R.string.fc_at_9am)
    14 -> stringResource(R.string.fc_at_2pm)
    20 -> stringResource(R.string.fc_at_8pm)
    22 -> stringResource(R.string.fc_at_10pm)
    else -> stringResource(R.string.fc_at_3am)
}

/** Read an invented BC marine forecast and say which warning it needs, or what wind to expect at a given time. */
@Composable
internal fun ForecastDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val p = remember(seed) { ForecastDrills.next(Random(seed)) }
    val checked = picked >= 0

    Text(stringResource(R.string.fc_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(forecastText(p), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
    }
    val labels: List<String>
    val answer: Int
    val explain: String
    if (p.ask == ForecastAsk.WARNING) {
        Text(stringResource(R.string.fc_ask_warning), style = MaterialTheme.typography.titleMedium)
        labels = WarningKind.entries.map { stringResource(it.label) }
        answer = p.warning.ordinal
        val strongest = (listOf(p.start) + p.changes.map { it.wind }).maxOf { it.strongest }
        explain = when {
            p.warning == WarningKind.NONE && strongest >= 20 && !p.area.strongWindArea ->
                stringResource(R.string.fc_why_not_area, strongest, stringResource(p.area.label))
            p.warning == WarningKind.NONE && strongest >= 20 -> stringResource(R.string.fc_why_season, strongest)
            else -> stringResource(R.string.fc_why_warning, strongest, stringResource(p.warning.label))
        }
    } else {
        Text(stringResource(R.string.fc_ask_wind, hourWords(p.askHour)), style = MaterialTheme.typography.titleMedium)
        labels = p.windOptions.map { windWords(it, true) }
        answer = p.windOptions.indexOf(p.windAnswer)
        explain = stringResource(R.string.fc_why_wind, hourWords(p.askHour), windWords(p.windAnswer, true))
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        labels.forEachIndexed { i, label ->
            ChoiceCard(
                selected = picked == i,
                revealRight = checked && i == answer,
                revealWrong = checked && picked == i && i != answer,
                onClick = { if (!checked) { picked = i; asked++; if (i == answer) right++ } },
                description = label,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
        }
    }
    if (checked) {
        Verdict(correct = picked == answer, detail = explain)
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}
