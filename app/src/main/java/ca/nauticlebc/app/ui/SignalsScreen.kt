package ca.nauticlebc.app.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.BearingDrills
import ca.nauticlebc.app.drills.BearingVerdict
import ca.nauticlebc.app.drills.Blast
import ca.nauticlebc.app.drills.Choices
import ca.nauticlebc.app.drills.Encounter
import ca.nauticlebc.app.drills.EncounterDrills
import ca.nauticlebc.app.drills.EncounterVerdict
import ca.nauticlebc.app.drills.LightColour
import ca.nauticlebc.app.drills.LightRhythm
import ca.nauticlebc.app.drills.NavLightColour
import ca.nauticlebc.app.drills.PlotPoint
import ca.nauticlebc.app.drills.RadarPlot
import ca.nauticlebc.app.drills.RadarPlots
import ca.nauticlebc.app.drills.SeenLight
import ca.nauticlebc.app.drills.Shape
import ca.nauticlebc.app.drills.VesselDrills
import ca.nauticlebc.app.drills.MaydayBuild
import ca.nauticlebc.app.drills.MaydayPart
import ca.nauticlebc.app.drills.MaydayScenario
import ca.nauticlebc.app.drills.SignalDrills
import ca.nauticlebc.app.drills.SignalFlag
import ca.nauticlebc.app.drills.SoundDrills
import ca.nauticlebc.app.drills.SoundSignal
import ca.nauticlebc.app.drills.Whistle
import kotlinx.coroutines.delay
import kotlin.random.Random

/** The trainer's tools, in the order the menu shows them, with the group each sits under. */
private enum class SignalsTab(val label: Int, val blurb: Int, val group: Int) {
    ENCOUNTERS(R.string.signals_tab_encounters, R.string.tool_encounters, R.string.tool_group_rules),
    RISK(R.string.signals_tab_risk, R.string.tool_risk, R.string.tool_group_rules),
    PLOT(R.string.signals_tab_plot, R.string.tool_plot, R.string.tool_group_rules),
    VESSELS(R.string.signals_tab_vessels, R.string.tool_vessels, R.string.tool_group_rules),
    SOUND(R.string.signals_tab_sound, R.string.tool_sound, R.string.tool_group_rules),
    FLAGS(R.string.signals_tab_flags, R.string.tool_flags, R.string.tool_group_signals),
    LIGHTS(R.string.signals_tab_lights, R.string.tool_lights, R.string.tool_group_signals),
    MAYDAY(R.string.signals_tab_mayday, R.string.tool_mayday, R.string.tool_group_signals),
    PASS(R.string.signals_tab_pass, R.string.tool_pass, R.string.tool_group_nav),
    FORECAST(R.string.signals_tab_forecast, R.string.tool_forecast, R.string.tool_group_nav),
    KNOTS(R.string.signals_tab_knots, R.string.tool_knots, R.string.tool_group_seamanship),
    LOADING(R.string.signals_tab_loading, R.string.tool_loading, R.string.tool_group_stability),
    TRIM(R.string.signals_tab_trim, R.string.tool_trim, R.string.tool_group_stability),
    GZ(R.string.signals_tab_gz, R.string.tool_gz, R.string.tool_group_stability),
}

