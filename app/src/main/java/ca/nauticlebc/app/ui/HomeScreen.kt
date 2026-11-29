package ca.nauticlebc.app.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.content.ContentBundle

private data class TicketCard(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    @StringRes val coverRes: Int,
    /** Accent colour for this ticket's stripe and coverage notice. */
    val accent: Color,
)

private val tickets = listOf(
    TicketCard("bridge-watch-rating", R.string.ticket_bridge_watch, R.string.ticket_bridge_watch_desc,
        R.string.ticket_cover_bridge_watch, Color(0xFF2E6DA4)),
    TicketCard("master-limited-60gt", R.string.ticket_master_limited, R.string.ticket_master_limited_desc,
        R.string.ticket_cover_master_limited, Color(0xFF0B3C5D)),
    TicketCard("svmo", R.string.ticket_svmo, R.string.ticket_svmo_desc,
        R.string.ticket_cover_svmo, Color(0xFF8C6A32)),
    TicketCard("fishing-master-4", R.string.ticket_fishing_master, R.string.ticket_fishing_master_desc,
        R.string.ticket_cover_fishing_master, Color(0xFF1B7F8C)),
    TicketCard("svop", R.string.ticket_svop, R.string.ticket_svop_desc,
        R.string.ticket_cover_svop, Color(0xFFB4413A)),
    TicketCard("pcoc", R.string.ticket_pcoc, R.string.ticket_pcoc_desc,
        R.string.ticket_cover_pcoc, Color(0xFFC77A12)),
)

/** Title string for a ticket id, or null when unknown. */
fun ticketTitleRes(ticketId: String): Int? = tickets.firstOrNull { it.id == ticketId }?.titleRes

/** What a ticket lets you do, or null when unknown. */
fun ticketCoverRes(ticketId: String): Int? = tickets.firstOrNull { it.id == ticketId }?.coverRes

/** Accent colour for a ticket, or null when unknown. */
fun ticketAccent(ticketId: String): Color? = tickets.firstOrNull { it.id == ticketId }?.accent

/** Title string for a module id, falling back to the raw id for modules without a title. */
fun moduleTitleRes(moduleId: String): Int? = when (moduleId) {
    "colregs" -> R.string.module_colregs
    "tides" -> R.string.module_tides
    "bridge-watch" -> R.string.module_bridge_watch
    "sixty-ton" -> R.string.module_sixty_ton
    "seamanship" -> R.string.module_seamanship
    "chartwork" -> R.string.module_chartwork
    "stability" -> R.string.module_stability
    "radio" -> R.string.module_radio
    "meteorology" -> R.string.module_meteorology
    "canadian-regulations" -> R.string.module_canadian_regulations
    "radar" -> R.string.module_radar
    "electronic-navigation" -> R.string.module_electronic_navigation
    "machinery" -> R.string.module_machinery
    "fishing" -> R.string.module_fishing
    "svop" -> R.string.module_svop
    "pcoc" -> R.string.module_pcoc
    "fm4-overview" -> R.string.module_fm4_overview
    "fm4-chartwork" -> R.string.module_fm4_chartwork
    "fm4-navigation-safety" -> R.string.module_fm4_navigation_safety
    "fm4-stability-construction" -> R.string.module_fm4_stability_construction
    "fm4-oral" -> R.string.module_fm4_oral
    else -> null
}

