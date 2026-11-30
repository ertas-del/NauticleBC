package ca.nauticlebc.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.content.Figure
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A picture inside a lesson, shown open so the learner sees it while reading. It can be folded away,
 * and its written description is one tap away. The drawing sits on a white panel in every theme,
 * and its description is what TalkBack announces.
 */
@Composable
fun FigureCard(figure: Figure, modifier: Modifier = Modifier) {
    var open by rememberSaveable(figure.id) { mutableStateOf(true) }
    var describe by rememberSaveable(figure.id + ":alt") { mutableStateOf(false) }
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!open) {
                TextButton(onClick = { open = true }) {
                    Text(
                        text = stringResource(R.string.figure_show, figure.caption),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                return@Column
            }
            val context = LocalContext.current
            val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, figure.id) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        context.applicationContext.assets.open("content/figures/${figure.id}.png")
                            .use { BitmapFactory.decodeStream(it) }?.asImageBitmap()
                    }.getOrNull()
                }
            }
            val loaded = bitmap
            if (loaded != null) {
                Surface(color = Color.White, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                    Image(
                        bitmap = loaded,
                        contentDescription = figure.alt,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                    )
                }
            } else {
                Text(text = stringResource(R.string.figure_missing), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = figure.caption,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
            if (describe) {
                Text(text = figure.alt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp))
            }
            Row {
                TextButton(onClick = { describe = !describe }) {
                    Text(stringResource(if (describe) R.string.figure_describe_hide else R.string.figure_describe))
                }
                TextButton(onClick = { open = false }) {
                    Text(stringResource(R.string.figure_hide_short))
                }
            }
        }
    }
}
