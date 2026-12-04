package ca.nauticlebc.app.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.logbook.DrillType
import ca.nauticlebc.app.logbook.DueItem
import ca.nauticlebc.app.logbook.LogEntry
import ca.nauticlebc.app.logbook.LogKind
import ca.nauticlebc.app.logbook.LogSystem
import ca.nauticlebc.app.logbook.Logbook
import ca.nauticlebc.app.logbook.LogbookStore
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

@StringRes
fun logKindLabel(k: LogKind): Int = when (k) {
    LogKind.PASSAGE -> R.string.log_kind_passage
    LogKind.FISHING -> R.string.log_kind_fishing
    LogKind.MAINTENANCE -> R.string.log_kind_maintenance
    LogKind.FUEL -> R.string.log_kind_fuel
    LogKind.DRILL -> R.string.log_kind_drill
    LogKind.SAFETY_CHECK -> R.string.log_kind_safety
    LogKind.NOTE -> R.string.log_kind_note
}

@StringRes
private fun systemLabel(s: LogSystem): Int = when (s) {
    LogSystem.MAIN_ENGINE -> R.string.log_sys_engine
    LogSystem.GENERATOR -> R.string.log_sys_generator
    LogSystem.HYDRAULICS -> R.string.log_sys_hydraulics
    LogSystem.ELECTRICAL -> R.string.log_sys_electrical
    LogSystem.STEERING -> R.string.log_sys_steering
    LogSystem.HULL_DECK -> R.string.log_sys_hull
    LogSystem.FISHING_GEAR -> R.string.log_sys_gear
    LogSystem.SAFETY_GEAR -> R.string.log_sys_safety
    LogSystem.OTHER -> R.string.log_sys_other
}

@StringRes
private fun drillLabel(d: DrillType): Int = when (d) {
    DrillType.FIRE -> R.string.log_drill_fire
    DrillType.ABANDON -> R.string.log_drill_abandon
    DrillType.MAN_OVERBOARD -> R.string.log_drill_mob
    DrillType.FLOODING -> R.string.log_drill_flooding
    DrillType.OTHER -> R.string.log_drill_other
}

