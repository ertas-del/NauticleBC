package ca.nauticlebc.app.ui

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.ColumnScope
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
import ca.nauticlebc.app.BuildConfig
import ca.nauticlebc.app.content.ContentBundle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import ca.nauticlebc.app.content.Pathway
import ca.nauticlebc.app.update.UpdateCheck
import ca.nauticlebc.app.update.ReleaseInfo
import ca.nauticlebc.app.news.WhatsNew
import ca.nauticlebc.app.account.AccountRepository
import ca.nauticlebc.app.account.Cloud
import ca.nauticlebc.app.account.Testers
import kotlinx.coroutines.launch
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

/** How the tickets are grouped on the home screen and the ticket list. */
private enum class TicketGroup(@StringRes val title: Int) {
    DECK(R.string.ticket_group_deck),
    SMALL(R.string.ticket_group_small),
    RADIO(R.string.ticket_group_radio),
    SAFETY(R.string.ticket_group_safety),
}

private data class TicketCard(
    val group: TicketGroup,
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    @StringRes val coverRes: Int,
    /** Painting shown on the ticket's card, in the ticket list and on the ticket screen. */
    @DrawableRes val artRes: Int,
)

private val tickets = listOf(
    TicketCard(TicketGroup.DECK, "bridge-watch-rating", R.string.ticket_bridge_watch, R.string.ticket_bridge_watch_desc,
        R.string.ticket_cover_bridge_watch, R.drawable.ticket_art_bridge_watch),
    TicketCard(TicketGroup.DECK, "master-limited-60gt", R.string.ticket_master_limited, R.string.ticket_master_limited_desc,
        R.string.ticket_cover_master_limited, R.drawable.ticket_art_master_limited),
    TicketCard(TicketGroup.DECK, "master-150gt-domestic", R.string.ticket_master_150, R.string.ticket_master_150_desc,
        R.string.ticket_cover_master_150, R.drawable.ticket_art_master_150),
    TicketCard(TicketGroup.DECK, "fishing-master-4", R.string.ticket_fishing_master, R.string.ticket_fishing_master_desc,
        R.string.ticket_cover_fishing_master, R.drawable.ticket_art_fishing_master),
    TicketCard(TicketGroup.SMALL, "svop", R.string.ticket_svop, R.string.ticket_svop_desc,
        R.string.ticket_cover_svop, R.drawable.ticket_art_svop),
    TicketCard(TicketGroup.SMALL, "pcoc", R.string.ticket_pcoc, R.string.ticket_pcoc_desc,
        R.string.ticket_cover_pcoc, R.drawable.ticket_art_pcoc),
    TicketCard(TicketGroup.SMALL, "svmo", R.string.ticket_svmo, R.string.ticket_svmo_desc,
        R.string.ticket_cover_svmo, R.drawable.ticket_art_svmo),
    TicketCard(TicketGroup.RADIO, "roc-m", R.string.ticket_roc_m, R.string.ticket_roc_m_desc,
        R.string.ticket_cover_roc_m, R.drawable.ticket_art_roc_m),
    TicketCard(TicketGroup.RADIO, "roc-mc", R.string.ticket_roc_mc, R.string.ticket_roc_mc_desc,
        R.string.ticket_cover_roc_mc, R.drawable.ticket_art_roc_mc),
    TicketCard(TicketGroup.SAFETY, "med-dvs", R.string.ticket_med_dvs, R.string.ticket_med_dvs_desc,
        R.string.ticket_cover_med_dvs, R.drawable.ticket_art_med_dvs),
    TicketCard(TicketGroup.SAFETY, "marine-basic-first-aid", R.string.ticket_first_aid, R.string.ticket_first_aid_desc,
        R.string.ticket_cover_first_aid, R.drawable.ticket_art_first_aid),
)

/** Title string for a ticket id, or null when unknown. */
fun ticketTitleRes(ticketId: String): Int? = tickets.firstOrNull { it.id == ticketId }?.titleRes

