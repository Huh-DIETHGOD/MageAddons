package mageaddons.features.combat

import mageaddons.config.Config
import mageaddons.utils.Utils.sendClientMessage

object RagAxe {
    private val pattern = Regex("""(?i)(\w+) used (?:a )?Ragnarok Axe! (?:Gained )?(\d+) (?:❁ )?strength""")
    private val cooldowns = mutableMapOf<String, Long>()

    fun onChatMessage(text: String) {
        val (player, strength) = pattern.find(text)?.destructured ?: return
        cooldowns[player] = System.currentTimeMillis() + 10_000
        if (Config.ragAxeAnnouncer) sendClientMessage("§6$player §f+§c$strength ❁ Strength")
    }

    fun active(): List<String> {
        val now = System.currentTimeMillis()
        cooldowns.values.removeIf { it <= now }
        return cooldowns.map { (name, end) -> "§6$name §f${(end - now + 999) / 1000}s" }
    }

    fun reset() = cooldowns.clear()
}