/** A menu of practice tools; each opens on its own, and Back returns to the menu. */
@Composable
fun SignalsScreen(onBack: () -> Unit, onOpenLesson: (String) -> Unit = {}, lessonIds: Set<String> = emptySet()) {
    var tab by rememberSaveable { mutableIntStateOf(-1) }
    val open = SignalsTab.entries.getOrNull(tab)
    BackHandler(enabled = open != null) { tab = -1 }
    NauticleScaffold(
        title = open?.let { stringResource(it.label) } ?: stringResource(R.string.signals_title),
        onBack = { if (open != null) tab = -1 else onBack() },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (open) {
                null -> ToolMenu(onOpen = { tab = it.ordinal })
                SignalsTab.FLAGS -> FlagDrill()
                SignalsTab.LIGHTS -> LightDrill()
                SignalsTab.VESSELS -> VesselDrill()
                SignalsTab.ENCOUNTERS -> EncounterDrill()
                SignalsTab.RISK -> RiskDrill()
                SignalsTab.PLOT -> PlotDrill()
                SignalsTab.FORECAST -> ForecastDrill()
                SignalsTab.PASS -> PassPlanDrill()
                SignalsTab.KNOTS -> KnotPractice(onOpenLesson, lessonIds)
                SignalsTab.LOADING -> LoadingCalculator()
                SignalsTab.TRIM -> TrimCalculator()
                SignalsTab.GZ -> GzCalculator()
                SignalsTab.SOUND -> SoundDrill()
                SignalsTab.MAYDAY -> MaydayDrill()
            }
            Text(stringResource(R.string.signals_notice), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ToolMenu(onOpen: (SignalsTab) -> Unit) {
    Text(stringResource(R.string.tool_intro), style = MaterialTheme.typography.bodyLarge)
    SignalsTab.entries.groupBy { it.group }.forEach { (group, tools) ->
        Text(
            stringResource(group),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 8.dp).semantics { heading() },
        )
        tools.forEach { t ->
            Card(modifier = Modifier.fillMaxWidth().clickable { onOpen(t) }) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(t.label), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(t.blurb), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
internal fun ScoreLine(right: Int, asked: Int) {
    if (asked > 0) {
        Text(stringResource(R.string.signals_score, right, asked), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun Verdict(correct: Boolean, detail: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (correct) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
        ),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(if (correct) R.string.drill_correct else R.string.signals_not_quite),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(detail, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** A choice the learner taps. After checking, the right one is marked and a wrong pick is shown as wrong. */
@Composable
internal fun ChoiceCard(
    selected: Boolean,
    revealRight: Boolean,
    revealWrong: Boolean,
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val edge = when {
        revealRight -> MaterialTheme.colorScheme.primary
        revealWrong -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .border(if (selected || revealRight || revealWrong) 3.dp else 1.dp, edge, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) { role = Role.RadioButton; contentDescription = description }
            .padding(12.dp),
    ) { content() }
}

// ---------- Flags ----------

@Composable
private fun FlagDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var reverse by rememberSaveable { mutableStateOf(false) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val round: Choices<SignalFlag> = remember(seed) { SignalDrills.flagRound(Random(seed)) }
    val checked = picked >= 0
    val flag = round.answer

    Text(
        stringResource(if (reverse) R.string.signals_flag_pick_flag else R.string.signals_flag_pick_meaning),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    if (reverse) {
        Text(stringResource(flag.meaning), style = MaterialTheme.typography.bodyLarge)
        round.options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { option ->
                    val i = round.options.indexOf(option)
                    ChoiceCard(
                        selected = picked == i,
                        revealRight = checked && option == flag,
                        revealWrong = checked && picked == i && option != flag,
                        onClick = { if (!checked) { picked = i; asked++; if (option == flag) right++ } },
                        description = stringResource(option.look),
                        modifier = Modifier.weight(1f),
                    ) { SignalFlagDrawing(option, Modifier.fillMaxWidth()) }
                }
            }
        }
    } else {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SignalFlagDrawing(flag, Modifier.fillMaxWidth(0.6f))
        }
        Text(stringResource(flag.look), style = MaterialTheme.typography.bodyMedium)
        round.options.forEachIndexed { i, option ->
            ChoiceCard(
                selected = picked == i,
                revealRight = checked && option == flag,
                revealWrong = checked && picked == i && option != flag,
                onClick = { if (!checked) { picked = i; asked++; if (option == flag) right++ } },
                description = stringResource(option.meaning),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(option.meaning), style = MaterialTheme.typography.bodyLarge) }
        }
    }
    if (checked) {
        Verdict(
            correct = round.options[picked] == flag,
            detail = stringResource(R.string.signals_flag_answer, flag.letter.toString(), stringResource(flag.word), stringResource(flag.meaning)),
        )
        Button(
            onClick = { seed = Random.nextLong(); picked = -1; reverse = Random.nextBoolean() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.signals_next)) }
    }
    ScoreLine(right, asked)
}

// ---------- Lights ----------

private fun lightColour(c: LightColour): Color = when (c) {
    LightColour.WHITE -> Color(0xFFFFF6D8)
    LightColour.RED -> Color(0xFFFF3B30)
    LightColour.GREEN -> Color(0xFF34E07A)
}

/** Says the rhythm in words for screen reader users, who cannot watch it: "on 0.5 s, off 4.5 s, then again". */
@Composable
private fun rhythmInWords(rhythm: LightRhythm): String {
    if (rhythm.steady) return stringResource(R.string.signals_light_words_steady)
    val on = stringResource(R.string.signals_light_on)
    val off = stringResource(R.string.signals_light_off)
    val parts = rhythm.steps.joinToString(", ") { s ->
        val secs = if (s.seconds % 1.0 == 0.0) s.seconds.toInt().toString() else s.seconds.toString()
        String.format(if (s.on) on else off, secs)
    }
    return stringResource(R.string.signals_light_words, parts)
}

@Composable
private fun FlashingLight(rhythm: LightRhythm, roundKey: Long, modifier: Modifier = Modifier) {
    var lit by remember(roundKey) { mutableStateOf(true) }
    var elapsed by remember(roundKey) { mutableIntStateOf(0) }
    LaunchedEffect(roundKey) {
        if (rhythm.steady) { lit = true; return@LaunchedEffect }
        while (true) {
            for (step in rhythm.steps) {
                lit = step.on
                delay((step.seconds * 1000).toLong())
            }
        }
    }
    LaunchedEffect(roundKey) {
        while (true) { delay(1000); elapsed++ }
    }
    val colour = lightColour(rhythm.colour)
    val description = rhythmInWords(rhythm)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF071427), Color(0xFF0E2540))))
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(140.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                if (lit) {
                    drawCircle(Brush.radialGradient(listOf(colour.copy(alpha = 0.55f), Color.Transparent), c, size.minDimension / 2), size.minDimension / 2, c)
                    drawCircle(colour, size.minDimension * 0.12f, c)
                } else {
                    drawCircle(Color(0xFF2A3A50), size.minDimension * 0.12f, c)
                }
            }
        }
        Text(stringResource(R.string.signals_light_seconds, elapsed), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LightDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val round: Choices<LightRhythm> = remember(seed) { SignalDrills.lightRound(Random(seed)) }
    val checked = picked >= 0
    val answer = round.answer

    Text(
        stringResource(R.string.signals_light_heading),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.signals_light_help), style = MaterialTheme.typography.bodyMedium)
    FlashingLight(answer, seed, Modifier.fillMaxWidth())
    round.options.forEachIndexed { i, option ->
        val label = stringResource(option.label)
        ChoiceCard(
            selected = picked == i,
            revealRight = checked && option == answer,
            revealWrong = checked && picked == i && option != answer,
            onClick = { if (!checked) { picked = i; asked++; if (option == answer) right++ } },
            description = label,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(label, style = MaterialTheme.typography.titleMedium) }
    }
    if (checked) {
        Verdict(correct = round.options[picked] == answer, detail = stringResource(answer.explain))
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}

// ---------- Vessels: lights at night, shapes by day ----------

private fun navColour(c: NavLightColour): Color = when (c) {
    NavLightColour.WHITE -> Color(0xFFFFF6D8)
    NavLightColour.RED -> Color(0xFFFF3B30)
    NavLightColour.GREEN -> Color(0xFF34E07A)
    NavLightColour.YELLOW -> Color(0xFFFFC233)
}

/** "White, high, in the middle; green, low, on the left" and so on, for screen reader users. */
@Composable
private fun lightsInWords(seen: List<SeenLight>): String {
    val colours = mapOf(
        NavLightColour.WHITE to stringResource(R.string.vl_word_white),
        NavLightColour.RED to stringResource(R.string.vl_word_red),
        NavLightColour.GREEN to stringResource(R.string.vl_word_green),
        NavLightColour.YELLOW to stringResource(R.string.vl_word_yellow),
    )
    val high = stringResource(R.string.vl_word_high)
    val mid = stringResource(R.string.vl_word_mid)
    val low = stringResource(R.string.vl_word_low)
    val left = stringResource(R.string.vl_word_left)
    val centre = stringResource(R.string.vl_word_centre)
    val right = stringResource(R.string.vl_word_right)
    val parts = seen.sortedWith(compareByDescending<SeenLight> { it.up }.thenBy { it.across }).map { l ->
        val h = when { l.up > 0.7f -> high; l.up >= 0.45f -> mid; else -> low }
        val side = when { l.across < -0.08f -> left; l.across > 0.08f -> right; else -> centre }
        "${colours.getValue(l.colour)} $h $side"
    }
    return stringResource(R.string.vl_lights_words, parts.joinToString("; "))
}

@Composable
private fun NightView(seen: List<SeenLight>, modifier: Modifier = Modifier) {
    val description = lightsInWords(seen)
    Box(
        modifier
            .fillMaxWidth()
            .height(200.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF040B18), Color(0xFF0B1E36))))
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val horizon = size.height * 0.82f
            drawLine(Color(0xFF1C3A5C), Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = 2f)
            val span = size.width * 0.38f
            for (l in seen) {
                val c = Offset(size.width / 2 + l.across * span, horizon - l.up * size.height * 0.72f)
                val col = navColour(l.colour)
                drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.5f), Color.Transparent), c, 26f), 26f, c)
                drawCircle(col, 7f, c)
            }
        }
    }
}

