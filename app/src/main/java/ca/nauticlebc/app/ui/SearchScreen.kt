package ca.nauticlebc.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.content.ContentBundle
import ca.nauticlebc.app.content.LessonSearch

/** Search every lesson's title, exam focus facts, summary and text. Works with no signal. */
@Composable
fun SearchScreen(bundle: ContentBundle, ticketId: String, onOpenLesson: (String) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var allTickets by rememberSaveable { mutableStateOf(ticketId.isEmpty()) }
    val pool = remember(bundle, ticketId, allTickets) {
        if (allTickets || ticketId.isEmpty()) bundle.lessons else bundle.lessons.filter { ticketId in it.tickets }
    }
    val index = remember(pool) { LessonSearch.index(pool) }
    val hits = remember(index, query) { LessonSearch.search(index, query) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val context = LocalContext.current

    NauticleScaffold(title = stringResource(R.string.search_title), onBack = onBack) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            if (ticketId.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !allTickets, onClick = { allTickets = false }, label = { Text(stringResource(R.string.search_this_ticket)) })
                    FilterChip(selected = allTickets, onClick = { allTickets = true }, label = { Text(stringResource(R.string.search_all_tickets)) })
                }
            }
            val status = when {
                LessonSearch.words(query).isEmpty() -> stringResource(R.string.search_prompt)
                hits.isEmpty() -> stringResource(R.string.search_none)
                else -> context.resources.getQuantityString(R.plurals.search_count, hits.size, hits.size)
            }
            Text(status, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(hits, key = { it.lesson.id }) { hit ->
                    Card(modifier = Modifier.fillMaxWidth().clickable { onOpenLesson(hit.lesson.id) }) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(hit.lesson.title, style = MaterialTheme.typography.titleMedium)
                            Text(hit.snippet, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