/** What a ticket lets you do, or null when unknown. */
fun ticketCoverRes(ticketId: String): Int? = tickets.firstOrNull { it.id == ticketId }?.coverRes

/** Painting for a ticket, or null when unknown. */
fun ticketArtRes(ticketId: String): Int? = tickets.firstOrNull { it.id == ticketId }?.artRes

/** Every ticket shares the app's accent colour, so the screens read as one set. */
@Composable
internal fun ticketAccent(): Color = MaterialTheme.colorScheme.primary

/** The ticket's painting, cropped to fill [modifier]. Decorative: the title beside it names the ticket. */
@Composable
fun TicketArt(ticketId: String, modifier: Modifier = Modifier) {
    val res = ticketArtRes(ticketId) ?: return
    Image(
        painter = painterResource(res),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/** Title string for a module id, falling back to the raw id for modules without a title. */
/** One-line description of a module for the ticket screen, or null if it has none. */
fun moduleDescRes(moduleId: String): Int? = when (moduleId) {
    "colregs" -> R.string.module_colregs_desc
    "tides" -> R.string.module_tides_desc
    "bridge-watch" -> R.string.module_bridge_watch_desc
    "sixty-ton" -> R.string.module_sixty_ton_desc
    "seamanship" -> R.string.module_seamanship_desc
    "knots" -> R.string.module_knots_desc
    "net-mending" -> R.string.module_net_mending_desc
    "log-towing" -> R.string.module_log_towing_desc
    "pilotage" -> R.string.module_pilotage_desc
    "chartwork" -> R.string.module_chartwork_desc
    "stability" -> R.string.module_stability_desc
    "radio" -> R.string.module_radio_desc
    "meteorology" -> R.string.module_meteorology_desc
    "canadian-regulations" -> R.string.module_canadian_regulations_desc
    "radar" -> R.string.module_radar_desc
    "electronic-navigation" -> R.string.module_electronic_navigation_desc
    "machinery" -> R.string.module_machinery_desc
    "fishing" -> R.string.module_fishing_desc
    "svop" -> R.string.module_svop_desc
    "pcoc" -> R.string.module_pcoc_desc
    "fm4-overview" -> R.string.module_fm4_overview_desc
    "fm4-chartwork" -> R.string.module_fm4_chartwork_desc
    "fm4-navigation-safety" -> R.string.module_fm4_navigation_safety_desc
    "fm4-stability-construction" -> R.string.module_fm4_stability_construction_desc
    "fm4-oral" -> R.string.module_fm4_oral_desc
    "m150-overview" -> R.string.module_m150_overview_desc
    "m150-stability-construction" -> R.string.module_m150_stability_construction_desc
    "m150-ship-knowledge" -> R.string.module_m150_ship_knowledge_desc
    "m150-chartwork" -> R.string.module_m150_chartwork_desc
    "m150-meteorology" -> R.string.module_m150_meteorology_desc
    "m150-oral" -> R.string.module_m150_oral_desc
    "first-aid" -> R.string.module_first_aid_desc
    "med-dvs" -> R.string.module_med_dvs_desc
    "med-dvs.course" -> R.string.module_med_course_desc
    "med-dvs.fire" -> R.string.module_med_fire_desc
    "med-dvs.emergencies" -> R.string.module_med_emergencies_desc
    "med-dvs.survival" -> R.string.module_med_survival_desc
    "med-dvs.rescue" -> R.string.module_med_rescue_desc
    else -> null
}

fun moduleTitleRes(moduleId: String): Int? = when (moduleId) {
    "colregs" -> R.string.module_colregs
    "tides" -> R.string.module_tides
    "bridge-watch" -> R.string.module_bridge_watch
    "sixty-ton" -> R.string.module_sixty_ton
    "seamanship" -> R.string.module_seamanship
    "knots" -> R.string.module_knots
    "net-mending" -> R.string.module_net_mending
    "log-towing" -> R.string.module_log_towing
    "pilotage" -> R.string.module_pilotage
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
    "m150-overview" -> R.string.module_m150_overview
    "m150-stability-construction" -> R.string.module_m150_stability_construction
    "m150-ship-knowledge" -> R.string.module_m150_ship_knowledge
    "m150-chartwork" -> R.string.module_m150_chartwork
    "m150-meteorology" -> R.string.module_m150_meteorology
    "m150-oral" -> R.string.module_m150_oral
    "first-aid" -> R.string.module_first_aid
    "med-dvs" -> R.string.module_med_dvs
    "med-dvs.course" -> R.string.module_med_course
    "med-dvs.fire" -> R.string.module_med_fire
    "med-dvs.emergencies" -> R.string.module_med_emergencies
    "med-dvs.survival" -> R.string.module_med_survival
    "med-dvs.rescue" -> R.string.module_med_rescue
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
    onOpenMap: () -> Unit,
    onOpenSeaTime: () -> Unit,
    onOpenLogbook: () -> Unit = {},
    onOpenSignals: () -> Unit,
    onOpenTicket: (String) -> Unit,
    upgrades: List<Pathway> = emptyList(),
    onOpenAccount: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenModule: (String) -> Unit = {},
    onOpenGuide: () -> Unit = {},
) {
    var showLook by rememberSaveable { mutableStateOf(false) }
    if (showLook) LookDialog(LocalContext.current, onDismiss = { showLook = false })
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            stringResource(R.string.home_hero_title),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            stringResource(R.string.home_hero_sub),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCFE0EA),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    HeaderButton(HeaderIcon.SEARCH, stringResource(R.string.search_action), onOpenSearch)
                    HeaderButton(HeaderIcon.COLOURS, stringResource(R.string.today_look), { showLook = true })
                    HeaderButton(HeaderIcon.ACCOUNT, stringResource(R.string.account_action), onOpenAccount)
                },
                colors = nauticalTopAppBarColors(),
            )
        },
    ) { padding ->
        NewsAndUpdates(onOpenGuide) { latest, openNews ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (latest != null) UpdateBanner(latest)
            HeroBanner()
            // The how-to guide sits first, above the tickets, so a new user sees it straight away.
            Card(modifier = Modifier.fillMaxWidth()) {
                SectionRow(stringResource(R.string.today_guide), stringResource(R.string.today_guide_note), true, onOpenGuide, last = true)
            }
            Text(
                stringResource(R.string.home_tickets_heading),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            // Grouped by kind of ticket, two to a row; a ticket left on its own takes the full row.
            TicketGroup.entries.forEach { group ->
                val inGroup = tickets.filter { it.group == group }
                Text(
                    stringResource(group.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() },
                )
                inGroup.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { ticket ->
                            HomeTicketCard(
                                ticket = ticket,
                                current = ticket.id == ticketId,
                                onClick = { onOpenTicket(ticket.id) },
                                wide = row.size == 1,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
            if (upgrades.isNotEmpty()) {
                UpgradeNotice(
                    upgrades = upgrades,
                    onOpen = { onOpenTicket(ticketId) },
                )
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
            HomeSection(stringResource(R.string.home_section_learn)) {
                SectionRow(stringResource(R.string.today_map), stringResource(R.string.today_map_note), true, onOpenMap)
                SectionRow(stringResource(R.string.module_knots), stringResource(R.string.module_knots_desc), true, { onOpenModule("knots") })
                SectionRow(stringResource(R.string.module_log_towing), stringResource(R.string.module_log_towing_desc), true, { onOpenModule("log-towing") })
                SectionRow(stringResource(R.string.module_net_mending), stringResource(R.string.module_net_mending_desc), true, { onOpenModule("net-mending") })
                SectionRow(stringResource(R.string.module_pilotage), stringResource(R.string.module_pilotage_desc), true, { onOpenModule("pilotage") }, last = true)
            }
            HomeSection(stringResource(R.string.home_section_practise)) {
                SectionRow(stringResource(R.string.today_mock), stringResource(R.string.today_mock_note), mockEnabled, onOpenMock)
                SectionRow(stringResource(R.string.today_signals), stringResource(R.string.today_signals_note), true, onOpenSignals)
                SectionRow(stringResource(R.string.today_chart), stringResource(R.string.today_chart_note), true, onOpenChart)
                SectionRow(
                    stringResource(R.string.today_oral),
                    stringResource(if (oralEnabled) R.string.today_oral_note else R.string.today_oral_unavailable),
                    oralEnabled,
                    onOpenOral,
                    last = true,
                )
            }
            HomeSection(stringResource(R.string.home_section_records)) {
                SectionRow(stringResource(R.string.today_logbook), stringResource(R.string.today_logbook_note), true, onOpenLogbook)
                SectionRow(stringResource(R.string.today_seatime), stringResource(R.string.today_seatime_note), true, onOpenSeaTime, last = true)
            }
            HomeSection(stringResource(R.string.home_section_reference)) {
                SectionRow(stringResource(R.string.today_almanac), stringResource(R.string.today_almanac_note), true, onOpenAlmanac, last = true)
            }
            HomeSection(stringResource(R.string.home_section_app)) {
                SectionRow(stringResource(R.string.today_news), stringResource(R.string.today_news_note), true, openNews, last = true)
            }
            Text(
                text = stringResource(R.string.dedication),
                style = MaterialTheme.typography.titleSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 4.dp),
            )
            Text(
                text = stringResource(R.string.study_aid_notice),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
        }
    }
}

/**
 * Checks quietly for a newer build and shows the welcome or what's new dialog once after an update. Passes the
 * newer release (or null) and a way to open the dialog again to [content].
 */
@Composable
private fun NewsAndUpdates(onOpenGuide: () -> Unit, content: @Composable (latest: ReleaseInfo?, openNews: () -> Unit) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val news = remember { WhatsNew.load(context) }
    var latest by remember { mutableStateOf<ReleaseInfo?>(null) }
    var state by remember { mutableStateOf(if (BuildConfig.PLAY_STORE) UpdateState.STORE else UpdateState.CHECKING) }
    val seen = remember { WhatsNew.seen(context) }
    var showNews by rememberSaveable { mutableStateOf(news != null && WhatsNew.unseen(news, seen).isNotEmpty()) }
    var firstRun by rememberSaveable { mutableStateOf(seen == null) }
    var shownEntries by remember { mutableStateOf(news?.let { WhatsNew.unseen(it, seen) }.orEmpty()) }
    // A new account brings a thank-you for beta testing the next time Home opens.
    var thanks by remember { mutableStateOf(WhatsNew.thanksPending(context)) }
    LaunchedEffect(thanks) { if (thanks && news != null) showNews = true }
    var testers by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(showNews) { if (showNews) testers = Testers.list(context).map { it.nickname } }

    fun check(force: Boolean) {
        if (BuildConfig.PLAY_STORE) return  // Play updates the app; it must not fetch builds from elsewhere.
        state = UpdateState.CHECKING
        scope.launch {
            val info = UpdateCheck.check(context, force)
            latest = info?.takeIf { UpdateCheck.isNewer(it) }
            state = when {
                info == null -> UpdateState.OFFLINE
                UpdateCheck.isNewer(info) -> UpdateState.AVAILABLE
                else -> UpdateState.LATEST
            }
        }
    }
    LaunchedEffect(Unit) { check(force = false) }

    content(latest) {
        firstRun = false
        shownEntries = news?.entries?.sortedByDescending { it.id }.orEmpty()
        showNews = true
        check(force = true)
    }

    if (showNews && news != null) {
        WhatsNewDialog(
            welcome = if (firstRun) news.welcome else null,
            thanksTo = if (thanks) (currentNickname(context) ?: "") else null,
            testers = testers,
            entries = shownEntries,
            update = state,
            latest = latest,
            onCheck = { check(force = true) },
            onDismiss = {
                WhatsNew.markSeen(context, news)
                WhatsNew.clearThanks(context)
                thanks = false
                showNews = false
                firstRun = false
            },
            onOpenGuide = if (firstRun) {
                {
                    WhatsNew.markSeen(context, news)
                    WhatsNew.clearThanks(context)
                    thanks = false
                    showNews = false
                    firstRun = false
                    onOpenGuide()
                }
            } else null,
        )
    }
}

/** The painting across the top, with the painter's credit in the bottom right corner. */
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
        Text(
            stringResource(R.string.home_art_credit),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color(0xE6FFFFFF),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(Color(0x66000000), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
                // The credit is already read out with the picture's description.
                .clearAndSetSemantics { },
        )
    }
}

@Composable
private fun HomeTicketCard(
    ticket: TicketCard,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    Card(
        modifier = modifier.clickable(
            onClickLabel = stringResource(R.string.module_open_action),
            onClick = onClick,
        ),
        border = if (current) BorderStroke(2.dp, ticketAccent()) else null,
    ) {
        if (wide) {
            // On its own row: picture beside the title, so the card is no taller than its neighbours' rows.
            Row(verticalAlignment = Alignment.CenterVertically) {
                TicketArt(ticket.id, Modifier.width(150.dp).aspectRatio(16f / 10f))
                Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                    Text(stringResource(ticket.titleRes), style = MaterialTheme.typography.titleMedium)
                    if (current) {
                        Text(
                            stringResource(R.string.home_ticket_current),
                            style = MaterialTheme.typography.labelLarge,
                            color = ticketAccent(),
                        )
                    }
                }
            }
            return@Card
        }
        Column {
            TicketArt(ticket.id, Modifier.fillMaxWidth().aspectRatio(16f / 10f))
            Column(modifier = Modifier.padding(12.dp)) {
                Text(stringResource(ticket.titleRes), style = MaterialTheme.typography.titleMedium)
                if (current) {
                    Text(
                        stringResource(R.string.home_ticket_current),
                        style = MaterialTheme.typography.labelLarge,
                        color = ticketAccent(),
                    )
                }
            }
        }
    }
}

/** Coloured notice saying what a ticket lets you do. Shown at the top of each ticket's screen. */
@Composable
fun TicketCoverNotice(ticketId: String, modifier: Modifier = Modifier, more: (@Composable ColumnScope.() -> Unit)? = null) {
    val coverRes = ticketCoverRes(ticketId) ?: return
    val accent = ticketAccent()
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
                TicketArt(
                    ticketId,
                    Modifier.fillMaxWidth().aspectRatio(2.2f).clip(RoundedCornerShape(10.dp)),
                )
                Spacer(Modifier.height(12.dp))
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
                more?.invoke(this)
            }
        }
    }
}

