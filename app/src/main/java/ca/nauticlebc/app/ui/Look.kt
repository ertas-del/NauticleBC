package ca.nauticlebc.app.ui

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R

/** How the whole app is coloured. Stored with the reading settings, so it travels with the account. */
enum class Look(@StringRes val label: Int, @StringRes val note: Int) {
    FOLLOW_PHONE(R.string.look_follow, R.string.look_follow_note),
    DAY(R.string.look_day, R.string.look_day_note),
    NIGHT(R.string.look_night, R.string.look_night_note),
    PAPER(R.string.look_paper, R.string.look_paper_note),
    RED(R.string.look_red, R.string.look_red_note),
}

/** The learner's colour choice, read once at start and changed from the chooser; every screen follows it. */
object LookState {
    private const val FILE = "reading_prefs"
    private const val KEY = "look"
    var current by mutableStateOf(Look.FOLLOW_PHONE)
        private set

    fun load(context: Context) {
        val saved = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        current = Look.entries.firstOrNull { it.name == saved } ?: Look.FOLLOW_PHONE
    }

    fun set(context: Context, look: Look) {
        current = look
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, look.name).apply()
    }
}

/**
 * Red light for the wheelhouse at night: on Android 12 and later every pixel, pictures included, is turned into
 * shades of red so night vision is kept. Older phones get the red colour scheme only.
 */
fun Modifier.redLight(on: Boolean): Modifier =
    if (!on || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) this
    else graphicsLayer {
        val matrix = ColorMatrix(
            floatArrayOf(
                // Keeps the red scheme's own reds and turns anything else (pictures, the navy bar) into red of
                // similar brightness. Green and blue are dropped, as night vision needs.
                1.00f, 0.50f, 0.25f, 0f, 0f,
                0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        renderEffect = RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)).asComposeRenderEffect()
    }

/** Chooser for the app's colours, used from Home and from a lesson's reading controls. */
@Composable
fun LookDialog(context: Context, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.look_title)) },
        text = {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Look.entries.forEach { look ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = LookState.current == look,
                                onClick = { LookState.set(context, look) },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = LookState.current == look, onClick = null)
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(stringResource(look.label), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(look.note), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.look_done)) } },
    )
}
