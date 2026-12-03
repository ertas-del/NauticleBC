package ca.nauticlebc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.progress.ExamDateStore
import ca.nauticlebc.app.progress.ExamPlan
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The learner's exam date for this ticket and a plain plan to get there: days to go, lessons left, and how many
 * lessons a day leaves the last week for mock exams, missed questions and the oral.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExamDateCard(ticketId: String, lessonsTotal: Int, lessonsDone: Int) {
    val context = LocalContext.current
    val store = remember { ExamDateStore(context) }
    var date by remember(ticketId) { mutableStateOf(store.get(ticketId)) }
    var picking by remember { mutableStateOf(false) }
    val res = context.resources

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.exam_plan_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            val d = date
            if (d == null) {
                Text(stringResource(R.string.exam_plan_none), style = MaterialTheme.typography.bodyLarge)
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.exam_plan_set))
                }
            } else {
                val a = ExamPlan.advise(d, LocalDate.now(), lessonsTotal, lessonsDone)
                val day = d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
                val days = res.getQuantityString(R.plurals.exam_plan_days, a.daysLeft.toInt().coerceAtLeast(0), a.daysLeft.toInt())
                Text(
                    when (a.phase) {
                        ExamPlan.Phase.PASSED -> stringResource(R.string.exam_plan_past, day)
                        ExamPlan.Phase.TODAY -> stringResource(R.string.exam_plan_today)
                        else -> stringResource(R.string.exam_plan_when, day, days)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(stringResource(R.string.exam_plan_progress, lessonsDone.coerceAtMost(lessonsTotal), lessonsTotal), style = MaterialTheme.typography.bodyLarge)
                val perDay = res.getQuantityString(R.plurals.exam_plan_lessons_a_day, a.lessonsPerDay, a.lessonsPerDay)
                val advice = when (a.phase) {
                    ExamPlan.Phase.LESSONS -> stringResource(R.string.exam_plan_lessons, perDay)
                    ExamPlan.Phase.FINAL_WEEK -> stringResource(R.string.exam_plan_final_week, perDay)
                    ExamPlan.Phase.REVISE -> stringResource(R.string.exam_plan_revise)
                    ExamPlan.Phase.TODAY -> stringResource(R.string.exam_plan_good_luck)
                    ExamPlan.Phase.PASSED -> stringResource(R.string.exam_plan_after)
                }
                Text(advice, style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { picking = true }) { Text(stringResource(R.string.exam_plan_change)) }
                    TextButton(onClick = { store.set(ticketId, null); date = null }) { Text(stringResource(R.string.exam_plan_clear)) }
                }
            }
        }
    }

    if (picking) {
        val initial = (date ?: LocalDate.now().plusMonths(2)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val picked = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        store.set(ticketId, picked)
                        date = picked
                    }
                    picking = false
                }) { Text(stringResource(R.string.seatime_ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.seatime_cancel)) } },
        ) { DatePicker(state = state) }
    }
}