private fun num(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()
private fun plainNum(v: Double?): String = v?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: ""

/**
 * The learner's own vessel logbook: passages, fishing days, maintenance, fuel, drills, safety checks and notes,
 * with reminders for jobs coming due. A personal record kept on the phone (and in the account when signed in),
 * not the vessel's official log.
 */
@Composable
fun LogbookScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { LogbookStore(context) }
    var all by remember { mutableStateOf(store.load()) }
    var editing by remember { mutableStateOf<LogEntry?>(null) }
    var choosingKind by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }

    fun commit(updated: List<LogEntry>) {
        all = updated
        store.save(updated)
    }

    val entries = Logbook.visible(all)
    val lastVessel = entries.firstOrNull { it.vessel.isNotBlank() }?.vessel.orEmpty()

    editing?.let { e ->
        BackHandler { editing = null }
        LogEditor(
            initial = e,
            isNew = all.none { it.id == e.id },
            onCancel = { editing = null },
            onSave = { saved ->
                commit(all.filter { it.id != saved.id } + saved.copy(updatedAt = System.currentTimeMillis()))
                editing = null
            },
            onDelete = { id ->
                // Kept as a deleted marker so another phone's copy cannot bring it back.
                commit(all.map { if (it.id == id) it.copy(deleted = true, updatedAt = System.currentTimeMillis()) else it })
                editing = null
            },
        )
        return
    }

    NauticleScaffold(title = stringResource(R.string.log_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.log_intro), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.log_not_official), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { choosingKind = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.log_add))
                    }
                    if (entries.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { shareLog(context, entries) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(R.string.log_share)) }
                    }
                }
            }

            Logbook.engineHours(all)?.let {
                Text(stringResource(R.string.log_engine_hours_now, plainNum(it)), style = MaterialTheme.typography.titleMedium)
            }

            val due = Logbook.due(all, LocalDate.now())
            if (due.isNotEmpty()) {
                Text(stringResource(R.string.log_due_heading), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                due.forEach { d -> DueCard(d, onClick = { editing = newFollowUp(d.entry) }) }
            }

            Text(stringResource(R.string.log_entries_heading), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text(stringResource(R.string.log_filter_all)) })
                LogKind.entries.forEach { k ->
                    FilterChip(selected = filter == k.name, onClick = { filter = k.name }, label = { Text(stringResource(logKindLabel(k))) })
                }
            }
            val shown = entries.filter { filter == null || it.kind.name == filter }
            if (shown.isEmpty()) {
                Text(stringResource(R.string.log_empty), style = MaterialTheme.typography.bodyLarge)
            }
            shown.forEach { e -> EntryCard(e, onClick = { editing = e }) }
            Text(
                stringResource(R.string.study_aid_notice),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
    }

    if (choosingKind) {
        AlertDialog(
            onDismissRequest = { choosingKind = false },
            title = { Text(stringResource(R.string.log_choose_kind)) },
            text = {
                Column {
                    LogKind.entries.forEach { k ->
                        TextButton(
                            onClick = {
                                choosingKind = false
                                editing = LogEntry(
                                    id = UUID.randomUUID().toString(),
                                    kind = k,
                                    date = LocalDate.now().toString(),
                                    time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
                                    vessel = lastVessel,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(stringResource(logKindLabel(k)), modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choosingKind = false }) { Text(stringResource(R.string.seatime_cancel)) } },
        )
    }
}

/** A fresh entry for doing a job again: same kind, system and title, today's date, no due date yet. */
private fun newFollowUp(e: LogEntry) = e.copy(
    id = UUID.randomUUID().toString(),
    date = LocalDate.now().toString(),
    time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")),
    notes = "",
    parts = "",
    nextDueDate = "",
    nextDueHours = null,
    engineHours = null,
    updatedAt = 0L,
)

@Composable
private fun DueCard(d: DueItem, onClick: () -> Unit) {
    val e = d.entry
    val title = e.title.ifBlank { stringResource(logKindLabel(e.kind)) }
    val parts = buildList {
        d.daysLeft?.let {
            add(
                when {
                    it < 0 -> pluralStringResource(R.plurals.log_due_days_over, (-it).toInt(), -it)
                    it == 0L -> stringResource(R.string.log_due_today)
                    else -> pluralStringResource(R.plurals.log_due_days, it.toInt(), it)
                },
            )
        }
        d.hoursLeft?.let {
            add(if (it < 0) stringResource(R.string.log_due_hours_over, plainNum(-it)) else stringResource(R.string.log_due_hours, plainNum(it)))
        }
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (d.overdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
        ),
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.log_due_action), onClick = onClick),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.log_due_tap), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun summary(e: LogEntry): String {
    val bits = mutableListOf<String>()
    when (e.kind) {
        LogKind.PASSAGE -> if (e.from.isNotBlank() || e.to.isNotBlank()) bits += stringResource(R.string.log_from_to, e.from, e.to)
        LogKind.FISHING -> {
            if (e.area.isNotBlank()) bits += e.area
            e.sets?.let { bits += pluralStringResource(R.plurals.log_sets_n, it, it) }
            if (e.catch.isNotBlank()) bits += e.catch
        }
        LogKind.MAINTENANCE, LogKind.SAFETY_CHECK -> e.system?.let { bits += stringResource(systemLabel(it)) }
        LogKind.FUEL -> {
            e.litres?.let { bits += stringResource(R.string.log_litres_n, plainNum(it)) }
            if (e.place.isNotBlank()) bits += e.place
        }
        LogKind.DRILL -> e.drill?.let { bits += stringResource(drillLabel(it)) }
        LogKind.NOTE -> {}
    }
    e.engineHours?.let { bits += stringResource(R.string.log_hours_n, plainNum(it)) }
    return bits.joinToString(" · ")
}

@Composable
private fun EntryCard(e: LogEntry, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClickLabel = stringResource(R.string.log_edit), onClick = onClick)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                listOf(e.date, e.time, stringResource(logKindLabel(e.kind)), e.vessel).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (e.title.isNotBlank()) Text(e.title, style = MaterialTheme.typography.titleMedium)
            val s = summary(e)
            if (s.isNotBlank()) Text(s, style = MaterialTheme.typography.bodyMedium)
            if (e.notes.isNotBlank()) Text(e.notes, style = MaterialTheme.typography.bodyMedium, maxLines = 3)
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, @StringRes label: Int, multi: Boolean = false, number: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        singleLine = !multi,
        minLines = if (multi) 3 else 1,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(value: String, onChange: (String) -> Unit, @StringRes label: Int) {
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
        val initial = runCatching { LocalDate.parse(value.trim()) }.getOrNull()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    picking = false
                }) { Text(stringResource(R.string.seatime_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.seatime_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun <T> ChipChoice(options: List<T>, selected: T?, label: @Composable (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o -> FilterChip(selected = selected == o, onClick = { onPick(o) }, label = { Text(label(o)) }) }
    }
}

@Composable
private fun LogEditor(
    initial: LogEntry,
    isNew: Boolean,
    onCancel: () -> Unit,
    onSave: (LogEntry) -> Unit,
    onDelete: (String) -> Unit,
) {
    var e by remember { mutableStateOf(initial) }
    // Numbers are edited as text so a half-typed value is not lost.
    var hours by remember { mutableStateOf(plainNum(initial.engineHours)) }
    var dueHours by remember { mutableStateOf(plainNum(initial.nextDueHours)) }
    var litres by remember { mutableStateOf(plainNum(initial.litres)) }
    var crew by remember { mutableStateOf(initial.crew?.toString().orEmpty()) }
    var sets by remember { mutableStateOf(initial.sets?.toString().orEmpty()) }
    var error by remember { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun build(): LogEntry? {
        if (runCatching { LocalDate.parse(e.date.trim()) }.isFailure) { error = R.string.log_err_date; return null }
        if (e.nextDueDate.isNotBlank() && runCatching { LocalDate.parse(e.nextDueDate.trim()) }.isFailure) { error = R.string.log_err_due_date; return null }
        for (t in listOf(hours, dueHours, litres)) if (t.isNotBlank() && num(t) == null) { error = R.string.log_err_number; return null }
        for (t in listOf(crew, sets)) if (t.isNotBlank() && t.trim().toIntOrNull() == null) { error = R.string.log_err_number; return null }
        return e.copy(
            date = e.date.trim(),
            nextDueDate = e.nextDueDate.trim(),
            engineHours = num(hours),
            nextDueHours = num(dueHours),
            litres = num(litres),
            crew = crew.trim().toIntOrNull(),
            sets = sets.trim().toIntOrNull(),
        )
    }

    NauticleScaffold(
        title = stringResource(if (isNew) R.string.log_new_title else R.string.log_edit_title, stringResource(logKindLabel(e.kind))),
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
            DateField(e.date, { e = e.copy(date = it) }, R.string.log_f_date)
            Field(e.time, { e = e.copy(time = it) }, R.string.log_f_time)
            Field(e.vessel, { e = e.copy(vessel = it) }, R.string.log_f_vessel)
            Field(e.title, { e = e.copy(title = it) }, when (e.kind) {
                LogKind.MAINTENANCE -> R.string.log_f_title_maint
                LogKind.SAFETY_CHECK -> R.string.log_f_title_safety
                else -> R.string.log_f_title
            })

            when (e.kind) {
                LogKind.PASSAGE -> {
                    Field(e.from, { e = e.copy(from = it) }, R.string.log_f_from)
                    Field(e.to, { e = e.copy(to = it) }, R.string.log_f_to)
                    Field(crew, { crew = it }, R.string.log_f_crew, number = true)
                    Field(e.weather, { e = e.copy(weather = it) }, R.string.log_f_weather)
                }
                LogKind.FISHING -> {
                    Field(e.area, { e = e.copy(area = it) }, R.string.log_f_area)
                    Field(sets, { sets = it }, R.string.log_f_sets, number = true)
                    Field(e.catch, { e = e.copy(catch = it) }, R.string.log_f_catch)
                    Field(e.weather, { e = e.copy(weather = it) }, R.string.log_f_weather)
                }
                LogKind.MAINTENANCE, LogKind.SAFETY_CHECK -> {
                    Text(stringResource(R.string.log_f_system), style = MaterialTheme.typography.titleSmall)
                    ChipChoice(LogSystem.entries, e.system, { stringResource(systemLabel(it)) }) { e = e.copy(system = it) }
                    Field(e.parts, { e = e.copy(parts = it) }, if (e.kind == LogKind.MAINTENANCE) R.string.log_f_parts else R.string.log_f_checked)
                }
                LogKind.FUEL -> {
                    Field(litres, { litres = it }, R.string.log_f_litres, number = true)
                    Field(e.place, { e = e.copy(place = it) }, R.string.log_f_place)
                }
                LogKind.DRILL -> {
                    Text(stringResource(R.string.log_f_drill), style = MaterialTheme.typography.titleSmall)
                    ChipChoice(DrillType.entries, e.drill, { stringResource(drillLabel(it)) }) { e = e.copy(drill = it) }
                    Field(crew, { crew = it }, R.string.log_f_crew_present, number = true)
                }
                LogKind.NOTE -> {}
            }
            Field(hours, { hours = it }, R.string.log_f_engine_hours, number = true)
            if (e.kind == LogKind.MAINTENANCE || e.kind == LogKind.SAFETY_CHECK) {
                Text(stringResource(R.string.log_f_next_due), style = MaterialTheme.typography.titleSmall)
                DateField(e.nextDueDate, { e = e.copy(nextDueDate = it) }, R.string.log_f_next_due_date)
                if (e.kind == LogKind.MAINTENANCE) Field(dueHours, { dueHours = it }, R.string.log_f_next_due_hours, number = true)
            }
            Field(e.notes, { e = e.copy(notes = it) }, if (e.kind == LogKind.DRILL) R.string.log_f_drill_notes else R.string.log_f_notes, multi = true)

            error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge) }
            Button(onClick = { build()?.let(onSave) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.seatime_save)) }
            if (!isNew) {
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.seatime_delete), color = MaterialTheme.colorScheme.error)
                }
            }
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text(stringResource(R.string.seatime_cancel))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.log_delete_title)) },
            text = { Text(stringResource(R.string.log_delete_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(initial.id) }) {
                    Text(stringResource(R.string.seatime_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.seatime_cancel)) } },
        )
    }
}

