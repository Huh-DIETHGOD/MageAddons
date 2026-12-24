package mageaddons.utils

import mageaddons.mc
import mageaddons.utils.Utils.clean
import net.minecraft.world.scores.DisplaySlot

data class Sidebar(val skyBlock: Boolean = false, val lines: List<String> = emptyList())

object Scoreboard {
    private val invisible = Regex("""[\p{Cf}\p{Co}\uFE00-\uFE0F]""")

    // A team can split a word across prefix and suffix. Its score holder is often a unique
    // icon used only as a row key. Retain explicit display names and actual textual owners.
    internal fun line(prefix: String, owner: String, suffix: String, display: String?): String {
        val key = (display ?: owner).clean()
        val spacer = (prefix.isNotEmpty() || suffix.isNotEmpty()) &&
            (key.isEmpty() || key.all { !it.isLetterOrDigit() } && key.any { it.code > 127 })
        val middle = if (spacer) "" else display ?: owner
        return (prefix + middle + suffix).clean().replace(invisible, "").trim()
    }

    fun read(): Sidebar {
        val board = mc.level?.scoreboard ?: return Sidebar()
        // Mirror the vanilla HUD, which prefers a sidebar assigned to the player's team color.
        val slot = mc.player?.scoreboardName?.let(board::getPlayersTeam)?.color?.orElse(null)?.displaySlot()
        val objective = slot?.let(board::getDisplayObjective) ?: board.getDisplayObjective(DisplaySlot.SIDEBAR)
            ?: return Sidebar()
        val lines = board.listPlayerScores(objective).asSequence().filterNot { it.isHidden }
            .sortedByDescending { it.value() }.take(15).map {
                val team = board.getPlayersTeam(it.owner())
                line(team?.playerPrefix?.string.orEmpty(), it.owner(), team?.playerSuffix?.string.orEmpty(), it.display()?.string)
            }.toList()
        return Sidebar(objective.name.equals("SBScoreboard", true) ||
            objective.displayName.string.clean().replace(invisible, "").contains("SKYBLOCK", true), lines)
    }
}
