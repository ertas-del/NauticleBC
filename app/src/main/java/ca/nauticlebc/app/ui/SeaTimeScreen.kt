package ca.nauticlebc.app.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.seatime.Duty
import ca.nauticlebc.app.seatime.SeaTime
import ca.nauticlebc.app.seatime.SeaTimeEntry
import ca.nauticlebc.app.seatime.SeaTimeStore
import ca.nauticlebc.app.seatime.TicketSeaTime
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID

/** The id of the guide lesson the screen links to. */
const val SEA_TIME_GUIDE_LESSON = "canadian-regulations.sea-time-logging"

@StringRes
private fun seaTimeTicketName(id: String): Int = when (id) {
    "bridge-watch-rating" -> R.string.ticket_bridge_watch
    "master-limited-60gt" -> R.string.ticket_master_limited
    "master-150gt-domestic" -> R.string.ticket_master_150
    "svmo" -> R.string.ticket_svmo
    "fishing-master-4" -> R.string.ticket_fishing_master
    "svop" -> R.string.ticket_svop
    "roc-m" -> R.string.ticket_roc_m
    "roc-mc" -> R.string.ticket_roc_mc
    "marine-basic-first-aid" -> R.string.ticket_first_aid
    "med-dvs" -> R.string.ticket_med_dvs
    else -> R.string.ticket_pcoc
}

@StringRes
private fun seaTimeTicketNote(id: String): Int = when (id) {
    "bridge-watch-rating" -> R.string.seatime_note_bridge_watch
    "master-limited-60gt" -> R.string.seatime_note_master_limited
    "master-150gt-domestic" -> R.string.seatime_note_master_150
    "svmo" -> R.string.seatime_note_svmo
    else -> R.string.seatime_note_fishing_master
}

@StringRes
private fun dutyLabel(duty: Duty): Int = when (duty) {
    Duty.DECK -> R.string.seatime_duty_deck
    Duty.BRIDGE_WATCH -> R.string.seatime_duty_bridge
    Duty.ENGINE_ROOM -> R.string.seatime_duty_engine
    Duty.OTHER -> R.string.seatime_duty_other
}

/** Whole numbers plainly, otherwise one decimal: 70, 37.5, 1.3. */
fun formatDays(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.CANADA, "%.1f", value)

private fun parseNumber(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

@Composable
fun SeaTimeScreen(ticketId: String, onBack: () -> Unit, onOpenGuide: () -> Unit) {
    val context = LocalContext.current
    val store = remember { SeaTimeStore(context) }
    var entries by remember { mutableStateOf(store.load()) }
    var editing by remember { mutableStateOf<TripForm?>(null) }

    fun commit(updated: List<SeaTimeEntry>) {
        entries = updated.sortedByDescending { it.signedOn }
        store.save(entries)
    }

    val form = editing
    if (form != null) {
        BackHandler { editing = null }
        TripEditor(
            initial = form,
            onCancel = { editing = null },
            onSave = { entry ->
                commit(entries.filter { it.id != entry.id } + entry)
                editing = null
            },
            onDelete = { id ->
                commit(entries.filter { it.id != id })
                editing = null
            },
            onShareTestimonial = { entry -> shareText(context, testimonialSubject(context, entry), testimonialDraft(context, entry)) },
        )
        return
    }

    NauticleScaffold(title = stringResource(R.string.seatime_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.seatime_intro), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.seatime_not_official), style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onOpenGuide) { Text(stringResource(R.string.seatime_open_guide)) }
                }
            }

            val total = SeaTime.total(entries)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.seatime_total_days, formatDays(total)),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(R.string.seatime_total_detail, formatDays(SeaTime.months(total)), entries.size),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { editing = TripForm() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.seatime_add_trip))
                    }
                    if (entries.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { shareText(context, context.getString(R.string.seatime_share_log_subject), logSummary(context, entries)) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.seatime_share_log)) }
                    }
                }
            }

            SectionHeading(stringResource(R.string.seatime_progress_heading))
            val order = SeaTime.ticketsWithTarget.sortedBy { if (it == ticketId) 0 else 1 }
            for (id in order) {
                SeaTime.progress(id, entries)?.let { ProgressCard(it, current = id == ticketId) }
            }
            if (SeaTime.progress(ticketId, entries) == null) {
                Text(
                    stringResource(R.string.seatime_no_target, stringResource(seaTimeTicketName(ticketId))),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Calculator(ticketId = ticketId, entries = entries)

            SectionHeading(stringResource(R.string.seatime_trips_heading))
            if (entries.isEmpty()) {
                Text(stringResource(R.string.seatime_no_trips), style = MaterialTheme.typography.bodyLarge)
            }
            for (entry in entries) {
                TripCard(entry, onClick = { editing = TripForm.from(entry) })
            }
            Text(
                stringResource(R.string.study_aid_notice),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 4.dp).semantics { heading() },
    )
}