/** The whole log as plain text, newest first, for email, a message or a printout. */
private fun shareLog(context: Context, entries: List<LogEntry>) {
    val text = buildString {
        appendLine(context.getString(R.string.log_share_header))
        appendLine()
        for (e in entries) {
            append(listOf(e.date, e.time, context.getString(logKindLabel(e.kind)), e.vessel).filter { it.isNotBlank() }.joinToString(" | "))
            appendLine()
            if (e.title.isNotBlank()) appendLine(e.title)
            val details = buildList {
                if (e.from.isNotBlank() || e.to.isNotBlank()) add(context.getString(R.string.log_from_to, e.from, e.to))
                if (e.area.isNotBlank()) add(e.area)
                e.sets?.let { add(context.resources.getQuantityString(R.plurals.log_sets_n, it, it)) }
                if (e.catch.isNotBlank()) add(e.catch)
                e.system?.let { add(context.getString(systemLabel(it))) }
                if (e.parts.isNotBlank()) add(e.parts)
                e.litres?.let { add(context.getString(R.string.log_litres_n, plainNum(it))) }
                if (e.place.isNotBlank()) add(e.place)
                e.drill?.let { add(context.getString(drillLabel(it))) }
                e.crew?.let { add(context.getString(R.string.log_crew_n, it)) }
                if (e.weather.isNotBlank()) add(e.weather)
                e.engineHours?.let { add(context.getString(R.string.log_hours_n, plainNum(it))) }
                if (e.nextDueDate.isNotBlank()) add(context.getString(R.string.log_next_due_on, e.nextDueDate))
                e.nextDueHours?.let { add(context.getString(R.string.log_next_due_at, plainNum(it))) }
            }
            if (details.isNotEmpty()) appendLine(details.joinToString("; "))
            if (e.notes.isNotBlank()) appendLine(e.notes)
            appendLine()
        }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.log_share_subject))
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.seatime_share_chooser)))
}
