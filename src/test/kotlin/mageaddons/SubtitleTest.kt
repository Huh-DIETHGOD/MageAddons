package mageaddons

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*
import mageaddons.config.*
import mageaddons.core.Floor
import mageaddons.features.dungeon.subtitles.ChatSource
import mageaddons.features.dungeon.subtitles.SubtitleMatch
import mageaddons.features.dungeon.subtitles.SubtitleRule
import mageaddons.features.dungeon.subtitles.SubtitleSession
import org.junit.jupiter.api.io.TempDir

class SubtitleTest {
    private val rule = SubtitleRule(trigger = "Wither Key", text = "&6&lKey obtained!")
    private val session = SubtitleSession()
    private val game = ChatSource.GAME

    @Test
    fun modesCaseAndSource() {
        assertTrue(rule.matches("A WITHER KEY dropped", game))
        assertFalse(rule.copy(caseSensitive = true).matches("wither key", game))
        assertTrue(rule.copy(match = SubtitleMatch.STARTS).matches("Wither Key dropped", game))
        assertTrue(rule.copy(match = SubtitleMatch.ENDS).matches("Got a Wither Key", game))
        assertFalse(rule.copy(match = SubtitleMatch.EXACT).matches("Got a Wither Key", game))
        assertTrue(rule.copy(match = SubtitleMatch.EXACT).matches("Wither Key", game))
        assertFalse(rule.copy(source = ChatSource.PLAYER).matches("Wither Key", game))
        assertFalse(rule.copy(enabled = false).matches("Wither Key", game))
        assertFalse(rule.copy(trigger = "").matches("Anything", game))
    }

    @Test
    fun cleanupAndGating() {
        val rules = listOf(rule)
        session.accept(rules, "Wither Key", game, 0)
        assertNull(session.active(0))
        session.observe(Floor.M7)
        session.accept(rules, "§eWither§r\u00a0Key", game, 50)
        assertEquals("Wither Key", session.active(200)?.message)
        session.observe(Floor.M7)
        assertEquals(Floor.M7, session.active(500)?.floor)
        session.observe(Floor.F7)
        assertNull(session.active(510))
        session.accept(rules, "Wither Key", game, 520)
        assertEquals(Floor.F7, session.active(530)?.floor)
        session.observe(null)
        assertNull(session.active(540))
    }

    @Test
    fun priorityCooldownExpiry() {
        val rules = listOf(rule, rule.copy(trigger = "key", text = "another"))
        session.observe(Floor.F1)
        session.accept(rules, "Wither Key", game, 100)
        assertSame(rule, session.active(100)?.rule)
        session.accept(rules, "Wither Key", game, 150)
        assertEquals("another", session.active(200)?.rule?.text)
        session.accept(rules, "Wither Key", game, 300)
        assertEquals(150L, session.active(300)?.start)
        session.accept(rules, "Wither Key", game, 1100)
        assertEquals(1100L, session.active(1101)?.start)
        assertNull(session.active(1100L + rule.totalMs))
    }

    @Test
    fun animationAndValidation() {
        val anim = rule.copy(fadeInMs = 100, holdMs = 1500, fadeOutMs = 200)
        assertEquals(0f, anim.opacity(0))
        assertEquals(.5f, anim.opacity(50))
        assertEquals(1f, anim.opacity(1599))
        assertEquals(.5f, anim.opacity(1700))
        assertEquals(0f, anim.opacity(1800))
        assertEquals(1f, rule.copy(fadeInMs = 0, fadeOutMs = 0).opacity(0))
        assertNotNull(rule.copy(text = "&a&l\\n").validationError())
        assertNotNull(rule.copy(text = "&#ABCDEF").validationError())
        assertNotNull(rule.copy(x = Float.NaN).validationError())
        assertNotNull(rule.copy(holdMs = 0).validationError())
        assertNull(rule.validationError())
    }

    @Test
    fun legacyAndBrokenRulesKeepOtherSettings(@TempDir dir: Path) {
        val previous = dir.resolve("saved.json")
        Settings.save(previous)
        try {
            val file = dir.resolve("settings.json")
            Files.writeString(file, """{"mapX":32,"dungeonBlockVisuals":true}""")
            Settings.load(file)
            assertEquals(32, Config.mapX)
            assertTrue(Config.dungeonBlockVisuals)
            assertFalse(Config.chatSubtitles)
            assertTrue(Config.subtitleRules.isEmpty())
            Config.subtitleRules = listOf(rule)
            Settings.save(file)
            Files.writeString(file, Files.readString(file).replace(""""subtitleRules": [""",
                """"subtitleRules": [null, {"match":"UNKNOWN","trigger":"bad"},"""))
            Settings.load(file)
            assertEquals(32, Config.mapX)
            assertEquals(listOf(rule), Config.subtitleRules)
        } finally {
            Settings.load(previous)
        }
    }

    @Test
    fun immutableDraftAndPersistence(@TempDir dir: Path) {
        val old = dir.resolve("old.json")
        Settings.save(old)
        try {
            val draft = ConfigDraft(Config)
            draft.values.chatSubtitles = true
            val expected = listOf(rule, rule.copy(text = "&a绿字\\n&#80FF00{message}", x = .72f, match = SubtitleMatch.EXACT))
            draft.values.subtitleRules = expected
            assertTrue(Config.subtitleRules.isEmpty())
            draft.apply()
            val file = dir.resolve("settings.json")
            Settings.save(file)
            Config.subtitleRules = emptyList()
            Settings.load(file)
            assertTrue(Config.chatSubtitles)
            assertEquals(expected, Config.subtitleRules)
            assertEquals(setOf(Section.SUBTITLES), ConfigMenu.search("chat subtitles").keys)
        } finally {
            Settings.load(old)
        }
    }
}