/** A heading with breathing room above it, and its rows grouped in one card with thin lines between. */
@Composable
private fun HomeSection(title: String, rows: @Composable () -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 20.dp).semantics { heading() },
    )
    Card(modifier = Modifier.fillMaxWidth()) {
        Column { rows() }
    }
}

@Composable
private fun SectionRow(title: String, note: String, enabled: Boolean, onClick: () -> Unit, last: Boolean = false) {
    val faded = if (enabled) 1f else 0.5f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = faded))
            Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = faded))
        }
        Text(
            "›",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = faded),
            modifier = Modifier.padding(start = 12.dp).clearAndSetSemantics { },
        )
    }
    if (!last) androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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
            TicketGroup.entries.forEach { group ->
              item(key = group.name) {
                Text(
                    stringResource(group.title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
              }
              items(tickets.filter { it.group == group }, key = { it.id }) { ticket ->
                val count = bundle?.getOrNull()?.lessons?.count { ticket.id in it.tickets }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            onClickLabel = stringResource(R.string.module_open_action),
                            onClick = { onOpenTicket(ticket.id) },
                        ),
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        TicketArt(ticket.id, Modifier.width(88.dp).height(55.dp).clip(RoundedCornerShape(8.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(ticket.titleRes), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(ticket.descRes), style = MaterialTheme.typography.bodyMedium)
                            if (count != null) {
                                Text(
                                    if (count == 0) stringResource(R.string.module_coming_soon)
                                    else androidx.compose.ui.platform.LocalContext.current.resources.getQuantityString(R.plurals.ticket_lesson_count, count, count),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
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

/** Home-screen nudge: the current ticket has a way up. Tapping opens the ticket, where the details are. */
@Composable
private fun UpgradeNotice(upgrades: List<Pathway>, onOpen: () -> Unit) {
    val accent = ticketAccent()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.home_upgrade_title),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            upgrades.forEach { p ->
                val toRes = ticketTitleRes(p.to)
                Text(
                    stringResource(R.string.home_upgrade_line, if (toRes != null) stringResource(toRes) else p.to),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** A colour for each kind of pathway group. */
private fun pathwayKindColor(kind: String): Color = when (kind) {
    "carry" -> Color(0xFF2E7D32)
    "upgrade" -> Color(0xFFB26A00)
    else -> Color(0xFF2E6DA4)
}

@StringRes
private fun pathwayKindTitle(kind: String): Int = when (kind) {
    "carry" -> R.string.pathway_kind_carry
    "upgrade" -> R.string.pathway_kind_upgrade
    else -> R.string.pathway_kind_new
}

/**
 * One upgrade path on a ticket screen: title and summary, then (when opened) what carries over,
 * what steps up a level and what is brand new, each in its own colour, plus the notes.
 */
@Composable
fun PathwayCard(pathway: Pathway, headingRes: Int, onOpenTicket: ((String) -> Unit)?, modifier: Modifier = Modifier) {
    val accent = ticketAccent()
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.10f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) { PathwayContent(pathway, headingRes, onOpenTicket) }
    }
}

/** A pathway's heading, summary and fold-out detail, without its own card, so it can sit inside the ticket's cover box. */
@Composable
fun ColumnScope.PathwayContent(pathway: Pathway, headingRes: Int, onOpenTicket: ((String) -> Unit)?) {
    var open by rememberSaveable(pathway.id) { mutableStateOf(false) }
    val accent = ticketAccent()
    Text(
        stringResource(headingRes),
        style = MaterialTheme.typography.labelLarge,
        color = accent,
    )
    Text(
        pathway.title,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(4.dp))
    Text(pathway.summary, style = MaterialTheme.typography.bodyLarge)
    if (open) {
        pathway.groups.forEach { group ->
            val c = pathwayKindColor(group.kind)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(12.dp)
                        .background(c, RoundedCornerShape(3.dp)),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(pathwayKindTitle(group.kind)),
                    style = MaterialTheme.typography.titleSmall,
                    color = c,
                    modifier = Modifier.semantics { heading() },
                )
            }
            group.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .height(IntrinsicSize.Min),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxHeight()
                            .background(c.copy(alpha = 0.6f)),
                    )
                    Column(modifier = Modifier.padding(start = 10.dp)) {
                        Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(item.detail, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (pathway.notes.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            pathway.notes.forEach { note ->
                Text("\u2022 $note", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 4.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.pathway_check), style = MaterialTheme.typography.bodySmall)
        if (onOpenTicket != null) {
            val other = if (headingRes == R.string.pathway_moving_up) pathway.to else pathway.from
            val otherRes = ticketTitleRes(other)
            if (otherRes != null) {
                TextButton(onClick = { onOpenTicket(other) }) {
                    Text(stringResource(R.string.pathway_open_ticket, stringResource(otherRes)))
                }
            }
        }
    }
    TextButton(onClick = { open = !open }) {
        Text(stringResource(if (open) R.string.pathway_hide else R.string.pathway_show))
    }
}

/** The signed-in person's nickname, if they have an account and set one. */
private fun currentNickname(context: android.content.Context): String? =
    if (Cloud.init(context)) AccountRepository(context.applicationContext).current()?.name?.takeIf { it.isNotBlank() } else null
