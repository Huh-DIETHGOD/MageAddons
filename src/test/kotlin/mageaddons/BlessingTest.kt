package mageaddons

import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*
import mageaddons.config.*
import mageaddons.core.Blessing.*
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.blessings.BlessingEffects
import mageaddons.features.dungeon.blessings.DungeonStat
import org.junit.jupiter.api.io.TempDir

class BlessingTest {
    @AfterTest
    fun clear() = BlessingDisplay.reset()

    @Test
    fun decodeFormattedFooterIncludingUnicode() {
        val footer = "§cBlessing of Power §aXXIX  §5Blessing of Time Ⅴ\n" +
            "Blessing of Wisdom: 12  Blessing of Life\u00a0XIV  Blessing of Stone Level VII"
        assertEquals(mapOf(POWER to 29, TIME to 5, WISDOM to 12, LIFE to 14, STONE to 7),
            BlessingDisplay.parse(footer))
        assertTrue(BlessingDisplay.parse("Time 12:30 Power IIV Life 0 Wisdom 80% Stone MMM").isEmpty())
        assertTrue(BlessingDisplay.parse("PowerIX Life\n12 Stone XXXX").isEmpty())
        assertEquals(49, BlessingDisplay.parse("Blessing of Power XLIX")[POWER])
    }

    @Test
    fun existingConfigKeepsVisibilityAndPosition(@TempDir dir: Path) {
        val saved = dir.resolve("before.json")
        Settings.save(saved)
        try {
            val file = dir.resolve("settings.json")
            Files.writeString(file, """{"blessingX":63,"blessingScale":1.75,"displayLife":true,"displayPower":false}""")
            Settings.load(file)
            assertEquals(63, Config.blessingX)
            assertEquals(1.75f, Config.blessingScale)
            assertTrue(Config.displayLife)
            assertFalse(Config.displayPower)
            assertEquals(1, Config.blessingStats)
            assertEquals(Settings().powerColor, Config.powerColor)
            Config.blessingStats = 2
            Config.forbiddenBlessing = 7
            Settings.save(file)
            Settings.load(file)
            assertEquals(2, Config.blessingStats)
            assertEquals(7, Config.forbiddenBlessing)
        } finally {
            Settings.load(saved)
        }
    }

    @Test
    fun useTotalsOnceAndPreferFooter() {
        val sidebar = listOf("Power 88", "Time 5", "Blessing of Power I")
        repeat(24) { BlessingDisplay.update(sidebar, "Blessing of Power XIII  Blessing of Time V") }
        assertEquals(mapOf(POWER to 13, TIME to 5), BlessingDisplay.blessings)
        BlessingDisplay.update(sidebar, "Blessing of Power XV")
        assertEquals(mapOf(POWER to 15), BlessingDisplay.blessings)
        BlessingDisplay.update(sidebar, "")
        assertEquals(mapOf(POWER to 1), BlessingDisplay.blessings)
        repeat(11) { BlessingDisplay.update(emptyList(), "") }
        assertEquals(1, BlessingDisplay.blessings[POWER])
        BlessingDisplay.update(emptyList(), "")
        assertTrue(BlessingDisplay.blessings.isEmpty())
    }

    @Test
    fun floorSixPower() {
        val options = Settings().apply { forbiddenBlessing = 4 }
        val strength = BlessingEffects.calculate(mapOf(POWER to 9), 6, options).getValue(DungeonStat.STRENGTH)
        assertEquals(44.928, strength.flat, 1e-8)
        assertEquals(22.464, strength.percent, 1e-8)
        assertEquals(1279.66062592, strength.applyTo(1000.0), 1e-7)
    }

    @Test
    fun masterSevenPowerAndTime() {
        val options = Settings().apply { forbiddenBlessing = 10; benediction = true }
        val levels = mapOf(POWER to 29, TIME to 5)
        val strength = BlessingEffects.calculate(levels, 7, options).getValue(DungeonStat.STRENGTH)
        assertEquals(224.4, strength.flat, 1e-8)
        assertEquals(127.9905, strength.percent, 1e-8)
        assertEquals(14191.040682, strength.applyTo(6000.0), 1e-7)
        options.displayTime = false
        options.baseStrength = 6000
        val lines = BlessingDisplay.lines(options, levels, 7)
        assertTrue(lines.none { "Time" in it.label })
        assertTrue(lines.any { "14191.04" in it.value })
    }

    @Test
    fun floorAndPerkBoundaries() {
        val s = Settings().apply { paulBonus = true }
        assertEquals(1.0, BlessingEffects.multiplier(2, s))
        assertEquals(1.2, BlessingEffects.multiplier(3, s))
        s.benediction = true
        s.fakerBonus = 10
        s.forbiddenBlessing = 10
        assertEquals(1.815, BlessingEffects.multiplier(7, s), 1e-8)
    }

    @Test
    fun otherBlessingsSupportFlatAndPercentOnlyStats() {
        val result = BlessingEffects.calculate(mapOf(LIFE to 10, STONE to 8, WISDOM to 7, TIME to 5), 2, Settings())
        assertEquals(48.0, result.getValue(DungeonStat.DAMAGE).flat)
        assertEquals(28.0, result.getValue(DungeonStat.SPEED).flat)
        assertEquals(30.0, result.getValue(DungeonStat.REGEN).percent, 1e-8)
        assertEquals(43.0, result.getValue(DungeonStat.HEALTH).percent, 1e-8)
        assertEquals(52.0, result.getValue(DungeonStat.DEFENSE).flat)
        assertEquals(48.0, result.getValue(DungeonStat.INTELLIGENCE).flat)
    }

    @Test
    fun legacyMenuCoversEverySettingExactlyOnce() {
        assertEquals(Section.entries.toList(), ConfigMenu.sections.keys.toList())
        assertEquals(11, Section.entries.count { it.dungeon })
        val keys = ConfigMenu.all.map { it.key.name }
        val saved = Settings::class.java.declaredFields.filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) }
        assertEquals(saved.map { it.name }.sorted(), keys.sorted())
        assertEquals(setOf(Section.BLESSING), ConfigMenu.search("power color").keys)
        assertTrue(ConfigMenu.search("not-a-setting").isEmpty())
        val settings = Settings()
        val draft = ConfigDraft(settings)
        draft.values.displayLife = true
        assertFalse(settings.displayLife)
        assertTrue(draft.changed)
        draft.apply()
        assertTrue(settings.displayLife)
    }
}
