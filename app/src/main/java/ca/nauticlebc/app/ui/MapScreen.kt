package ca.nauticlebc.app.ui

import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.nauticlebc.app.R
import ca.nauticlebc.app.map.DepthBand
import ca.nauticlebc.app.map.DepthBands
import ca.nauticlebc.app.map.MapLight
import ca.nauticlebc.app.map.MapLights
import ca.nauticlebc.app.map.MapLightsFile
import ca.nauticlebc.app.map.MapName
import ca.nauticlebc.app.map.MapNames
import ca.nauticlebc.app.map.MapTiles
import ca.nauticlebc.app.map.Mercator
import ca.nauticlebc.app.map.MapSst
import ca.nauticlebc.app.map.MapPilotage
import ca.nauticlebc.app.map.PilotStation
import ca.nauticlebc.app.map.MapVts
import ca.nauticlebc.app.map.VtsPoint
import ca.nauticlebc.app.map.SstFile
import ca.nauticlebc.app.map.SstStation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

// The area the map data covers (tools/map/build_coast_tiles.py).
private const val WEST = -136.53
private const val EAST = -121.83
private const val NORTH = 56.17
private const val SOUTH = 47.47
private const val MIN_VIEW_ZOOM = 5.0
private const val MAX_VIEW_ZOOM = 16.0
private const val START_LON = -127.6
private const val START_LAT = 51.6
private const val START_ZOOM = 5.6

internal sealed interface MapLoad {
    data object Loading : MapLoad
    data object Missing : MapLoad
    class Ready(
        val tiles: MapTiles, val names: List<MapName>, val lights: MapLightsFile?, val depth: MapTiles?, val sst: SstFile?,
        val pilots: List<PilotStation> = emptyList(),
        val vts: List<VtsPoint> = emptyList(),
    ) : MapLoad
}

private class TileDraw(val full: Boolean, val fill: Path?, val shore: Path?)

private val EMPTY_TILE = TileDraw(false, null, null)

private fun pathOf(points: List<IntArray>, closed: Boolean): Path? {
    if (points.isEmpty()) return null
    return Path().apply {
        fillType = PathFillType.EvenOdd
        for (p in points) {
            moveTo(p[0].toFloat(), p[1].toFloat())
            var i = 2
            while (i < p.size) {
                lineTo(p[i].toFloat(), p[i + 1].toFloat())
                i += 2
            }
            if (closed) close()
        }
    }
}

/** Degrees and decimal minutes, the way a chart is read. */
private fun dm(value: Double, pos: String, neg: String): String {
    val a = abs(value)
    var d = floor(a).toInt()
    var m = (a - d) * 60.0
    if (m >= 59.95) { d += 1; m = 0.0 }
    return "%d°%04.1f′%s".format(d, m, if (value >= 0) pos else neg)
}

/**
 * The BC learning map: OpenStreetMap coastline drawn from tiles bundled with the app, so it works with no signal.
 * Pinch or use the buttons to zoom, drag to move. Learning map only, not for navigation.
 */
/** Where the map opens, and optionally a light or station card already open (used by the screenshot test). */
internal data class MapStart(
    val lon: Double = START_LON,
    val lat: Double = START_LAT,
    val zoom: Double = START_ZOOM,
    val light: String? = null,
    val station: String? = null,
    val pilot: String? = null,
    val layersOpen: Boolean = false,
    val vts: String? = null,
)

@Composable
fun MapScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val load by produceState<MapLoad>(MapLoad.Loading) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val tiles = context.assets.open("map/coast.bin").use { MapTiles(it.readBytes()) }
                val names = runCatching { context.assets.open("map/names.json").bufferedReader().use { MapNames.parse(it.readText()) } }
                    .getOrDefault(emptyList())
                val lights = runCatching { context.assets.open("map/lights.json").bufferedReader().use { MapLights.parse(it.readText()) } }
                    .getOrNull()
                val depth = runCatching { context.assets.open("map/depth.bin").use { MapTiles(it.readBytes()) } }.getOrNull()
                val sst = runCatching { context.assets.open("map/sst.json").bufferedReader().use { MapSst.parse(it.readText()) } }.getOrNull()
                val pilots = runCatching { context.assets.open("pilotage/stations.json").bufferedReader().use { MapPilotage.parse(it.readText()) } }
                    .getOrDefault(emptyList())
                val vts = runCatching { context.assets.open("map/vts.json").bufferedReader().use { MapVts.parse(it.readText()) } }
                    .getOrDefault(emptyList())
                MapLoad.Ready(tiles, names, lights, depth, sst, pilots, vts)
            }.getOrElse { MapLoad.Missing }
        }
    }
    MapFrame(load, onBack)
}

