package mageaddons.features.dungeon

import mageaddons.utils.Utils.sendClientMessage

object BloodCamp {
    private var finished = false

    fun onChatMessage(text: String) {
        if (finished || !text.startsWith("[BOSS] The Watcher:")) return
        if (text.contains("You have proven yourself") || text.contains("0 remain")) {
            finished = true
            sendClientMessage("§aBlood room cleared!")
        } else if (text.contains("remain") || text.contains("has spawned")) {
            sendClientMessage("§c" + text.substringAfter(": "))
        }
    }

    fun reset() { finished = false }
}
