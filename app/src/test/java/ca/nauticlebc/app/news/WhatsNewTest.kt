package ca.nauticlebc.app.news

import ca.nauticlebc.app.update.UpdateCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WhatsNewTest {
    private val file = NewsFile(
        welcome = "hi",
        entries = listOf(NewsEntry("2026-12-01", "a", listOf("x")), NewsEntry("2026-12-02", "b", listOf("y"))),
    )

    @Test
    fun firstInstallShowsEverythingNewestFirst() {
        assertEquals(listOf("2026-12-02", "2026-12-01"), WhatsNew.unseen(file, null).map { it.id })
    }

    @Test
    fun afterAnUpdateOnlyTheNewEntries() {
        assertEquals(listOf("2026-12-02"), WhatsNew.unseen(file, "2026-12-01").map { it.id })
        assertTrue(WhatsNew.unseen(file, "2026-12-02").isEmpty())
    }

    @Test
    fun shippedNewsFileParses() {
        val text = File("src/main/assets/whats-new.json").readText()
        val parsed = WhatsNew.parse(text)
        assertNotNull(parsed)
        assertTrue(parsed!!.entries.isNotEmpty())
        assertEquals(parsed.entries.size, parsed.entries.map { it.id }.toSet().size)
        assertTrue(parsed.entries.all { it.items.isNotEmpty() })
    }

    @Test
    fun releaseInfoComparesByVersionCode() {
        val info = UpdateCheck.parse("""{"versionCode": 150, "versionName": "0.2.50", "built": "2026-12-03", "commit": "abc1234"}""")
        assertNotNull(info)
        assertTrue(UpdateCheck.isNewer(info, installed = 149))
        assertFalse(UpdateCheck.isNewer(info, installed = 150))
        assertFalse(UpdateCheck.isNewer(UpdateCheck.parse("not json"), installed = 1))
    }
}