/** Keeps a saved ticket only when it is one this app knows. */
fun resolveTicket(saved: String?): String =
    if (tickets.any { it.id == saved }) saved!! else tickets.first().id

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    dueCount: Int,
    ticketId: String,
    mockEnabled: Boolean,
    oralEnabled: Boolean,
    onStart: () -> Unit,
    onOpenMock: () -> Unit,
    onOpenChart: () -> Unit,
    onOpenOral: () -> Unit,
    onOpenAlmanac: () -> Unit,
    onOpenTicket: (String) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.today_title)) },
                colors = nauticalTopAppBarColors(),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeroBanner()
            Text(
                stringResource(R.string.home_tickets_heading),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            tickets.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { ticket ->
                        HomeTicketCard(
                            ticket = ticket,
                            current = ticket.id == ticketId,
                            onClick = { onOpenTicket(ticket.id) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Text(
                stringResource(R.string.home_study_heading),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = dueCount.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (dueCount == 0) stringResource(R.string.today_nothing)
                        else stringResource(R.string.today_to_go_over),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onStart,
                        enabled = dueCount > 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.today_start))
                    }
                }
            }
            TodayRow(stringResource(R.string.today_mock), mockEnabled, onOpenMock)
            TodayRow(stringResource(R.string.today_chart), true, onOpenChart)
            TodayRow(
                title = stringResource(R.string.today_oral),
                enabled = oralEnabled,
                onClick = onOpenOral,
                note = if (oralEnabled) null else stringResource(R.string.today_oral_unavailable),
            )
            TodayRow(
                title = stringResource(R.string.today_almanac),
                enabled = true,
                onClick = onOpenAlmanac,
                note = stringResource(R.string.today_almanac_note),
            )
            Text(
                text = stringResource(R.string.study_aid_notice),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
    }
}

/** The painting across the top, with the app name over a soft dark fade so the words stay readable. */
@Composable
private fun HeroBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp)),
    ) {
        Image(
            painter = painterResource(R.drawable.home_art),
            contentDescription = stringResource(R.string.home_art_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color(0xCC07283F),
                    ),
                ),
        )
        Text(
            stringResource(R.string.home_art_credit),
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xE6FFFFFF),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .background(Color(0x66000000), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
                // The credit is already read out with the picture's description.
                .clearAndSetSemantics { },
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        ) {
            Text(
                stringResource(R.string.home_hero_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.home_hero_sub),
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFE5F0F4),
            )
        }
    }
}

@Composable
private fun HomeTicketCard(ticket: TicketCard, current: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.clickable(
            onClickLabel = stringResource(R.string.module_open_action),
            onClick = onClick,
        ),
        border = if (current) BorderStroke(2.dp, ticket.accent) else null,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(ticket.accent),
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(stringResource(ticket.titleRes), style = MaterialTheme.typography.titleMedium)
                if (current) {
                    Text(
                        stringResource(R.string.home_ticket_current),
                        style = MaterialTheme.typography.labelLarge,
                        color = ticket.accent,
                    )
                }
            }
        }
    }
}

/** Coloured notice saying what a ticket lets you do. Shown at the top of each ticket's screen. */
@Composable
fun TicketCoverNotice(ticketId: String, modifier: Modifier = Modifier) {
    val coverRes = ticketCoverRes(ticketId) ?: return
    val accent = ticketAccent(ticketId) ?: MaterialTheme.colorScheme.primary
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.ticket_cover_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(coverRes), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.ticket_cover_check), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun TodayRow(title: String, enabled: Boolean, onClick: () -> Unit, note: String? = null) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (note != null) {
                Text(note, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun TicketListScreen(
    bundle: Result<ContentBundle>?,
    onOpenTicket: (String) -> Unit,
    onBack: () -> Unit,
) {
    NauticleScaffold(title = stringResource(R.string.tickets_title), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tickets) { ticket ->
                val count = bundle?.getOrNull()?.lessons?.count { ticket.id in it.tickets }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            onClickLabel = stringResource(R.string.module_open_action),
                            onClick = { onOpenTicket(ticket.id) },
                        ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(ticket.titleRes), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(ticket.descRes), style = MaterialTheme.typography.bodyMedium)
                        if (count != null) {
                            Text(
                                if (count == 0) stringResource(R.string.module_coming_soon)
                                else stringResource(R.string.ticket_lesson_count, count),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    text = stringResource(R.string.study_aid_notice),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        }
    }
}