@Composable
internal fun MapFrame(load: MapLoad, onBack: () -> Unit, start: MapStart = MapStart(), creditsOpen: Boolean = false) {
    var showCredits by rememberSaveable { mutableStateOf(creditsOpen) }
    val lightsEdition = (load as? MapLoad.Ready)?.lights?.takeIf { it.lights.isNotEmpty() }?.edition
    val hasDepth = (load as? MapLoad.Ready)?.depth != null
    val hasSst = (load as? MapLoad.Ready)?.sst?.stations?.isNotEmpty() == true
    val hasPilots = (load as? MapLoad.Ready)?.pilots?.isNotEmpty() == true
    val hasVts = (load as? MapLoad.Ready)?.vts?.isNotEmpty() == true

    NauticleScaffold(title = stringResource(R.string.map_title), onBack = onBack) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Text(
                stringResource(R.string.map_banner),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
            when (val l = load) {
                MapLoad.Loading -> Text(stringResource(R.string.map_loading), Modifier.padding(16.dp))
                MapLoad.Missing -> Text(stringResource(R.string.map_missing), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
                is MapLoad.Ready -> MapView(l.tiles, l.names, l.lights?.lights.orEmpty(), l.depth, l.sst?.stations.orEmpty(), start, onCredits = { showCredits = true }, pilots = l.pilots, vts = l.vts)
            }
        }
    }
    if (showCredits) {
        AlertDialog(
            onDismissRequest = { showCredits = false },
            confirmButton = { TextButton(onClick = { showCredits = false }) { Text(stringResource(R.string.seatime_ok)) } },
            title = { Text(stringResource(R.string.map_credits_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.map_credits_osm), style = MaterialTheme.typography.bodyMedium)
                    lightsEdition?.let { Text(stringResource(R.string.map_credits_lights, it), style = MaterialTheme.typography.bodyMedium) }
                    if (hasDepth) Text(stringResource(R.string.map_credits_chs), style = MaterialTheme.typography.bodyMedium)
                    if (hasSst) Text(stringResource(R.string.map_credits_sst), style = MaterialTheme.typography.bodyMedium)
                    if (hasPilots) Text(stringResource(R.string.map_credits_pilotage), style = MaterialTheme.typography.bodyMedium)
                    if (hasVts) Text(stringResource(R.string.map_credits_vts), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.map_credits_not_nav), style = MaterialTheme.typography.bodyMedium)
                }
            },
        )
    }
}

