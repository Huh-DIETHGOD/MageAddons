package mageaddons.features.dungeon

import mageaddons.utils.Utils.sendClientMessage

object PlayerTracker {
    fun onDungeonEnd() {
        sendClientMessage(Dungeon.status())
        sendClientMessage(ScoreCalculation.lines(false).joinToString(" §f· "))
        Dungeon.teammates.forEach { sendClientMessage("${it.name} ${it.dungeonClass.displayName}") }
    }
}