@Composable
private fun DayView(shapes: List<Shape>, modifier: Modifier = Modifier) {
    val ball = stringResource(R.string.vs_word_ball)
    val diamond = stringResource(R.string.vs_word_diamond)
    val coneUp = stringResource(R.string.vs_word_cone_up)
    val coneDown = stringResource(R.string.vs_word_cone_down)
    val words = shapes.joinToString(", ") {
        when (it) { Shape.BALL -> ball; Shape.DIAMOND -> diamond; Shape.CONE_UP -> coneUp; Shape.CONE_DOWN -> coneDown }
    }
    val description = stringResource(R.string.vs_shapes_words, words)
    val ink = Color(0xFF111820)
    Box(
        modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFCFE4F2), Color(0xFFEAF3F8))))
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val sea = h * 0.80f
            drawRect(Color(0xFF6FA3C2), Offset(0f, sea), Size(w, h - sea))
            // A plain hull and wheelhouse, bow to the right.
            val hull = Path().apply {
                moveTo(w * 0.22f, sea - h * 0.10f); lineTo(w * 0.80f, sea - h * 0.12f)
                lineTo(w * 0.74f, sea + h * 0.02f); lineTo(w * 0.28f, sea + h * 0.02f); close()
            }
            drawPath(hull, Color(0xFF3B4A57))
            drawRect(Color(0xFF52626F), Offset(w * 0.30f, sea - h * 0.20f), Size(w * 0.16f, h * 0.10f))
            val mastX = w * 0.55f
            val mastTop = h * 0.08f
            drawLine(ink, Offset(mastX, sea - h * 0.11f), Offset(mastX, mastTop), strokeWidth = 4f)
            val r = h * 0.045f
            var y = mastTop + r * 1.6f
            for (s in shapes) {
                val c = Offset(mastX, y)
                when (s) {
                    Shape.BALL -> drawCircle(ink, r, c)
                    Shape.DIAMOND -> drawPath(Path().apply {
                        moveTo(c.x, c.y - r * 1.3f); lineTo(c.x + r, c.y); lineTo(c.x, c.y + r * 1.3f); lineTo(c.x - r, c.y); close()
                    }, ink)
                    Shape.CONE_UP -> drawPath(Path().apply {
                        moveTo(c.x, c.y - r); lineTo(c.x + r, c.y + r); lineTo(c.x - r, c.y + r); close()
                    }, ink)
                    Shape.CONE_DOWN -> drawPath(Path().apply {
                        moveTo(c.x - r, c.y - r); lineTo(c.x + r, c.y - r); lineTo(c.x, c.y + r); close()
                    }, ink)
                }
                y += r * 3.0f
            }
        }
    }
}

