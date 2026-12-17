package mageaddons.hotkeys

import com.mojang.blaze3d.platform.InputConstants as Keys
import mageaddons.config.*
import mageaddons.features.hotkeys.*
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class HotkeyTest {
    private val key = Chord(Keys.KEY_J)
    private val rule = HotkeyRule("Time", "/time query daytime", key, scope = HotkeyScope.ANY)
    private val session = HotkeySession()

    @Test fun normalizeBothSidesAndIgnoreLocks() {
        val ctrlShift = Chord.from(Keys.KEY_J, Keys.MOD_CONTROL or Keys.MOD_SHIFT)
        assertEquals(ctrlShift, Chord.from(Keys.KEY_J, 0x41 or Keys.MOD_NUM_LOCK))
        assertEquals(ctrlShift, Chord.from(Keys.KEY_J, 0x82 or Keys.MOD_CAPS_LOCK))
        assertNotEquals(key, ctrlShift)
        assertFalse(Chord(Keys.KEY_LSHIFT).valid)
        assertFalse(Chord(Keys.KEY_RGUI).valid)
        assertFalse(Chord(Keys.KEY_ESCAPE).valid)
        assertFalse(Chord(-1).valid)
    }

    @Test fun onlyOneCommandAndPreserveArguments() {
        assertEquals("time query daytime", rule.payload)
        assertEquals("msg Test 绿字  123", rule.copy(command = " msg Test 绿字  123 ").payload)
        for (text in listOf("", "  ", "/", "/ cmd", "/a\r/b", "/a\n/b", "/a\u0000", "a".repeat(256)))
            assertNotNull(rule.copy(command = text).validationError(), text)
        assertNull(rule.copy(command = "/" + "a".repeat(255)).validationError())
        assertNotNull(rule.copy(cooldownMs = -1).validationError())
        assertNotNull(rule.copy(cooldownMs = 600001).validationError())
    }

    @Test fun cooldownOnlyAfterAllowedPressAndResetOnChange() {
        val rules = listOf(rule)
        assertNull(session.resolve(rules, key, 1) { false })
        assertNull(session.resolve(rules, Chord(Keys.KEY_J, Keys.MOD_ALT), 1) { true })
        assertEquals(rule.payload, session.resolve(rules, key, 2) { it == HotkeyScope.ANY })
        assertNull(session.resolve(rules, key, 501) { true })
        assertEquals(rule.payload, session.resolve(rules, key, 502) { true })
        session.clear()
        assertEquals(rule.payload, session.resolve(rules, key, 503) { true })
        assertEquals("ma", session.resolve(listOf(rule.copy(command = "/ma")), key, 504) { true })
        assertNull(session.resolve(listOf(rule.copy(enabled = false)), key, 505) { true })
    }

    @Test fun duplicatesCannotDispatchTwice() {
        val other = rule.copy(command = "/ma af")
        assertEquals(rule, other.conflict(listOf(rule), null))
        assertNull(other.conflict(listOf(rule), 0))
        assertNull(other.conflict(listOf(rule.copy(enabled = false)), null))
        assertNull(other.copy(enabled = false).conflict(listOf(rule), null))
        assertEquals(rule.payload, session.resolve(listOf(rule, other), key, 1000) { true })
    }

    @Test fun presetsAndCancelledDraft() {
        val original = Settings()
        assertFalse(original.hotkeysEnabled)
        assertEquals(listOf("/equipment", "/wardrobe"), original.hotkeys.map { it.command })
        assertEquals(listOf(Keys.KEY_R, Keys.KEY_X), original.hotkeys.map { it.chord.key })
        assertTrue(original.hotkeys.none { it.enabled })
        val draft = ConfigDraft(original)
        draft.values.hotkeys = listOf(rule)
        draft.values.hotkeysEnabled = true
        assertTrue(draft.changed)
        assertFalse(original.hotkeysEnabled)
        assertEquals(2, original.hotkeys.size)
        draft.apply()
        assertEquals(listOf(rule), original.hotkeys)
        assertEquals(setOf(Section.HOTKEYS), ConfigMenu.search("qol hotkey").keys)
    }

    @Test fun saveReloadAndIsolateBadEntries(@TempDir dir: Path) {
        val file = dir.resolve("settings.json")
        Files.writeString(file, """{"mapX": 80}""")
        val settings = assertNotNull(SettingsStore.read(file))
        assertEquals(HotkeyRule.presets(), settings.hotkeys)
        settings.hotkeysEnabled = true
        settings.hotkeys = listOf(rule, rule.copy(command = "/ma af"))
        SettingsStore.write(file, settings)
        Files.writeString(file, Files.readString(file).replace(""""hotkeys": [""",
            """"hotkeys": [null, {}, {"scope":"UNKNOWN"}, {"name":false},"""))
        val loaded = assertNotNull(SettingsStore.read(file))
        assertTrue(loaded.hotkeysEnabled)
        assertEquals(80, loaded.mapX)
        assertEquals(rule, loaded.hotkeys.first())
        assertFalse(loaded.hotkeys.last().enabled)
        assertEquals(2, loaded.hotkeys.size)
        loaded.hotkeys = emptyList()
        SettingsStore.write(file, loaded)
        assertTrue(assertNotNull(SettingsStore.read(file)).hotkeys.isEmpty())
    }
}
