package mageaddons.features.dungeon

import mageaddons.config.Settings
import mageaddons.utils.impl.Blessing
import mageaddons.utils.impl.Blessing.*

enum class DungeonStat(val label: String) {
    STRENGTH("Strength"), CRIT("Crit damage"), HEALTH("Health"), REGEN("Health regen"),
    DEFENSE("Defense"), DAMAGE("Damage"), INTELLIGENCE("Intelligence"), SPEED("Speed")
}

data class StatBonus(val flat: Double = 0.0, val factor: Double = 1.0) {
    val percent get() = (factor - 1) * 100
    fun applyTo(base: Double) = (base + flat) * factor
}

object BlessingEffects {
    // F3 and above, including the equivalent Master Mode floors. Benediction is
    // independent of Paul's separate dungeon score perk.
    fun multiplier(floor: Int, settings: Settings): Double =
        (if (floor >= 3) 1.2 else 1.0) * (if (settings.benediction) 1.25 else 1.0) *
            (1 + settings.forbiddenBlessing.coerceIn(0, 10) / 100.0) *
            (1 + settings.fakerBonus.coerceIn(0, 10) / 100.0)

    /** Combine the flat buffs first. Percent buffs from different blessings multiply. */
    fun calculate(levels: Map<Blessing, Int>, floor: Int, settings: Settings): Map<DungeonStat, StatBonus> {
        val effect = multiplier(floor, settings)
        val result = linkedMapOf<DungeonStat, StatBonus>()
        fun add(stat: DungeonStat, source: Blessing, flat: Int, percent: Int) {
            val count = levels[source]?.takeIf { it > 0 } ?: return
            val units = count * effect
            val old = result[stat] ?: StatBonus()
            result[stat] = StatBonus(old.flat + units * flat, old.factor * (1 + percent * units / 100))
        }
        add(DungeonStat.STRENGTH, POWER, 4, 2)
        add(DungeonStat.CRIT, POWER, 4, 2)
        add(DungeonStat.STRENGTH, TIME, 4, 2)
        add(DungeonStat.HEALTH, TIME, 4, 2)
        add(DungeonStat.DEFENSE, TIME, 4, 2)
        add(DungeonStat.INTELLIGENCE, TIME, 4, 2)
        add(DungeonStat.DEFENSE, STONE, 4, 2)
        add(DungeonStat.DAMAGE, STONE, 6, 0)
        add(DungeonStat.HEALTH, LIFE, 0, 3)
        add(DungeonStat.REGEN, LIFE, 0, 3)
        add(DungeonStat.INTELLIGENCE, WISDOM, 4, 2)
        add(DungeonStat.SPEED, WISDOM, 4, 0)
        return result
    }
}