@Composable
private fun ProgressCard(p: TicketSeaTime, current: Boolean) {
    val name = stringResource(seaTimeTicketName(p.ticketId))
    val summary = stringResource(R.string.seatime_progress_of, formatDays(p.counted), formatDays(p.needed))
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (current) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        else CardDefaults.cardColors(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(
                progress = { p.fraction },
                modifier = Modifier.fillMaxWidth().height(10.dp).semantics { contentDescription = "$name: $summary" },
            )
            Text(summary, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (p.remaining <= 0.0) stringResource(R.string.seatime_progress_done)
                else stringResource(R.string.seatime_progress_left, formatDays(p.remaining), formatDays(SeaTime.months(p.remaining))),
                style = MaterialTheme.typography.bodyMedium,
            )
            p.neededWithProgram?.let {
                Text(stringResource(R.string.seatime_progress_program, formatDays(it)), style = MaterialTheme.typography.bodyMedium)
            }
            Text(stringResource(seaTimeTicketNote(p.ticketId)), style = MaterialTheme.typography.bodySmall)
            if (p.tripsMissingSize > 0) {
                Text(
                    stringResource(
                        if (p.ticketId == "fishing-master-4") R.string.seatime_missing_length else R.string.seatime_missing_gt,
                        p.tripsMissingSize,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun Calculator(ticketId: String, entries: List<SeaTimeEntry>) {
    var hours by rememberSaveable { mutableStateOf("12") }
    var days by rememberSaveable { mutableStateOf("") }
    var dayHours by rememberSaveable { mutableStateOf("12") }
    val target = SeaTime.progress(ticketId, entries)
        ?: SeaTime.ticketsWithTarget.firstNotNullOfOrNull { SeaTime.progress(it, entries) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(stringResource(R.string.seatime_calc_heading))
            if (target != null) {
                NumberField(hours, { hours = it }, stringResource(R.string.seatime_calc_hours))
                val h = parseNumber(hours)
                val togo = h?.let { SeaTime.daysToGo(target.remaining, it) }
                val name = stringResource(seaTimeTicketName(target.ticketId))
                Text(
                    when {
                        target.remaining <= 0.0 -> stringResource(R.string.seatime_calc_done, name)
                        togo == null -> stringResource(R.string.seatime_calc_need_hours)
                        else -> pluralStringResource(R.plurals.seatime_calc_result, togo, formatDays(h ?: 0.0), togo, name)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (h != null && h > SeaTime.MAX_HOURS_PER_DAY) {
                    Text(stringResource(R.string.seatime_calc_cap), style = MaterialTheme.typography.bodyMedium)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(stringResource(R.string.seatime_convert_heading), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(days, { days = it }, stringResource(R.string.seatime_convert_days), Modifier.weight(1f), whole = true)
                NumberField(dayHours, { dayHours = it }, stringResource(R.string.seatime_convert_hours), Modifier.weight(1f))
            }
            val d = days.trim().toIntOrNull()
            val dh = parseNumber(dayHours)
            if (d != null && dh != null) {
                val credit = SeaTime.credited(d, dh)
                Text(
                    stringResource(R.string.seatime_convert_result, formatDays(credit), formatDays(SeaTime.months(credit))),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripCard(entry: SeaTimeEntry, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(entry.vesselName, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.seatime_trip_dates, entry.signedOn, entry.signedOff), style = MaterialTheme.typography.bodyMedium)
            Text(
                pluralStringResource(
                    R.plurals.seatime_trip_credit,
                    entry.daysUnderway,
                    stringResource(dutyLabel(entry.duty)),
                    entry.daysUnderway,
                    formatDays(entry.hoursPerDay),
                    formatDays(SeaTime.credited(entry)),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                when {
                    !entry.testimonialSigned -> stringResource(R.string.seatime_trip_unsigned)
                    entry.signedBy.isBlank() -> stringResource(R.string.seatime_trip_signed_noname)
                    else -> stringResource(R.string.seatime_trip_signed, entry.signedBy)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (entry.testimonialSigned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    whole: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (whole) KeyboardType.Number else KeyboardType.Decimal),
        modifier = modifier,
    )
}

/** Text form state for one trip; numbers stay as typed until saved. */
data class TripForm(
    val id: String? = null,
    val vesselName: String = "",
    val officialNumber: String = "",
    val portOfRegistry: String = "",
    val vesselType: String = "",
    val gt: String = "",
    val length: String = "",
    val fishing: Boolean = false,
    val motor: Boolean = true,
    val voyageClass: String = "",
    val rank: String = "",
    val duty: Duty = Duty.DECK,
    val junior: Boolean = false,
    val signedOn: String = "",
    val signedOff: String = "",
    val days: String = "",
    val hours: String = "8",
    val drills: String = "",
    val description: String = "",
    val owner: String = "",
    val signed: Boolean = false,
    val signedBy: String = "",
    val notes: String = "",
) {
    /** A string resource id for the first problem, or null if the trip can be saved. */
    @StringRes
    fun problem(): Int? {
        if (vesselName.isBlank()) return R.string.seatime_err_vessel
        val calendar = SeaTime.calendarDays(signedOn, signedOff) ?: return R.string.seatime_err_dates
        val d = days.trim().toIntOrNull() ?: return R.string.seatime_err_days
        if (d < 1) return R.string.seatime_err_days
        if (d > calendar) return R.string.seatime_err_days_too_many
        val h = parseNumber(hours) ?: return R.string.seatime_err_hours
        if (h <= 0.0 || h > 24.0) return R.string.seatime_err_hours
        if (gt.isNotBlank() && parseNumber(gt) == null) return R.string.seatime_err_number
        if (length.isNotBlank() && parseNumber(length) == null) return R.string.seatime_err_number
        return null
    }

    fun toEntry(): SeaTimeEntry = SeaTimeEntry(
        id = id ?: UUID.randomUUID().toString(),
        vesselName = vesselName.trim(),
        officialNumber = officialNumber.trim(),
        portOfRegistry = portOfRegistry.trim(),
        vesselType = vesselType.trim(),
        grossTonnage = parseNumber(gt),
        lengthMetres = parseNumber(length),
        fishingVessel = fishing,
        motorVessel = motor,
        voyageClass = voyageClass.trim(),
        rank = rank.trim(),
        duty = duty,
        juniorOfficer = junior,
        signedOn = signedOn.trim(),
        signedOff = signedOff.trim(),
        daysUnderway = days.trim().toInt(),
        hoursPerDay = parseNumber(hours) ?: 8.0,
        drills = drills.trim().toIntOrNull() ?: 0,
        description = description.trim(),
        owner = owner.trim(),
        testimonialSigned = signed,
        signedBy = signedBy.trim(),
        notes = notes.trim(),
    )

    companion object {
        fun from(e: SeaTimeEntry) = TripForm(
            id = e.id, vesselName = e.vesselName, officialNumber = e.officialNumber, portOfRegistry = e.portOfRegistry,
            vesselType = e.vesselType, gt = e.grossTonnage?.let(::formatDays).orEmpty(),
            length = e.lengthMetres?.let(::formatDays).orEmpty(), fishing = e.fishingVessel, motor = e.motorVessel,
            voyageClass = e.voyageClass, rank = e.rank, duty = e.duty, junior = e.juniorOfficer, signedOn = e.signedOn,
            signedOff = e.signedOff, days = e.daysUnderway.toString(), hours = formatDays(e.hoursPerDay),
            drills = if (e.drills == 0) "" else e.drills.toString(), description = e.description, owner = e.owner,
            signed = e.testimonialSigned, signedBy = e.signedBy, notes = e.notes,
        )
    }
}

@Composable
private fun TripEditor(
    initial: TripForm,
    onCancel: () -> Unit,
    onSave: (SeaTimeEntry) -> Unit,
    onDelete: (String) -> Unit,
    onShareTestimonial: (SeaTimeEntry) -> Unit,
) {
    var f by remember { mutableStateOf(initial) }
    var showError by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val problem = f.problem()

    NauticleScaffold(
        title = stringResource(if (initial.id == null) R.string.seatime_add_trip else R.string.seatime_edit_trip),
        onBack = onCancel,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeading(stringResource(R.string.seatime_form_vessel))
            TextInput(f.vesselName, { f = f.copy(vesselName = it) }, R.string.seatime_field_vessel)
            TextInput(f.officialNumber, { f = f.copy(officialNumber = it) }, R.string.seatime_field_official_number)
            TextInput(f.portOfRegistry, { f = f.copy(portOfRegistry = it) }, R.string.seatime_field_port)
            TextInput(f.vesselType, { f = f.copy(vesselType = it) }, R.string.seatime_field_type)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(f.gt, { f = f.copy(gt = it) }, stringResource(R.string.seatime_field_gt), Modifier.weight(1f))
                NumberField(f.length, { f = f.copy(length = it) }, stringResource(R.string.seatime_field_length), Modifier.weight(1f))
            }
            SwitchRow(stringResource(R.string.seatime_field_fishing), f.fishing) { f = f.copy(fishing = it) }
            SwitchRow(stringResource(R.string.seatime_field_motor), f.motor) { f = f.copy(motor = it) }
            TextInput(f.voyageClass, { f = f.copy(voyageClass = it) }, R.string.seatime_field_voyage)
            TextInput(f.owner, { f = f.copy(owner = it) }, R.string.seatime_field_owner)

            SectionHeading(stringResource(R.string.seatime_form_service))
            TextInput(f.rank, { f = f.copy(rank = it) }, R.string.seatime_field_rank)
            Text(stringResource(R.string.seatime_field_duty), style = MaterialTheme.typography.titleSmall)
            for (duty in Duty.entries) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .selectable(selected = f.duty == duty, onClick = { f = f.copy(duty = duty) }, role = Role.RadioButton)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = f.duty == duty, onClick = null)
                    Text(stringResource(dutyLabel(duty)), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 8.dp))
                }
            }
            SwitchRow(stringResource(R.string.seatime_field_junior), f.junior) { f = f.copy(junior = it) }
            DateInput(f.signedOn, { f = f.copy(signedOn = it) }, R.string.seatime_field_signed_on)
            DateInput(f.signedOff, { f = f.copy(signedOff = it) }, R.string.seatime_field_signed_off)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(f.days, { f = f.copy(days = it) }, stringResource(R.string.seatime_field_days), Modifier.weight(1f), whole = true)
                NumberField(f.hours, { f = f.copy(hours = it) }, stringResource(R.string.seatime_field_hours), Modifier.weight(1f))
            }
            val previewDays = f.days.trim().toIntOrNull()
            val previewHours = parseNumber(f.hours)
            if (previewDays != null && previewHours != null) {
                Text(
                    stringResource(R.string.seatime_form_credit_preview, formatDays(SeaTime.credited(previewDays, previewHours))),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(stringResource(R.string.seatime_form_hours_help), style = MaterialTheme.typography.bodySmall)
            NumberField(f.drills, { f = f.copy(drills = it) }, stringResource(R.string.seatime_field_drills), whole = true)
            TextInput(f.description, { f = f.copy(description = it) }, R.string.seatime_field_description, singleLine = false)

            SectionHeading(stringResource(R.string.seatime_form_testimonial))
            SwitchRow(stringResource(R.string.seatime_field_signed), f.signed) { f = f.copy(signed = it) }
            TextInput(f.signedBy, { f = f.copy(signedBy = it) }, R.string.seatime_field_signed_by)
            TextInput(f.notes, { f = f.copy(notes = it) }, R.string.seatime_field_notes, singleLine = false)

            if (showError && problem != null) {
                Text(stringResource(problem), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
            }
            Button(
                onClick = { if (problem == null) onSave(f.toEntry()) else showError = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.seatime_save)) }
            if (initial.id != null) {
                OutlinedButton(
                    onClick = { if (problem == null) onShareTestimonial(f.toEntry()) else showError = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.seatime_share_testimonial)) }
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.seatime_delete), color = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text(stringResource(R.string.seatime_cancel))
            }
        }
    }

    if (confirmDelete && initial.id != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.seatime_delete_title)) },
            text = { Text(stringResource(R.string.seatime_delete_body, initial.vesselName)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(initial.id) }) {
                    Text(stringResource(R.string.seatime_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.seatime_cancel)) } },
        )
    }
}

@Composable
private fun TextInput(value: String, onChange: (String) -> Unit, @StringRes label: Int, singleLine: Boolean = true) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateInput(value: String, onChange: (String) -> Unit, @StringRes label: Int) {
    var picking by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        supportingText = { Text(stringResource(R.string.seatime_date_format)) },
        singleLine = true,
        trailingIcon = { TextButton(onClick = { picking = true }) { Text(stringResource(R.string.seatime_pick_date)) } },
        modifier = Modifier.fillMaxWidth(),
    )
    if (picking) {
        val initialMillis = SeaTime.parseDate(value)?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    picking = false
                }) { Text(stringResource(R.string.seatime_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.seatime_cancel)) } },
        ) {
            DatePicker(state = state)
        }
    }
}