@Composable
private fun MapView(
    tiles: MapTiles, names: List<MapName>, lights: List<MapLight>, depth: MapTiles?, stations: List<SstStation>, start: MapStart,
    onCredits: () -> Unit, pilots: List<PilotStation> = emptyList(), vts: List<VtsPoint> = emptyList(),
) {
    val context = LocalContext.current
    var cx by rememberSaveable { mutableDoubleStateOf(Mercator.x(start.lon)) }
    var cy by rememberSaveable { mutableDoubleStateOf(Mercator.y(start.lat)) }
    var zoom by rememberSaveable { mutableDoubleStateOf(start.zoom) }
    val cache = remember(tiles) { LruCache<Long, TileDraw>(600) }
    val layerStore = remember { MapLayerStore(context) }
    var layers by remember { mutableStateOf(layerStore.load()) }
    var showLayers by rememberSaveable { mutableStateOf(start.layersOpen) }
    val available = remember(names, lights, depth, stations, pilots, vts) {
        buildSet {
            add(MapLayer.GRID)
            if (depth != null) add(MapLayer.DEPTH)
            if (lights.isNotEmpty()) addAll(listOf(MapLayer.MAJOR_LIGHTS, MapLayer.COASTAL_LIGHTS, MapLayer.HARBOUR_LIGHTS, MapLayer.BUOYS, MapLayer.SECTORS, MapLayer.RANGES, MapLayer.LIGHT_LABELS, MapLayer.FOG, MapLayer.PRIVATE))
            if (names.isNotEmpty()) addAll(MapLayer.NAME_LAYERS)
            if (stations.isNotEmpty()) add(MapLayer.SST)
            if (pilots.isNotEmpty()) add(MapLayer.PILOTS)
            if (vts.isNotEmpty()) add(MapLayer.VTS)
        }
    }
    val showNames = MapLayer.NAME_LAYERS.any { it in layers }
    // Which layer each name is in, worked out once (names are split by kind and by the words in them).
    val nameLayers = remember(names) { names.map { nameLayer(it) } }
    val showDepth = MapLayer.DEPTH in layers
    val depthCache = remember(depth) { LruCache<Long, List<Pair<Int, Path>>>(400) }
    val shownLights = remember(lights, layers) { lights.filter { lightShown(it, layers) } }
    val showLights = shownLights.isNotEmpty()
    var selectedNo by rememberSaveable { mutableStateOf(start.light) }
    val selected = lights.firstOrNull { it.no == selectedNo }
    val showSst = MapLayer.SST in layers
    var selectedSst by rememberSaveable { mutableStateOf(start.station) }
    val selectedStation = stations.firstOrNull { it.name == selectedSst }
    val showPilots = MapLayer.PILOTS in layers
    var selectedPilot by rememberSaveable { mutableStateOf(start.pilot) }
    val pilotWord = stringResource(R.string.pilot_marker)
    val showVts = MapLayer.VTS in layers
    var selectedVts by rememberSaveable { mutableStateOf(start.vts) }
    val channelWord = stringResource(R.string.vts_channel_short)
    // Follow the app's chosen look (Night, Red and so on), not just the phone setting.
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.4f
    val bandColours = remember(dark) { if (dark) DEPTH_DARK else DEPTH_LIGHT }
    // Water with no depth data takes the 100-200 m shade, so survey gaps offshore do not show as patches.
    val water = bandColours[5]
    val land = if (dark) Color(0xFF4A4436) else Color(0xFFF1E6C4)
    val shore = if (dark) Color(0xFFC9B77E) else Color(0xFF6B5B2A)
    val grid = if (dark) Color(0x664F8FB0) else Color(0x663D7EA6)
    val outside = if (dark) Color(0xFF2B2B2B) else Color(0xFFDDDDDD)
    val ink = if (dark) Color(0xFFE6EEF3) else Color(0xFF1B2A41)
    val labelBack = if (dark) Color(0xCC0E2A3A) else Color(0xCCFFFFFF)
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 11.sp, color = ink)
    val nameStyles = remember(dark) {
        mapOf(
            "town" to TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ink),
            "village" to TextStyle(fontSize = 11.sp, color = ink),
            "locality" to TextStyle(fontSize = 10.sp, color = ink),
            "water" to TextStyle(fontSize = 13.sp, fontStyle = FontStyle.Italic, color = if (dark) Color(0xFF9FD0EE) else Color(0xFF1F5F8B)),
            "island" to TextStyle(fontSize = 12.sp, fontStyle = FontStyle.Italic, color = if (dark) Color(0xFFE9DCAE) else Color(0xFF5A4A1E)),
            "point" to TextStyle(fontSize = 10.sp, fontStyle = FontStyle.Italic, color = if (dark) Color(0xFFE9DCAE) else Color(0xFF5A4A1E)),
        )
    }
    val layouts = remember(dark) { HashMap<Int, TextLayoutResult>() }
    val halo = if (dark) Color(0x990E2A3A) else Color(0x99FFFFFF)

    val xMin = Mercator.x(WEST)
    val xMax = Mercator.x(EAST)
    val yMin = Mercator.y(NORTH)
    val yMax = Mercator.y(SOUTH)

    fun clampView() {
        zoom = zoom.coerceIn(MIN_VIEW_ZOOM, MAX_VIEW_ZOOM)
        cx = cx.coerceIn(xMin, xMax)
        cy = cy.coerceIn(yMin, yMax)
    }

    val centreBand = if (depth != null && showDepth) depthAt(depth, zoom, cx, cy) else null
    val depthText = centreBand?.let { b ->
        val lo = DepthBands.EDGES[b]
        if (b + 1 < DepthBands.EDGES.size) stringResource(R.string.map_depth_band, lo, DepthBands.EDGES[b + 1]) else stringResource(R.string.map_depth_deep, lo)
    }
    val centreText = stringResource(R.string.map_centre, dm(Mercator.lat(cy), "N", "S"), dm(Mercator.lon(cx), "E", "W")) +
        (depthText?.let { " · $it" } ?: "")
    val description = stringResource(R.string.map_description, centreText)
    val scaleFormat = stringResource(R.string.map_scale_nm)

    // Clip, so land drawn past the edge never paints over the banner or the title bar.
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = description }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                        val tile = 256.dp.toPx()
                        val s = tile * 2.0.pow(zoom)
                        val wx = cx + (centroid.x - size.width / 2) / s
                        val wy = cy + (centroid.y - size.height / 2) / s
                        zoom = (zoom + kotlin.math.log2(gestureZoom.toDouble())).coerceIn(MIN_VIEW_ZOOM, MAX_VIEW_ZOOM)
                        val s2 = tile * 2.0.pow(zoom)
                        cx = wx - (centroid.x - size.width / 2) / s2 - pan.x / s2
                        cy = wy - (centroid.y - size.height / 2) / s2 - pan.y / s2
                        clampView()
                    }
                }
                .pointerInput(shownLights, stations, pilots, vts, layers) {
                    detectTapGestures(onTap = { p ->
                        val s = 256.dp.toPx() * 2.0.pow(zoom)
                        val reach = 28.dp.toPx()
                        fun dist2(x: Double, y: Double): Double {
                            val dx = (x - cx) * s + size.width / 2 - p.x
                            val dy = (y - cy) * s + size.height / 2 - p.y
                            return dx * dx + dy * dy
                        }
                        val light = if (showLights) shownLights.filter { it.minZoom <= zoom + 0.25 }.minByOrNull { dist2(it.x, it.y) } else null
                        val station = if (showSst) stations.minByOrNull { dist2(it.x, it.y) } else null
                        val dl = light?.let { dist2(it.x, it.y) } ?: Double.MAX_VALUE
                        val ds = station?.let { dist2(it.x, it.y) } ?: Double.MAX_VALUE
                        val pilot = if (showPilots) pilots.minByOrNull { dist2(it.x, it.y) } else null
                        val dp = pilot?.let { dist2(it.x, it.y) } ?: Double.MAX_VALUE
                        val call = if (showVts && zoom >= VTS_ZOOM) vts.minByOrNull { dist2(it.x, it.y) } else null
                        val dv = call?.let { dist2(it.x, it.y) } ?: Double.MAX_VALUE
                        val r2 = (reach * reach).toDouble()
                        selectedNo = null
                        selectedSst = null
                        selectedPilot = null
                        selectedVts = null
                        if (dv <= r2 && dv <= dp && dv <= ds && dv <= dl) selectedVts = call?.id
                        else if (dp <= r2 && dp <= ds && dp <= dl) selectedPilot = pilot?.name
                        else if (ds <= r2 && ds <= dl) selectedSst = station?.name
                        else if (dl <= r2) selectedNo = light?.no
                    }, onDoubleTap = { p ->
                        val tile = 256.dp.toPx()
                        val s = tile * 2.0.pow(zoom)
                        cx += (p.x - size.width / 2) / s
                        cy += (p.y - size.height / 2) / s
                        zoom += 1.0
                        clampView()
                    })
                },
        ) {
            val tilePx = 256.dp.toPx()
            val s = tilePx * 2.0.pow(zoom)
            val w = size.width
            val h = size.height
            fun sx(x: Double) = ((x - cx) * s + w / 2).toFloat()
            fun sy(y: Double) = ((y - cy) * s + h / 2).toFloat()

            drawRect(water)
            if (depth != null && showDepth) depthBands(depth, zoom, cx, cy, s, depthCache, bandColours)
            val dz = floor(zoom + 0.5).toInt().coerceIn(tiles.minZoom, tiles.maxZoom)
            val n = 1 shl dz
            val tx0 = floor((cx - w / 2 / s) * n).toInt().coerceAtLeast(0)
            val tx1 = floor((cx + w / 2 / s) * n).toInt().coerceAtMost(n - 1)
            val ty0 = floor((cy - h / 2 / s) * n).toInt().coerceAtLeast(0)
            val ty1 = floor((cy + h / 2 / s) * n).toInt().coerceAtMost(n - 1)
            val unit = (s / n / MapTiles.EXTENT).toFloat()
            val stroke = Stroke(width = 1.3.dp.toPx() / unit)
            for (tx in tx0..tx1) for (ty in ty0..ty1) {
                val key = MapTiles.key(dz, tx, ty)
                val draw = cache.get(key) ?: run {
                    val t = tiles.tile(dz, tx, ty)
                    val d = if (t == null) EMPTY_TILE else TileDraw(t.fullLand, pathOf(t.rings, true), pathOf(t.lines, false))
                    cache.put(key, d)
                    d
                }
                if (draw === EMPTY_TILE) continue
                withTransform({
                    translate(sx(tx.toDouble() / n), sy(ty.toDouble() / n))
                    scale(unit, unit, pivot = Offset.Zero)
                }) {
                    if (draw.full) {
                        drawRect(land, size = Size(MapTiles.EXTENT.toFloat(), MapTiles.EXTENT.toFloat()))
                    } else {
                        draw.fill?.let { drawPath(it, land) }
                        draw.shore?.let { drawPath(it, shore, style = stroke) }
                    }
                }
            }
            // Grey out everything outside the area the map covers.
            val bl = sx(xMin); val br = sx(xMax); val bt = sy(yMin); val bb = sy(yMax)
            if (bl > 0) drawRect(outside, Offset.Zero, Size(bl, h))
            if (br < w) drawRect(outside, Offset(br, 0f), Size(w - br, h))
            if (bt > 0) drawRect(outside, Offset.Zero, Size(w, bt))
            if (bb < h) drawRect(outside, Offset(0f, bb), Size(w, h - bb))

            // Labels already drawn, so later ones (light characteristics, then place names) do not overlap them.
            val placed = ArrayList<androidx.compose.ui.geometry.Rect>()
            if (showPilots) pilotMarkers(pilots, cx, cy, s, selectedPilot, ink, pilotWord, measurer, placed)
            if (showSst) sstMarkers(stations, cx, cy, s, selectedSst, ink, measurer, placed)
            if (showLights) lightPilotage(
                shownLights, zoom, cx, cy, s, ink, measurer, labelStyle, halo, placed,
                sectors = MapLayer.SECTORS in layers, ranges = MapLayer.RANGES in layers,
            )
            if (showLights) lightSymbols(
                shownLights, zoom, cx, cy, s, selectedNo, ink, measurer, labelStyle, halo, placed,
                labels = MapLayer.LIGHT_LABELS in layers, fog = MapLayer.FOG in layers,
            )
            // Calling-in points over the light symbols, so a number on a lighthouse stays readable.
            if (showVts) vtsPoints(vts, zoom, cx, cy, s, selectedVts, ink, measurer, halo, channelWord, placed)
            if (showNames) placeNames(names, zoom, cx, cy, s, measurer, nameStyles, layouts, halo, ink, placed) { i -> nameLayers[i] in layers }
            if (MapLayer.GRID in layers) graticule(cx, cy, s, grid, measurer, labelStyle, labelBack)

            // Centre cross: the position read out below.
            val c = Offset(w / 2, h / 2)
            val arm = 10.dp.toPx()
            drawLine(ink, c - Offset(arm, 0f), c + Offset(arm, 0f), strokeWidth = 1.5.dp.toPx())
            drawLine(ink, c - Offset(0f, arm), c + Offset(0f, arm), strokeWidth = 1.5.dp.toPx())

            scaleBar(Mercator.lat(cy), s, ink, labelBack, measurer, labelStyle, scaleFormat)
        }

        Column(
            Modifier.align(Alignment.TopEnd).padding(start = 8.dp, end = 8.dp, top = 60.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val zin = stringResource(R.string.map_zoom_in)
            val zout = stringResource(R.string.map_zoom_out)
            val home = stringResource(R.string.map_reset)
            FilledTonalButton(onClick = { zoom += 1.0; clampView() }, modifier = Modifier.semantics { contentDescription = zin }) { Text("+") }
            FilledTonalButton(onClick = { zoom -= 1.0; clampView() }, modifier = Modifier.semantics { contentDescription = zout }) { Text("−") }
            FilledTonalButton(onClick = { cx = Mercator.x(START_LON); cy = Mercator.y(START_LAT); zoom = START_ZOOM }) { Text(home) }
            if (depth != null && showDepth) DepthLegend(bandColours, labelBack, ink)
        }
        FilledTonalButton(onClick = { showLayers = true }, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
            Text(stringResource(R.string.layers_button))
        }
        if (showLayers) {
            MapLayersDialog(layers, available, onChange = { new ->
                layers = new
                layerStore.save(new)
                if (selected != null && !lightShown(selected, new)) selectedNo = null
                if (MapLayer.SST !in new) selectedSst = null
                if (MapLayer.PILOTS !in new) selectedPilot = null
                if (MapLayer.VTS !in new) selectedVts = null
            }, onDismiss = { showLayers = false })
        }
        selected?.let { light ->
            val pos = stringResource(R.string.map_position, dm(light.lat, "N", "S"), dm(light.lon, "E", "W"))
            LightCard(light, pos, onClose = { selectedNo = null }, modifier = Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, bottom = 52.dp))
        }
        vts.firstOrNull { it.id == selectedVts }?.let { p ->
            val pos = stringResource(R.string.map_position, dm(p.lat, "N", "S"), dm(p.lon, "E", "W"))
            VtsCard(p, pos, onClose = { selectedVts = null }, modifier = Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, bottom = 52.dp))
        }
        pilots.firstOrNull { it.name == selectedPilot }?.let { st ->
            val pos = stringResource(R.string.map_position, dm(st.lat, "N", "S"), dm(st.lon, "E", "W"))
            PilotCard(st, pos, onClose = { selectedPilot = null }, modifier = Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, bottom = 52.dp))
        }
        selectedStation?.let { st ->
            val pos = stringResource(R.string.map_position, dm(st.lat, "N", "S"), dm(st.lon, "E", "W"))
            SstCard(st, pos, onClose = { selectedSst = null }, modifier = Modifier.align(Alignment.BottomCenter).padding(start = 8.dp, end = 8.dp, bottom = 52.dp))
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(labelBack)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(centreText, style = MaterialTheme.typography.labelLarge, color = ink, modifier = Modifier.weight(1f))
            TextButton(onClick = onCredits) { Text(stringResource(R.string.map_credits_short)) }
        }
    }
}