@Composable
private fun VesselDrill() {
    var day by rememberSaveable { mutableStateOf(false) }
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val checked = picked >= 0

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !day, onClick = { if (day) { day = false; picked = -1; seed = Random.nextLong() } }, label = { Text(stringResource(R.string.vl_mode_night)) })
        FilterChip(selected = day, onClick = { if (!day) { day = true; picked = -1; seed = Random.nextLong() } }, label = { Text(stringResource(R.string.vl_mode_day)) })
    }

    val labels: List<String>
    val answerIndex: Int
    val explain: String
    if (day) {
        val round = remember(seed) { VesselDrills.shapesRound(Random(seed)) }
        Text(stringResource(R.string.vs_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        DayView(round.answer.shapes)
        labels = round.options.map { stringResource(it.label) }
        answerIndex = round.options.indexOf(round.answer)
        explain = stringResource(round.answer.explain)
    } else {
        val round = remember(seed) { VesselDrills.lightsRound(Random(seed)) }
        Text(stringResource(R.string.vl_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(stringResource(round.aspect.label), style = MaterialTheme.typography.bodyLarge)
        NightView(round.choices.answer.seenFrom(round.aspect))
        labels = round.choices.options.map { stringResource(it.label) }
        answerIndex = round.choices.options.indexOf(round.choices.answer)
        explain = stringResource(round.choices.answer.explain)
    }
    labels.forEachIndexed { i, label ->
        ChoiceCard(
            selected = picked == i,
            revealRight = checked && i == answerIndex,
            revealWrong = checked && picked == i && i != answerIndex,
            onClick = { if (!checked) { picked = i; asked++; if (i == answerIndex) right++ } },
            description = label,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
    }
    if (checked) {
        Verdict(correct = picked == answerIndex, detail = explain)
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}

// ---------- Encounters: who gives way ----------

@Composable
private fun whereWords(bearing: Int): String = stringResource(
    when (bearing) {
        in 0..7, in 353..359 -> R.string.enc_where_ahead
        in 8..67 -> R.string.enc_where_stbd_bow
        in 68..112 -> R.string.enc_where_stbd_beam
        in 113..172 -> R.string.enc_where_stbd_quarter
        in 173..187 -> R.string.enc_where_astern
        in 188..247 -> R.string.enc_where_port_quarter
        in 248..292 -> R.string.enc_where_port_beam
        else -> R.string.enc_where_port_bow
    },
)

private fun DrawScope.boat(centre: Offset, headingDeg: Float, length: Float, colour: Color) {
    rotate(headingDeg, pivot = centre) {
        val hull = Path().apply {
            moveTo(centre.x, centre.y - length / 2)
            lineTo(centre.x + length * 0.22f, centre.y - length * 0.05f)
            lineTo(centre.x + length * 0.18f, centre.y + length / 2)
            lineTo(centre.x - length * 0.18f, centre.y + length / 2)
            lineTo(centre.x - length * 0.22f, centre.y - length * 0.05f)
            close()
        }
        drawPath(hull, colour)
        drawLine(colour.copy(alpha = 0.55f), Offset(centre.x, centre.y - length / 2), Offset(centre.x, centre.y - length * 1.6f), strokeWidth = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    }
}

@Composable
private fun EncounterPicture(e: Encounter, showSectors: Boolean) {
    val description = stringResource(R.string.enc_picture_words, whereWords(e.bearing), e.bearing, "%.1f".format(e.range), e.heading)
    val own = MaterialTheme.colorScheme.primary
    val other = Color(0xFFE07B1F)
    val sector = MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFDCEAF3), Color(0xFFC4DBEA))))
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height * 0.5f)
            val scale = size.minDimension * 0.38f / 6f
            if (showSectors) {
                // 22.5 degrees abaft each beam: the line between crossing and overtaking.
                for (deg in listOf(112.5, 247.5)) {
                    val r = Math.toRadians(deg)
                    val end = Offset(c.x + (kotlin.math.sin(r) * size.minDimension).toFloat(), c.y - (kotlin.math.cos(r) * size.minDimension).toFloat())
                    drawLine(sector, c, end, strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                }
            }
            boat(c, 0f, size.minDimension * 0.11f, own)
            val b = Math.toRadians(e.bearing.toDouble())
            val p = Offset(c.x + (kotlin.math.sin(b) * e.range * scale).toFloat(), c.y - (kotlin.math.cos(b) * e.range * scale).toFloat())
            boat(p, e.heading.toFloat(), size.minDimension * 0.10f, other)
        }
    }
}

