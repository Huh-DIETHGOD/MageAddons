package mageaddons.utils

import mageaddons.mc
import mageaddons.utils.Utils.clean
import net.minecraft.world.scores.DisplaySlot
import net.minecraft.world.scores.PlayerTeam

data class Sidebar(val skyBlock: Boolean = false, val lines: List<String> = emptyList())

object Scoreboard {
    fun read(): Sidebar {
        val board = mc.level?.scoreboard ?: return Sidebar()
        val objective = board.getDisplayObjective(DisplaySlot.SIDEBAR) ?: return Sidebar()
        val lines = board.listPlayerScores(objective).asSequence().filterNot { it.isHidden }
            .sortedByDescending { it.value() }.take(15).map {
                val team = board.getPlayersTeam(it.owner())
                PlayerTeam.formatNameForTeam(team, it.ownerName()).string.clean()
            }.toList()
        return Sidebar(objective.name == "SBScoreboard" ||
            objective.displayName.string.clean().contains("SKYBLOCK", true), lines)
    }
}