private val GRID_MINUTES = intArrayOf(1, 2, 5, 10, 15, 30, 60, 120, 300)

/** Latitude and longitude lines, spaced so they stay about an inch apart, labelled on the left and top edges. */
private fun DrawScope.graticule(
    cx: Double, cy: Double, s: Double, color: Color,
    measurer: androidx.compose.ui.text.TextMeasurer, style: TextStyle, back: Color,
) {
    val w = size.width
    val h = size.height
    val minGap = 90.dp.toPx()
    val pxPerDegLon = s / 360.0
    val stepMin = GRID_MINUTES.firstOrNull { it / 60.0 * pxPerDegLon >= minGap } ?: 300
    val step = stepMin / 60.0
    val lonL = Mercator.lon(cx - w / 2 / s)
    val lonR = Mercator.lon(cx + w / 2 / s)
    val latT = Mercator.lat(cy - h / 2 / s)
    val latB = Mercator.lat(cy + h / 2 / s)
    var lon = floor(lonL / step) * step
    while (lon <= lonR) {
        val x = ((Mercator.x(lon) - cx) * s + w / 2).toFloat()
        drawLine(color, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
        // Keep clear of the zoom buttons down the right-hand side.
        if (x < w - 120.dp.toPx()) label(measurer, dm(lon, "E", "W"), Offset(x + 3f, 60.dp.toPx()), style, back)
        lon += step
    }
    var lat = floor(latB / step) * step
    while (lat <= latT) {
        val y = ((Mercator.y(lat) - cy) * s + h / 2).toFloat()
        drawLine(color, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        // Keep clear of the Layers button and the longitude labels at the top.
        if (y > 84.dp.toPx()) label(measurer, dm(lat, "N", "S"), Offset(2f, y + 2f), style, back)
        lat += step
    }
}

private fun DrawScope.label(
    measurer: androidx.compose.ui.text.TextMeasurer, text: String, at: Offset, style: TextStyle, back: Color,
) {
    val layout = measurer.measure(text, style)
    drawRect(back, at, Size(layout.size.width + 4f, layout.size.height.toFloat()))
    drawText(layout, topLeft = at + Offset(2f, 0f))
}

private val SCALE_NM = doubleArrayOf(0.05, 0.1, 0.2, 0.5, 1.0, 2.0, 5.0, 10.0, 20.0, 50.0, 100.0)

/** A bar of a round number of nautical miles, about an inch and a half long. */
private fun DrawScope.scaleBar(
    lat: Double, s: Double, ink: Color, back: Color,
    measurer: androidx.compose.ui.text.TextMeasurer, style: TextStyle, unitFormat: String,
) {
    val metresPerPx = Mercator.metresPerWorld(lat) / s
    val target = 130.dp.toPx()
    val nm = SCALE_NM.lastOrNull { it * 1852.0 / metresPerPx <= target } ?: SCALE_NM.first()
    val len = (nm * 1852.0 / metresPerPx).toFloat()
    val x0 = 12.dp.toPx()
    val y0 = size.height - 64.dp.toPx()  // above the position bar along the bottom
    val number = if (nm < 1) "%.2f".format(nm).trimEnd('0') else "%.0f".format(nm)
    val layout = measurer.measure(unitFormat.format(number), style)
    drawRect(back, Offset(x0 - 4f, y0 - layout.size.height - 6f), Size(len + 8f, layout.size.height + 14f))
    drawLine(ink, Offset(x0, y0), Offset(x0 + len, y0), strokeWidth = 2.dp.toPx())
    drawLine(ink, Offset(x0, y0 - 5f), Offset(x0, y0 + 5f), strokeWidth = 2.dp.toPx())
    drawLine(ink, Offset(x0 + len, y0 - 5f), Offset(x0 + len, y0 + 5f), strokeWidth = 2.dp.toPx())
    drawText(layout, topLeft = Offset(x0, y0 - layout.size.height - 4f))
}

private const val MAX_LABELS = 160

/**
 * Place names, most important first; a name is skipped if it would overlap one already drawn. Towns, villages and
 * points get a dot; waters and islands are centred on the feature.
 */
private fun DrawScope.placeNames(
    names: List<MapName>, zoom: Double, cx: Double, cy: Double, s: Double,
    measurer: TextMeasurer, styles: Map<String, TextStyle>, layouts: HashMap<Int, TextLayoutResult>,
    halo: Color, ink: Color, placed: MutableList<androidx.compose.ui.geometry.Rect>, shown: (Int) -> Boolean,
) {
    val w = size.width
    val h = size.height
    val pad = 3.dp.toPx()
    val dot = 2.5.dp.toPx()
    var drawn = 0
    for ((i, name) in names.withIndex()) {
        if (name.z > zoom + 0.25 || !shown(i)) continue
        val px = ((name.x - cx) * s + w / 2).toFloat()
        val py = ((name.y - cy) * s + h / 2).toFloat()
        if (px < -200 || px > w + 200 || py < -50 || py > h + 50) continue
        val style = styles[name.k] ?: continue
        val layout = layouts.getOrPut(i) { measurer.measure(name.n, style) }
        val marked = name.k == "town" || name.k == "village" || name.k == "point" || name.k == "locality"
        val tl = if (marked) {
            Offset(px + dot + pad, py - layout.size.height / 2f)
        } else {
            Offset(px - layout.size.width / 2f, py - layout.size.height / 2f)
        }
        val rect = androidx.compose.ui.geometry.Rect(tl.x - pad, tl.y - pad, tl.x + layout.size.width + pad, tl.y + layout.size.height + pad)
        if (rect.right < 0 || rect.left > w || rect.bottom < 0 || rect.top > h) continue
        if (placed.any { it.overlaps(rect) }) continue
        placed.add(rect)
        drawRect(halo, Offset(tl.x - 2f, tl.y), Size(layout.size.width + 4f, layout.size.height.toFloat()))
        if (marked) drawCircle(ink, dot, Offset(px, py))
        drawText(layout, topLeft = tl)
        if (++drawn >= MAX_LABELS) break
    }
}

/**
 * Lights as a dot with a coloured flare, the way charts draw them; bigger lights show from further out. At closer
 * zooms the characteristic is written beside each light.
 */
private fun DrawScope.lightSymbols(
    lights: List<MapLight>, zoom: Double, cx: Double, cy: Double, s: Double, selected: String?, ink: Color,
    measurer: TextMeasurer, style: TextStyle, halo: Color, placed: MutableList<androidx.compose.ui.geometry.Rect>,
    labels: Boolean = true, fog: Boolean = true,
) {
    val w = size.width
    val h = size.height
    val r = 3.dp.toPx()
    val flare = 13.dp.toPx()
    val showText = labels && zoom >= 11.0
    for (l in lights) {
        if (l.minZoom > zoom + 0.25) continue
        val px = ((l.x - cx) * s + w / 2).toFloat()
        val py = ((l.y - cy) * s + h / 2).toFloat()
        if (px < -40 || px > w + 40 || py < -40 || py > h + 40) continue
        val colour = lightColour(l.character.colours.firstOrNull() ?: "W").let { if (it == lightColour("W")) Color(0xFFC2399A) else it }
        val tear = Path().apply {
            moveTo(px, py)
            lineTo(px - flare * 0.35f, py - flare * 0.8f)
            quadraticTo(px, py - flare * 1.25f, px + flare * 0.35f, py - flare * 0.8f)
            close()
        }
        drawPath(tear, colour.copy(alpha = 0.85f))
        drawCircle(ink, r, Offset(px, py))
        if (fog && zoom >= 9.0 && hasFogSignal(l)) fogSignal(Offset(px, py), PILOT_COLOUR)
        if (l.no == selected) drawCircle(ink, r * 4, Offset(px, py), style = Stroke(width = 2.dp.toPx()))
        if (showText) {
            val layout = measurer.measure(l.ch, style)
            val at = Offset(px + 8.dp.toPx(), py - flare * 0.9f)
            val rect = androidx.compose.ui.geometry.Rect(at.x, at.y, at.x + layout.size.width + 4f, at.y + layout.size.height)
            // Skip a characteristic that would sit on another; tapping the light still shows it.
            if (placed.none { it.overlaps(rect) }) {
                placed.add(rect)
                drawRect(halo, at, Size(layout.size.width + 4f, layout.size.height.toFloat()))
                drawText(layout, topLeft = at + Offset(2f, 0f))
            }
        }
    }
}

/**
 * Lightstation sea temperature markers: a small tag coloured by the latest monthly temperature, with the value on it,
 * pointing down at the station.
 */
private fun DrawScope.sstMarkers(
    stations: List<SstStation>, cx: Double, cy: Double, s: Double, selected: String?, ink: Color, measurer: TextMeasurer,
    placed: MutableList<androidx.compose.ui.geometry.Rect>,
) {
    val w = size.width
    val h = size.height
    val style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
    // The selected station first, so it always gets its tag; a tag that would cover another is left as a dot.
    for (st in stations.sortedBy { if (it.name == selected) 0 else 1 }) {
        val t = st.latest?.t ?: continue
        val px = ((st.x - cx) * s + w / 2).toFloat()
        val py = ((st.y - cy) * s + h / 2).toFloat()
        if (px < -60 || px > w + 60 || py < -60 || py > h + 60) continue
        val layout = measurer.measure("%.1f°".format(t), style)
        val pw = layout.size.width + 10.dp.toPx()
        val ph = layout.size.height + 4.dp.toPx()
        val tip = 6.dp.toPx()
        val tl = Offset(px - pw / 2, py - tip - ph)
        val colour = seaTempColour(t)
        val rect = androidx.compose.ui.geometry.Rect(tl.x, tl.y, tl.x + pw, py)
        if (placed.any { it.overlaps(rect) }) {
            drawCircle(colour, 4.dp.toPx(), Offset(px, py))
            drawCircle(ink, 2.dp.toPx(), Offset(px, py))
            continue
        }
        placed.add(rect)
        drawPath(Path().apply { moveTo(px, py); lineTo(px - tip, py - tip - 1); lineTo(px + tip, py - tip - 1); close() }, colour)
        drawRoundRect(colour, tl, Size(pw, ph), CornerRadius(ph / 2))
        if (st.name == selected) drawRoundRect(ink, tl, Size(pw, ph), CornerRadius(ph / 2), style = Stroke(width = 2.dp.toPx()))
        drawText(layout, topLeft = tl + Offset(5.dp.toPx(), 2.dp.toPx()))
        drawCircle(ink, 2.dp.toPx(), Offset(px, py))
    }
}

private val DEPTH_LIGHT = listOf(
    Color(0xFF8EC3E0), Color(0xFFA6D0E8), Color(0xFFBCDCEE), Color(0xFFCFE6F3),
    Color(0xFFDDEEF7), Color(0xFFE8F3FA), Color(0xFFF0F7FC), Color(0xFFF7FBFE),
)
private val DEPTH_DARK = listOf(
    Color(0xFF3A7393), Color(0xFF2F6584), Color(0xFF285874), Color(0xFF214B63),
    Color(0xFF1B3F54), Color(0xFF163446), Color(0xFF122A39), Color(0xFF0D202C),
)

/** Depth bands under the land, from the depth tiles at the nearest zoom. */
private fun DrawScope.depthBands(
    depth: MapTiles, zoom: Double, cx: Double, cy: Double, s: Double,
    cache: LruCache<Long, List<Pair<Int, Path>>>, colours: List<Color>,
) {
    val w = size.width
    val h = size.height
    val dz = floor(zoom + 0.5).toInt().coerceIn(depth.minZoom, depth.maxZoom)
    val n = 1 shl dz
    val tx0 = floor((cx - w / 2 / s) * n).toInt().coerceAtLeast(0)
    val tx1 = floor((cx + w / 2 / s) * n).toInt().coerceAtMost(n - 1)
    val ty0 = floor((cy - h / 2 / s) * n).toInt().coerceAtLeast(0)
    val ty1 = floor((cy + h / 2 / s) * n).toInt().coerceAtMost(n - 1)
    val unit = (s / n / MapTiles.EXTENT).toFloat()
    val e = MapTiles.EXTENT.toFloat()
    for (tx in tx0..tx1) for (ty in ty0..ty1) {
        val key = MapTiles.key(dz, tx, ty)
        val paths = cache.get(key) ?: run {
            val bands = depth.bands(dz, tx, ty).orEmpty()
            val p = bands.map { b ->
                b.band to (if (b.full) Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, e, e)) } else pathOf(b.rings, true) ?: Path())
            }
            cache.put(key, p)
            p
        }
        if (paths.isEmpty()) continue
        withTransform({
            translate(((tx.toDouble() / n - cx) * s + w / 2).toFloat(), ((ty.toDouble() / n - cy) * s + h / 2).toFloat())
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            for ((band, path) in paths) drawPath(path, colours[band.coerceIn(0, colours.lastIndex)])
        }
    }
}

/** The depth band at a world point, or null where there is no depth data. */
private fun depthAt(depth: MapTiles, zoom: Double, x: Double, y: Double): Int? {
    val dz = floor(zoom + 0.5).toInt().coerceIn(depth.minZoom, depth.maxZoom)
    val n = 1 shl dz
    val tx = floor(x * n).toInt()
    val ty = floor(y * n).toInt()
    val lx = (x * n - tx) * MapTiles.EXTENT
    val ly = (y * n - ty) * MapTiles.EXTENT
    return depth.bands(dz, tx, ty)?.lastOrNull { it.contains(lx, ly) }?.band
}

@Composable
private fun DepthLegend(colours: List<Color>, back: Color, ink: Color) {
    Column(
        Modifier.background(back).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(stringResource(R.string.map_depth_legend), style = MaterialTheme.typography.labelSmall, color = ink)
        DepthBands.EDGES.forEachIndexed { i, lo ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 18.dp, height = 12.dp).background(colours[i]))
                val label = if (i + 1 < DepthBands.EDGES.size) "$lo–${DepthBands.EDGES[i + 1]}" else "$lo+"
                Text(" $label", style = MaterialTheme.typography.labelSmall, color = ink)
            }
        }
    }
}
