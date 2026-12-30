package mageaddons.features.dungeon

import mageaddons.utils.Utils.sendClientMessage

object BloodCamp {
    private var finished = false
    private val zeroRemaining = Regex("""(?i)\b0\s+remain(?:s|ing)?\b""")

    internal fun isClear(text: String) = text.startsWith("[BOSS] The Watcher:") &&
        (text.contains("You have proven yourself") || zeroRemaining.containsMatchIn(text))

    fun onChatMessage(text: String) {
        if (finished || !text.startsWith("[BOSS] The Watcher:")) return
        if (isClear(text)) {
            finished = true
            sendClientMessage("§aBlood room cleared!")
        } else if (text.contains("remain") || text.contains("has spawned")) {
            sendClientMessage("§c" + text.substringAfter(": "))
        }
    }

    fun reset() { finished = false }
}
