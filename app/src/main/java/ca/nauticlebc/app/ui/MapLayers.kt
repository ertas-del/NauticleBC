package ca.nauticlebc.app.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.map.MapLight
import ca.nauticlebc.app.map.MapName

/**
 * Every kind of thing the learning map can show, each with its own switch. Main layers are what most people want
 * on; detail layers fill the map in. Names follow the place kinds in names.json; lights are sorted from the List of
 * Lights entry (see [lightLayer]).
 */
enum class MapLayer(val key: String, @StringRes val label: Int, val main: Boolean) {
    MAJOR_LIGHTS("major_lights", R.string.layer_major_lights, true),
    COASTAL_LIGHTS("coastal_lights", R.string.layer_coastal_lights, true),
    BUOYS("buoys", R.string.layer_buoys, true),
    SECTORS("sectors", R.string.layer_sectors, true),
    RANGES("ranges", R.string.layer_ranges, true),
    PILOTS("pilots", R.string.layer_pilots, true),
    VTS("vts", R.string.layer_vts, true),
    TOWNS("towns", R.string.layer_towns, true),
    PASSES("passes", R.string.layer_passes, true),
    POINTS("points", R.string.layer_points, true),
    DEPTH("depth", R.string.layer_depth, true),
    GRID("grid", R.string.layer_grid, true),
    LIGHT_LABELS("light_labels", R.string.layer_light_labels, false),
    HARBOUR_LIGHTS("harbour_lights", R.string.layer_harbour_lights, false),
    FOG("fog", R.string.layer_fog, false),
    PRIVATE("private", R.string.layer_private, false),
    VILLAGES("villages", R.string.layer_villages, false),
    LOCALITIES("localities", R.string.layer_localities, false),
    ISLANDS("islands", R.string.layer_islands, false),
    BAYS("bays", R.string.layer_bays, false),
    ROCKS("rocks", R.string.layer_rocks, false),
    SST("sst", R.string.layer_sst, false);

    companion object {
        /** The layers that hold place names. */
        val NAME_LAYERS = setOf(TOWNS, VILLAGES, LOCALITIES, PASSES, BAYS, ISLANDS, POINTS, ROCKS)

        /**
         * "Run the coast": a minimal set for travelling up and down the coast. The major and coastal lights with
         * their characteristics, the passes, narrows and channels, the points, the towns, the VTS calling-in points
         * and pilot stations, and the grid.
         */
        val TRAVEL = setOf(MAJOR_LIGHTS, COASTAL_LIGHTS, LIGHT_LABELS, PASSES, POINTS, TOWNS, PILOTS, VTS, GRID)
    }
}

private val PASS_WORDS = Regex("""\b(Pass|Passage|Narrows|Channel|Strait|Sound|Reach|Rapids|Gap|Entrance|Opening|Canal|Run|Gut)\b""")
private val ROCK_WORDS = Regex("""\b(Rock|Rocks|Reef|Reefs|Shoal|Shoals|Bank|Banks|Ledge|Ledges|Breaker|Breakers)\b""")

/** Which layer a place name belongs to: water names split into passes and bays, point names into points and rocks. */
internal fun nameLayer(n: MapName): MapLayer? = when (n.k) {
    "town" -> MapLayer.TOWNS
    "village" -> MapLayer.VILLAGES
    "locality" -> MapLayer.LOCALITIES
    "island" -> MapLayer.ISLANDS
    "water" -> if (PASS_WORDS.containsMatchIn(n.n)) MapLayer.PASSES else MapLayer.BAYS
    "point" -> if (ROCK_WORDS.containsMatchIn(n.n)) MapLayer.ROCKS else MapLayer.POINTS
    else -> null
}

private val FOG_WORDS = Regex("""\b(fog|horn|bell|whistle|gong|siren|diaphone)\b""", RegexOption.IGNORE_CASE)

/**
 * Which layer a light belongs to: lighted buoys; major lights (nominal range 15 nm or more); coastal lights
 * (8 to 14 nm, the lights you pick up running the coast); harbour and minor lights (under 8 nm).
 */
internal fun lightLayer(l: MapLight): MapLayer = when {
    "buoy" in l.desc.lowercase() || "buoy" in l.name.lowercase() -> MapLayer.BUOYS
    (l.r ?: 0.0) >= 15.0 -> MapLayer.MAJOR_LIGHTS
    (l.r ?: 0.0) >= 8.0 -> MapLayer.COASTAL_LIGHTS
    else -> MapLayer.HARBOUR_LIGHTS
}

internal fun isPrivateAid(l: MapLight): Boolean = "private" in l.desc.lowercase() || "private" in l.rem.lowercase()

internal fun hasFogSignal(l: MapLight): Boolean = FOG_WORDS.containsMatchIn(l.rem)

/** Whether a light is drawn with the given layers on. */
internal fun lightShown(l: MapLight, on: Set<MapLayer>): Boolean =
    lightLayer(l) in on && (MapLayer.PRIVATE in on || !isPrivateAid(l))

/** Keeps the learner's map layer choices between launches: the set of layers switched off. */
class MapLayerStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("map_layers", Context.MODE_PRIVATE)

    fun load(): Set<MapLayer> {
        val off = prefs.getStringSet("off", emptySet()).orEmpty()
        return MapLayer.entries.filter { it.key !in off }.toSet()
    }

    fun save(on: Set<MapLayer>) {
        prefs.edit().putStringSet("off", MapLayer.entries.filter { it !in on }.map { it.key }.toSet()).apply()
    }
}

/** The layers panel: one switch per layer, in a main group and a detail group, with quick presets. */
@Composable
internal fun MapLayersDialog(
    on: Set<MapLayer>, available: Set<MapLayer>, onChange: (Set<MapLayer>) -> Unit, onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.layers_done)) } },
        title = { Text(stringResource(R.string.layers_title)) },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onChange(available) }) { Text(stringResource(R.string.layers_all)) }
                    OutlinedButton(onClick = { onChange(available.filter { it.main }.toSet()) }) { Text(stringResource(R.string.layers_main_only)) }
                }
                OutlinedButton(onClick = { onChange(available intersect MapLayer.TRAVEL) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.layers_travel))
                }
                Text(stringResource(R.string.layers_travel_note), style = MaterialTheme.typography.bodySmall)
                for ((main, heading) in listOf(true to R.string.layers_main, false to R.string.layers_detail)) {
                    Text(
                        stringResource(heading), style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp).semantics { heading() },
                    )
                    for (layer in MapLayer.entries.filter { it.main == main && it in available }) {
                        val checked = layer in on
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(value = checked, role = Role.Switch, onValueChange = { onChange(if (it) on + layer else on - layer) })
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(layer.label), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 8.dp))
                            Switch(checked = checked, onCheckedChange = null)
                        }
                    }
                }
            }
        },
    )
}