private fun shareText(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.seatime_share_chooser)))
}

private fun testimonialSubject(context: Context, e: SeaTimeEntry) =
    context.getString(R.string.seatime_testimonial_subject, e.vesselName, e.signedOn, e.signedOff)

/** A draft laid out in the order of MPR Schedule 4 (deck) or Schedule 5 (engine), with blanks to fill by hand. */
private fun testimonialDraft(context: Context, e: SeaTimeEntry): String {
    val blank = context.getString(R.string.seatime_blank)
    fun v(s: String) = s.ifBlank { blank }
    fun line(@StringRes label: Int, value: String) = context.getString(label) + ": " + value
    val engine = e.duty == Duty.ENGINE_ROOM
    val lines = mutableListOf(
        context.getString(if (engine) R.string.seatime_t_title_engine else R.string.seatime_t_title_deck),
        "",
        line(R.string.seatime_t_owner, v(e.owner)),
        line(R.string.seatime_t_applicant, blank),
        line(R.string.seatime_t_drills, if (e.drills > 0) e.drills.toString() else blank),
        context.getString(R.string.seatime_t_vessel),
        "  " + line(R.string.seatime_t_name, v(e.vesselName)),
        "  " + line(R.string.seatime_t_port, v(e.portOfRegistry)),
        "  " + line(R.string.seatime_t_official, v(e.officialNumber)),
        "  " + line(R.string.seatime_t_type, v(e.vesselType)),
        "  " + line(R.string.seatime_t_cargo, blank),
    )
    if (engine) {
        lines += "  " + line(R.string.seatime_t_power, blank)
        lines += "  " + line(R.string.seatime_t_propulsion, if (e.motorVessel) context.getString(R.string.seatime_t_motor) else blank)
        lines += "  " + line(R.string.seatime_t_engine_make, blank)
        lines += "  " + line(R.string.seatime_t_generator, blank)
    } else {
        lines += "  " + line(R.string.seatime_t_gt, e.grossTonnage?.let(::formatDays) ?: blank)
        lines += "  " + line(R.string.seatime_t_voyage, v(e.voyageClass))
        lines += "  " + line(R.string.seatime_t_ports, blank)
        lines += "  " + line(R.string.seatime_t_500, blank)
    }
    lines += line(R.string.seatime_t_on, e.signedOn)
    lines += line(R.string.seatime_t_off, e.signedOff)
    lines += line(R.string.seatime_t_rank, v(e.rank))
    lines += line(R.string.seatime_t_underway, context.resources.getQuantityString(R.plurals.seatime_t_underway_value, e.daysUnderway, e.daysUnderway, formatDays(e.hoursPerDay)))
    if (!engine) lines += line(R.string.seatime_t_worked, blank)
    lines += line(R.string.seatime_t_description, v(e.description))
    lines += line(R.string.seatime_t_refit, blank)
    lines += line(if (engine) R.string.seatime_t_sign_engine else R.string.seatime_t_sign_deck, blank)
    lines += ""
    lines += context.getString(R.string.seatime_t_footer)
    return lines.joinToString("\n")
}

private fun logSummary(context: Context, entries: List<SeaTimeEntry>): String {
    val out = mutableListOf(context.getString(R.string.seatime_share_log_subject), "")
    for (e in entries.sortedBy { it.signedOn }) {
        out += context.getString(
            R.string.seatime_share_line,
            e.vesselName, e.signedOn, e.signedOff, context.getString(dutyLabel(e.duty)),
            e.daysUnderway, formatDays(e.hoursPerDay), formatDays(SeaTime.credited(e)),
            context.getString(if (e.testimonialSigned) R.string.seatime_share_signed else R.string.seatime_share_unsigned),
        )
    }
    val total = SeaTime.total(entries)
    out += ""
    out += context.getString(R.string.seatime_total_days, formatDays(total)) + " (" +
        context.getString(R.string.seatime_months_short, formatDays(SeaTime.months(total))) + ")"
    for (id in SeaTime.ticketsWithTarget) {
        val p = SeaTime.progress(id, entries) ?: continue
        out += context.getString(seaTimeTicketName(id)) + ": " +
            context.getString(R.string.seatime_progress_of, formatDays(p.counted), formatDays(p.needed))
    }
    out += ""
    out += context.getString(R.string.seatime_t_footer)
    return out.joinToString("\n")
}