@Composable
private fun EncounterDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val e = remember(seed) { EncounterDrills.next(Random(seed)) }
    val options = EncounterVerdict.entries
    val answer = options.indexOf(e.verdict)
    val checked = picked >= 0

    Text(stringResource(R.string.enc_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.enc_you_are, stringResource(e.own.label)), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.enc_she_is, stringResource(e.other.label)), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.enc_setting), style = MaterialTheme.typography.bodyMedium)
        }
    }
    EncounterPicture(e, showSectors = checked)
    Text(stringResource(R.string.enc_key), style = MaterialTheme.typography.bodySmall)
    options.forEachIndexed { i, v ->
        val label = stringResource(v.label)
        ChoiceCard(
            selected = picked == i,
            revealRight = checked && i == answer,
            revealWrong = checked && picked == i && i != answer,
            onClick = { if (!checked) { picked = i; asked++; if (i == answer) right++ } },
            description = label,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
    }
    if (checked) {
        Verdict(correct = picked == answer, detail = stringResource(e.reason.explain, stringResource(e.other.label)))
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}

// ---------- Radar plot: CPA, TCPA, relative speed ----------

private fun plain1(v: Double): String =
    java.math.BigDecimal(v).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

@Composable
private fun PlotPicture(p: RadarPlot, solved: Boolean) {
    val description = stringResource(
        R.string.plot_picture_words,
        deg(p.r.bearing), "%.1f".format(p.r.range), deg(p.m.bearing), "%.1f".format(p.m.range),
    )
    val ring = MaterialTheme.colorScheme.outline
    val target = Color(0xFFE07B1F)
    val line = MaterialTheme.colorScheme.primary
    val rLabel = stringResource(R.string.plot_label_r)
    val mLabel = stringResource(R.string.plot_label_m)
    val textColour = MaterialTheme.colorScheme.onSurface
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge.copy(color = textColour)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = description },
    ) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val perMile = size.minDimension / 2 / 6f
            fun at(pt: PlotPoint) = Offset(c.x + (pt.x * perMile).toFloat(), c.y - (pt.y * perMile).toFloat())
            for (n in 1..6) {
                drawCircle(ring, perMile * n, c, style = Stroke(width = if (n % 2 == 0) 2f else 1f))
            }
            drawLine(ring, Offset(c.x, c.y - perMile * 6), Offset(c.x, c.y + perMile * 6), strokeWidth = 1f)
            drawLine(ring, Offset(c.x - perMile * 6, c.y), Offset(c.x + perMile * 6, c.y), strokeWidth = 1f)
            drawCircle(line, 6f, c)
            val r = at(p.r)
            val m = at(p.m)
            if (solved) {
                // DRM line from R through M, run on past the CPA point.
                val dx = m.x - r.x
                val dy = m.y - r.y
                val len = kotlin.math.hypot(dx, dy)
                val far = Offset(m.x + dx / len * size.minDimension, m.y + dy / len * size.minDimension)
                drawLine(line, r, far, strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f)))
                val cpa = at(p.cpaPoint)
                drawLine(target, c, cpa, strokeWidth = 3f)
                drawCircle(target, 6f, cpa)
            }
            drawCircle(target, 9f, r, style = Stroke(width = 3f))
            drawCircle(target, 9f, m)
            drawText(measurer, rLabel, Offset(r.x + 12f, r.y - 30f), labelStyle)
            drawText(measurer, mLabel, Offset(m.x + 12f, m.y - 30f), labelStyle)
        }
    }
}

