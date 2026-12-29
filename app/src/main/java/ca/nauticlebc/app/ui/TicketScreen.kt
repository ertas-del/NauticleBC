package ca.nauticlebc.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.content.ContentBundle
import ca.nauticlebc.app.oral.OralCards

private val MODULE_ORDER = listOf(
    "bridge-watch", "sixty-ton", "colregs", "seamanship", "knots", "chartwork", "tides", "stability", "meteorology",
    "radio", "radar", "electronic-navigation", "canadian-regulations", "machinery", "fishing", "net-mending", "log-towing", "pilotage",
    "svop", "pcoc", "m150-overview", "m150-stability-construction", "m150-chartwork", "m150-ship-knowledge",
    "m150-meteorology", "m150-oral", "fm4-overview", "fm4-chartwork", "fm4-navigation-safety", "fm4-stability-construction", "fm4-oral",
    "first-aid", "med-dvs",
) + ca.nauticlebc.app.content.TicketSections.order

/** Tickets with these subjects get the practice sums card. */
private val DRILL_MODULES = setOf("chartwork", "fm4-chartwork", "svop")

/** Everything for one ticket: its subjects (modules) with lesson counts, then its mock exams. */
@Composable
fun TicketScreen(
    ticketId: String,
    bundle: ContentBundle,
    onOpenModule: (String) -> Unit,
    onOpenMocks: () -> Unit,
    onOpenDrills: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenOral: () -> Unit,
    onBack: () -> Unit,
    onOpenTicket: ((String) -> Unit)? = null,
    progress: Map<String, ca.nauticlebc.app.progress.LessonProgress> = emptyMap(),
) {
    val ticketBundle = remember(bundle, ticketId) { bundle.forTicket(ticketId) }
    val modules = remember(ticketBundle) {
        ticketBundle.lessons.groupBy { it.module }
            .map { (module, lessons) -> module to lessons.size }
            .sortedBy { (module, _) -> MODULE_ORDER.indexOf(module).let { if (it < 0) MODULE_ORDER.size else it } }
    }
    val titleRes = ticketTitleRes(ticketId)
    val title = if (titleRes != null) stringResource(titleRes) else ticketId

    NauticleScaffold(title = title, onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // What the ticket covers, and the ways up from it and into it, in one box.
            val up = bundle.pathwaysFrom(ticketId)
            val into = bundle.pathwaysTo(ticketId)
            if (ticketCoverRes(ticketId) != null) {
                item(key = "cover") {
                    val accent = ticketAccent()
                    TicketCoverNotice(ticketId, modifier = Modifier.padding(top = 8.dp)) {
                        (up.map { it to R.string.pathway_moving_up } + into.map { it to R.string.pathway_how_to_get_here }).forEach { (p, heading) ->
                            HorizontalDivider(Modifier.padding(vertical = 14.dp), color = accent.copy(alpha = 0.35f))
                            PathwayContent(p, heading, onOpenTicket)
                        }
                    }
                }
            } else {
                items(up, key = { "up-" + it.id }) { p -> PathwayCard(p, R.string.pathway_moving_up, onOpenTicket) }
                items(into, key = { "in-" + it.id }) { p -> PathwayCard(p, R.string.pathway_how_to_get_here, onOpenTicket) }
            }
            if (ticketBundle.lessons.isNotEmpty()) {
                item(key = "exam-date") {
                    val done = ticketBundle.lessons.count { progress[it.id]?.completed == true }
                    ExamDateCard(ticketId, ticketBundle.lessons.size, done)
                }
            }
            if (modules.isEmpty()) {
                item {
                    Text(stringResource(R.string.ticket_empty), style = MaterialTheme.typography.bodyLarge)
                }
            }
            items(modules, key = { it.first }) { (module, count) ->
                val moduleTitleRes = moduleTitleRes(module)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            onClickLabel = stringResource(R.string.module_open_action),
                            onClick = { onOpenModule(module) },
                        ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            if (moduleTitleRes != null) stringResource(moduleTitleRes) else module,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        moduleDescRes(module)?.let { desc ->
                            Text(stringResource(desc), style = MaterialTheme.typography.bodyMedium)
                        }
                        val inModule = ticketBundle.lessons.filter { it.module == module }
                        val done = inModule.count { progress[it.id]?.completed == true }
                        val scores = inModule.mapNotNull { progress[it.id]?.best }.filter { it.total > 0 }
                        val line = buildString {
                            append(
                                if (done == 0) androidx.compose.ui.platform.LocalContext.current.resources.getQuantityString(R.plurals.ticket_lesson_count, count, count)
                                else stringResource(R.string.module_progress, done, count),
                            )
                            if (scores.isNotEmpty()) {
                                val avg = scores.sumOf { it.percent } / scores.size
                                append(stringResource(R.string.module_quiz_average, avg))
                            }
                        }
                        Text(
                            line,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (modules.any { (module, _) -> module in DRILL_MODULES }) {
                item(key = "drills") {
                    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDrills)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.drill_card_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.drill_card_desc), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (bundle.charts.isNotEmpty() && modules.any { (module, _) -> module in DRILL_MODULES }) {
                item(key = "charts") {
                    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenCharts)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.chart_card_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.chart_card_desc), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (ticketId in OralCards.tickets) {
                item(key = "oral") {
                    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenOral)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.oral_card_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.oral_card_desc), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (ticketBundle.mockExams.isNotEmpty()) {
                item(key = "mock-exams") {
                    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenMocks)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.mock_card_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.mock_card_desc), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.study_aid_notice),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        }
    }
}
