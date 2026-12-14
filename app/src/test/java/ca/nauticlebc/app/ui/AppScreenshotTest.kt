package ca.nauticlebc.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import ca.nauticlebc.app.R
import ca.nauticlebc.app.drills.DrillKind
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

    private fun settle(steps: Int = 10) = repeat(steps) {
        rule.mainClock.advanceTimeBy(200)
        Thread.sleep(50)
    }

    /** Taps the first node showing [text], scrolling to it first. */
    private fun tap(text: String) {
        // Scrolling animates and waits for the clock, so let the clock run for the scroll itself.
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText(text, substring = false)[0].performScrollTo()
        rule.mainClock.autoAdvance = false
        rule.onAllNodesWithText(text, substring = false)[0].performClick()
        settle()
    }

    private fun scrollTo(text: String) {
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText(text, substring = false)[0].performScrollTo()
        rule.mainClock.autoAdvance = false
        settle()
    }

    private fun str(id: Int) = rule.activity.getString(id)

    private fun shot(
        name: String,
        route: String,
        look: Look = Look.DAY,
        fontScale: Float = 1f,
        then: (() -> Unit)? = null,
    ) {
        assumeTrue(System.getenv("APP_SHOTS") == "1")
        if (fontScale != 1f) RuntimeEnvironment.setFontScale(fontScale)
        rule.mainClock.autoAdvance = false
        rule.setContent { NauticleTheme(look) { NauticleApp(startRoute = route) } }
        // The content bundle loads on a background thread; give it real time as well as frames.
        repeat(30) {
            rule.mainClock.advanceTimeBy(200)
            Thread.sleep(100)
        }
        then?.invoke()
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
    @Test fun homeLearn() = shot("01b-home-learn", Routes.HOME) { scrollTo(str(R.string.module_pilotage)) }
    @Test fun learnKnots() = shot("01c-learn-knots", Routes.HOME) { tap(str(R.string.module_knots)) }
    @Test fun guide() = shot("01d-guide", Routes.GUIDE)
    @Test fun guideMap() = shot("01e-guide-map", Routes.GUIDE) { scrollTo(str(R.string.guide_a_map)) }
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

    // Second pass: open every tool and drill, and step into the screens behind the buttons, to catch crashes.
    @Test fun toolEncounters() = shot("t01-tool-encounters", Routes.SIGNALS) { tap(str(R.string.signals_tab_encounters)) }
    @Test fun toolRisk() = shot("t02-tool-risk", Routes.SIGNALS) { tap(str(R.string.signals_tab_risk)) }
    @Test fun toolPlot() = shot("t03-tool-plot", Routes.SIGNALS) { tap(str(R.string.signals_tab_plot)) }
    @Test fun toolVessels() = shot("t04-tool-vessels", Routes.SIGNALS) { tap(str(R.string.signals_tab_vessels)) }
    @Test fun toolSound() = shot("t05-tool-sound", Routes.SIGNALS) { tap(str(R.string.signals_tab_sound)) }
    @Test fun toolFlags() = shot("t06-tool-flags", Routes.SIGNALS) { tap(str(R.string.signals_tab_flags)) }
    @Test fun toolLights() = shot("t07-tool-lights", Routes.SIGNALS) { tap(str(R.string.signals_tab_lights)) }
    @Test fun toolMayday() = shot("t08-tool-mayday", Routes.SIGNALS) { tap(str(R.string.signals_tab_mayday)) }
    @Test fun toolPass() = shot("t09-tool-pass", Routes.SIGNALS) { tap(str(R.string.signals_tab_pass)) }
    @Test fun toolForecast() = shot("t10-tool-forecast", Routes.SIGNALS) { tap(str(R.string.signals_tab_forecast)) }
    @Test fun toolKnots() = shot("t11-tool-knots", Routes.SIGNALS) { tap(str(R.string.signals_tab_knots)) }
    @Test fun toolLoading() = shot("t12-tool-loading", Routes.SIGNALS) { tap(str(R.string.signals_tab_loading)) }
    @Test fun toolTrim() = shot("t13-tool-trim", Routes.SIGNALS) { tap(str(R.string.signals_tab_trim)) }
    @Test fun toolGz() = shot("t14-tool-gz", Routes.SIGNALS) { tap(str(R.string.signals_tab_gz)) }
    @Test fun drillKinds() {
        // Every drill kind in turn on one screen; the picture is the last one.
        shot("t20-drills-all-kinds", Routes.DRILLS) { DrillKind.entries.forEach { tap(str(it.label)) } }
    }
    @Test fun quizAnswered() = shot("t21-quiz-answered", Routes.quiz("stability.waves-and-towline")) {
        rule.onAllNodesWithText("A.", substring = true)[0].performClick(); settle()
    }
    @Test fun mockAnswered() = shot("t22-mock-answered", Routes.mock("mock.bridge-watch-practice-2")) {
        rule.onAllNodesWithText("A.", substring = true)[0].performClick(); settle()
    }
    @Test fun oralCards() = shot("t23-oral-cards", Routes.oral("master-limited-60gt")) { tap("Quick cards") }
    @Test fun chartView() = shot("t24-chart", Routes.CHARTS) { tap("Training Harbour") }
    @Test fun logbookNew() = shot("t25-logbook-new", Routes.LOGBOOK) { tap("New entry") }
    @Test fun seaTimeAdd() = shot("t26-sea-time-add", Routes.SEA_TIME) { tap(str(R.string.seatime_add_trip)) }
    @Test fun examDate() = shot("t27-exam-date", Routes.ticket("fishing-master-4")) { tap("Set my exam date") }
    @Test fun accountContact() = shot("t28-account-contact", Routes.ACCOUNT) {
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText(str(R.string.contact_feedback))[0].performScrollTo()
        rule.mainClock.autoAdvance = false
        settle()
    }
    @Test fun knotsModule() = shot("t29-knots-module", Routes.module("knots", "bridge-watch-rating"))
    @Test fun knotLesson() = shot("t30-knot-bowline", Routes.lesson("knots.bowline")) {
        rule.mainClock.autoAdvance = true
        rule.onAllNodesWithText("Bowline, step by step")[0].performScrollTo()
        rule.mainClock.autoAdvance = false
        settle()
    }
}