@Composable
private fun PlotDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val p = remember(seed) { RadarPlots.next(Random(seed)) }
    val answer = p.choices.indexOf(p.answer)
    val checked = picked >= 0
    val unit = stringResource(p.ask.unit)

    Text(stringResource(R.string.plot_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Text(stringResource(R.string.plot_setup), style = MaterialTheme.typography.bodyMedium)
    PlotPicture(p, solved = checked)
    Text(stringResource(p.ask.prompt), style = MaterialTheme.typography.titleMedium)
    p.choices.forEachIndexed { i, v ->
        val label = "${plain1(v)} $unit"
        ChoiceCard(
            selected = picked == i,
            revealRight = checked && i == answer,
            revealWrong = checked && picked == i && i != answer,
            onClick = { if (!checked) { picked = i; asked++; if (i == answer) right++ } },
            description = label,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(label, style = MaterialTheme.typography.titleMedium) }
    }
    if (checked) {
        val rm = "%.1f".format(p.relSpeed / 10.0)
        Verdict(
            correct = picked == answer,
            detail = stringResource(R.string.plot_working, rm, p.relSpeed, plain1(p.cpa), "%.1f".format(p.relSpeed * p.tcpaMinutes / 60.0), p.tcpaMinutes),
        )
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}

// ---------- Risk of collision: steady bearing ----------

private fun deg(b: Int): String = "%03d°".format(b)

@Composable
private fun RiskDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    val problem = remember(seed) { BearingDrills.problem(Random(seed)) }
    val options = BearingVerdict.entries
    val answer = options.indexOf(problem.verdict)
    val checked = picked >= 0

    Text(stringResource(R.string.risk_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.risk_own, deg(problem.heading), problem.speed), style = MaterialTheme.typography.bodyLarge)
            problem.seen.forEach { o ->
                Text(
                    stringResource(R.string.risk_obs, o.minute, deg(o.bearing), "%.1f".format(o.range)),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
    options.forEachIndexed { i, v ->
        val label = stringResource(v.label)
        ChoiceCard(
            selected = picked == i,
            revealRight = checked && i == answer,
            revealWrong = checked && picked == i && i != answer,
            onClick = { if (!checked) { picked = i; asked++; if (i == answer) right++ } },
            description = label,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
    }
    if (checked) {
        val a = problem.seen.first()
        val b = problem.seen.last()
        Verdict(
            correct = picked == answer,
            detail = stringResource(problem.verdict.explain, deg(a.bearing), deg(b.bearing), "%.1f".format(a.range), "%.1f".format(b.range)),
        )
        Text(stringResource(R.string.risk_rule7_note), style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}

// ---------- Sound signals ----------

@Composable
private fun blastWords(blasts: List<Blast>): String {
    val short = stringResource(R.string.sound_word_short)
    val rapid = stringResource(R.string.sound_word_rapid)
    val long = stringResource(R.string.sound_word_prolonged)
    return blasts.joinToString(", ") { when (it) { Blast.SHORT -> short; Blast.RAPID -> rapid; Blast.PROLONGED -> long } }
}

/** The blasts drawn as bars, long for prolonged and short for short, for people who cannot hear the tone. */
@Composable
private fun BlastBars(blasts: List<Blast>) {
    val words = blastWords(blasts)
    val bar = MaterialTheme.colorScheme.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = words },
    ) {
        blasts.forEach { b ->
            Box(
                Modifier
                    .height(16.dp)
                    .size(width = (b.seconds * 16).dp, height = 16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(bar),
            )
        }
    }
}

@Composable
private fun SoundDrill() {
    var seed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var picked by rememberSaveable { mutableIntStateOf(-1) }
    var asked by rememberSaveable { mutableIntStateOf(0) }
    var right by rememberSaveable { mutableIntStateOf(0) }
    var showBars by rememberSaveable { mutableStateOf(false) }
    val round: Choices<SoundSignal> = remember(seed) { SoundDrills.round(Random(seed)) }
    val checked = picked >= 0
    val answer = round.answer
    var track by remember { mutableStateOf<AudioTrack?>(null) }
    DisposableEffect(Unit) { onDispose { track?.release() } }
    fun play() {
        track?.release()
        track = runCatching { playWhistle(Whistle.samples(answer.blasts)) }.getOrNull()
    }

    Text(stringResource(R.string.sound_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(stringResource(answer.setting.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
    }
    Button(onClick = { play() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sound_play)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = showBars, onCheckedChange = { showBars = it })
        Text(stringResource(R.string.sound_show_bars), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
    }
    if (showBars || checked) BlastBars(answer.blasts)
    round.options.forEachIndexed { i, option ->
        val label = stringResource(option.meaning)
        ChoiceCard(
            selected = picked == i,
            revealRight = checked && option == answer,
            revealWrong = checked && picked == i && option != answer,
            onClick = { if (!checked) { picked = i; asked++; if (option == answer) right++ } },
            description = label,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(label, style = MaterialTheme.typography.bodyLarge) }
    }
    if (checked) {
        Verdict(
            correct = round.options[picked] == answer,
            detail = stringResource(R.string.sound_answer, blastWords(answer.blasts), stringResource(answer.meaning)),
        )
        Button(onClick = { seed = Random.nextLong(); picked = -1 }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.signals_next))
        }
    }
    ScoreLine(right, asked)
}

private fun playWhistle(samples: ShortArray): AudioTrack {
    val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(Whistle.SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(samples.size * 2)
        .build()
    track.write(samples, 0, samples.size)
    track.play()
    return track
}

// ---------- MAYDAY ----------

@Composable
private fun maydayWords(part: MaydayPart, s: MaydayScenario): String {
    val vessel = stringResource(s.vessel)
    return when (part) {
        MaydayPart.MAYDAY_3 -> stringResource(R.string.mayday_say_mayday3)
        MaydayPart.THIS_IS -> stringResource(R.string.mayday_say_this_is)
        MaydayPart.NAME_3 -> stringResource(R.string.mayday_say_name3, vessel)
        MaydayPart.CALL_SIGN -> stringResource(R.string.mayday_say_call_sign)
        MaydayPart.MAYDAY_1 -> stringResource(R.string.mayday_say_mayday1)
        MaydayPart.NAME_1 -> stringResource(R.string.mayday_say_name1, vessel)
        MaydayPart.POSITION -> stringResource(s.position)
        MaydayPart.NATURE -> stringResource(s.nature)
        MaydayPart.ASSISTANCE -> stringResource(s.help)
        MaydayPart.OTHER -> stringResource(s.other)
        MaydayPart.OVER -> stringResource(R.string.mayday_say_over)
    }
}

@Composable
private fun MaydayDrill() {
    var scenarioIndex by rememberSaveable { mutableIntStateOf(Random.nextInt(MaydayScenario.entries.size)) }
    var placedCount by rememberSaveable { mutableIntStateOf(0) }
    var slips by rememberSaveable { mutableIntStateOf(0) }
    var shuffleSeed by rememberSaveable { mutableLongStateOf(Random.nextLong()) }
    var lastSlip by rememberSaveable { mutableStateOf(false) }
    val scenario = MaydayScenario.entries[scenarioIndex]
    val build = MaydayBuild(MaydayPart.entries.take(placedCount), slips)
    val jumbled = remember(shuffleSeed) { MaydayPart.entries.shuffled(Random(shuffleSeed)) }

    Text(stringResource(R.string.signals_mayday_heading), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(stringResource(scenario.brief), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
    }
    Text(stringResource(R.string.signals_mayday_help), style = MaterialTheme.typography.bodyMedium)

    if (build.placed.isNotEmpty()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.signals_mayday_so_far), style = MaterialTheme.typography.titleSmall)
                build.placed.forEachIndexed { i, part ->
                    Text("${i + 1}. " + maydayWords(part, scenario), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }

    if (!build.done) {
        if (lastSlip) {
            Text(
                stringResource(R.string.signals_mayday_slip),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Text(stringResource(R.string.signals_mayday_next), style = MaterialTheme.typography.titleSmall)
        jumbled.filter { it !in build.placed }.forEach { part ->
            OutlinedButton(
                onClick = {
                    val after = build.tap(part)
                    lastSlip = after.slips > build.slips
                    placedCount = after.placed.size
                    slips = after.slips
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(part.label)) }
        }
    } else {
        Verdict(
            correct = slips == 0,
            detail = if (slips == 0) stringResource(R.string.signals_mayday_clean)
            else LocalContext.current.resources.getQuantityString(R.plurals.signals_mayday_slips, slips, slips),
        )
        Text(stringResource(R.string.signals_mayday_after), style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = {
                scenarioIndex = (scenarioIndex + 1) % MaydayScenario.entries.size
                placedCount = 0; slips = 0; lastSlip = false; shuffleSeed = Random.nextLong()
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.signals_mayday_again)) }
    }
}
