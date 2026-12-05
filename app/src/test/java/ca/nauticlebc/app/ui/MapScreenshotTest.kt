package ca.nauticlebc.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import ca.nauticlebc.app.map.MapLights
import ca.nauticlebc.app.map.MapNames
import ca.nauticlebc.app.map.MapSst
import ca.nauticlebc.app.map.MapPilotage
import ca.nauticlebc.app.map.MapVts
import ca.nauticlebc.app.map.MapTiles
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the learning map with the real map files at a few places and saves PNGs to app/build/map-shots, so the map
 * can be looked at without a phone. Runs only when MAP_SHOTS=1 and the map files are present
 * (.github/workflows/map-shots.yml); otherwise every test is skipped.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class MapScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val dir = File("src/main/assets/map")

    private fun load(): MapLoad.Ready {
        assumeTrue(System.getenv("MAP_SHOTS") == "1" && File(dir, "coast.bin").exists())
        fun f(n: String) = File(dir, n).takeIf { it.exists() }
        return MapLoad.Ready(
            MapTiles(File(dir, "coast.bin").readBytes()),
            f("names.json")?.let { MapNames.parse(it.readText()) }.orEmpty(),
            f("lights.json")?.let { MapLights.parse(it.readText()) },
            f("depth.bin")?.let { MapTiles(it.readBytes()) },
            f("sst.json")?.let { MapSst.parse(it.readText()) },
            File("src/main/assets/pilotage/stations.json").takeIf { it.exists() }?.let { MapPilotage.parse(it.readText()) }.orEmpty(),
            f("vts.json")?.let { MapVts.parse(it.readText()) }.orEmpty(),
        )
    }

    private fun shot(name: String, start: MapStart, look: Look = Look.DAY) {
        val data = load()
        // The light card's lamp animates for ever, so drive the clock by hand instead of waiting for idle.
        rule.mainClock.autoAdvance = false
        rule.setContent { NauticleTheme(look) { MapFrame(data, onBack = {}, start = start, creditsOpen = false) } }
        repeat(5) { rule.mainClock.advanceTimeBy(400) }
        // Draw the window's views straight into a bitmap (captureToImage waits for a frame that never comes here).
        lateinit var bmp: Bitmap
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bmp))
        }
        val out = File("build/map-shots").apply { mkdirs() }
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun allBc() = shot("01-all-bc", MapStart())
    @Test fun northCoast() = shot("02-north-coast-z8", MapStart(lon = -130.4, lat = 54.1, zoom = 8.0))
    @Test fun princeRupert() = shot("03-prince-rupert-z11", MapStart(lon = -130.33, lat = 54.30, zoom = 11.0))
    @Test fun gulfIslands() = shot("04-gulf-islands-z10", MapStart(lon = -123.4, lat = 48.85, zoom = 10.0))
    @Test fun activePassClose() = shot("05-active-pass-z13", MapStart(lon = -123.30, lat = 48.87, zoom = 13.0))
    @Test fun straitDark() = shot("06-strait-dark-z7", MapStart(lon = -124.2, lat = 49.3, zoom = 7.0), Look.NIGHT)
    @Test fun lightCard() {
        val data = load()
        val no = data.lights?.lights?.firstOrNull { it.name.contains("Triple Island", true) }?.no
            ?: data.lights?.lights?.firstOrNull()?.no
        shot("07-light-card", MapStart(lon = -130.88, lat = 54.29, zoom = 9.0, light = no))
    }
    @Test fun sectorLights() = shot("09-victoria-sectors-z12", MapStart(lon = -123.40, lat = 48.42, zoom = 12.0))
    @Test fun fraserRanges() = shot("10-fraser-ranges-z12", MapStart(lon = -123.07, lat = 49.115, zoom = 12.0))
    @Test fun activePassSectorsDark() = shot("11-active-pass-sectors-dark-z12", MapStart(lon = -123.32, lat = 48.86, zoom = 12.0), Look.NIGHT)
    @Test fun pilotCard() = shot("12-pilot-card-triple-island", MapStart(lon = -130.75, lat = 54.25, zoom = 9.0, pilot = "Triple Island (Prince Rupert)"))
    @Test fun layersPanel() = shot("13-layers-panel", MapStart(lon = -130.33, lat = 54.30, zoom = 11.0, layersOpen = true))
    @Test fun vtsJohnstone() = shot("14-vts-johnstone-z9", MapStart(lon = -125.6, lat = 50.35, zoom = 9.0))
    @Test fun vtsGrenvilleCard() = shot("15-vts-card", MapStart(lon = -129.8, lat = 53.7, zoom = 9.0, vts = "Prince Rupert North 12"))
    @Test fun sstCard() = shot("08-sst-card", MapStart(lon = -130.6, lat = 53.5, zoom = 7.0, station = "Bonilla Island"))
}
