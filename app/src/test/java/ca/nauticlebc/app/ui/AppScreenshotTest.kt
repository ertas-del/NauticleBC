package ca.nauticlebc.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the main screens of the app with the real content bundle and saves PNGs to app/build/map-shots, so layout
 * problems (overlaps, hidden buttons, text cut off at large font sizes) can be seen without a phone. Runs only when
 * APP_SHOTS=1 (.github/workflows/map-shots.yml); otherwise every test is skipped.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class AppScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String, route: String, look: Look = Look.DAY, fontScale: Float = 1f) {
        assumeTrue(System.getenv("APP_SHOTS") == "1")
        if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
        rule.mainClock.autoAdvance = false
        rule.setContent { NauticleTheme(look) { NauticleApp(startRoute = route) } }
        // The content bundle loads on a background thread; give it real time as well as frames.
        repeat(30) {
            rule.mainClock.advanceTimeBy(200)
            Thread.sleep(100)
        }
        lateinit var bmp: Bitmap
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bmp))
        }
        val out = File("build/map-shots").apply { mkdirs() }
        File(out, "app-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun home() = shot("01-home", Routes.HOME)
    @Test fun homeNight() = shot("02-home-night", Routes.HOME, Look.NIGHT)
    @Test fun homeBigText() = shot("03-home-big-text", Routes.HOME, fontScale = 1.6f)
    @Test fun tickets() = shot("04-tickets", Routes.TICKETS)
    @Test fun ticket60() = shot("05-ticket-60", Routes.ticket("master-limited-60gt"))
    @Test fun ticketFm4() = shot("06-ticket-fm4", Routes.ticket("fishing-master-4"))
    @Test fun module() = shot("07-module-stability", Routes.module("stability", "master-limited-60gt"))
    @Test fun lesson() = shot("08-lesson", Routes.lesson("stability.waves-and-towline"))
    @Test fun lessonBigText() = shot("09-lesson-big-text", Routes.lesson("stability.free-surface"), fontScale = 1.6f)
    @Test fun quiz() = shot("10-quiz", Routes.quiz("stability.waves-and-towline"))
    @Test fun quizBigText() = shot("11-quiz-big-text", Routes.quiz("colregs.rule-05.lookout"), fontScale = 1.6f)
    @Test fun mocks() = shot("12-mocks-60", Routes.mocks("master-limited-60gt"))
    @Test fun mock() = shot("13-mock-ns1-2", Routes.mock("mock.ns1-practice-2"))
    @Test fun examFocus() = shot("14-exam-focus", Routes.examFocus("colregs", "master-limited-60gt"))
    @Test fun oral() = shot("15-oral-fm4", Routes.oral("fishing-master-4"))
    @Test fun drills() = shot("16-drills", Routes.DRILLS)
    @Test fun signals() = shot("17-signals", Routes.SIGNALS)
    @Test fun almanac() = shot("18-almanac", Routes.ALMANAC)
    @Test fun logbook() = shot("19-logbook", Routes.LOGBOOK)
    @Test fun seaTime() = shot("20-sea-time", Routes.SEA_TIME)
    @Test fun account() = shot("21-account", Routes.ACCOUNT)
    @Test fun charts() = shot("22-charts", Routes.CHARTS)
    @Test fun search() = shot("23-search", Routes.SEARCH)
    @Test fun due() = shot("24-due", Routes.DUE)
    @Test fun privacy() = shot("25-privacy", Routes.PRIVACY)
}
