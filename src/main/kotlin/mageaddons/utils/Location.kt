package mageaddons.utils

import mageaddons.core.Floor

object Location {
    private val catacombs = Regex(
        """(?i)^(?:(?:Dungeon|Area)\s*:\s*)?[^\p{L}\d]*(?:the\s+)?catacombs\s*\(\s*(E|[FM][1-7])\s*\)\s*$"""
    )
    private val outside = Regex(
        """(?i)\b(?:queue(?:d)?|queuing|dungeon hub)\b|^Area\s*:\s*(?!(?:The )?Catacombs\b|Dungeon\b)\S"""
    )
    private val boss = Regex("""^\[BOSS] (?:Bonzo|Scarf|The Professor|Thorn|Livid|Sadan|Maxor|Storm|Goldor|Necron|Wither King|The Wither King):""")

    var currentDungeon: Floor? = null
        private set
    val inDungeons get() = currentDungeon != null
    val dungeonFloor get() = currentDungeon?.displayName?.last()?.digitToIntOrNull() ?: if (inDungeons) 0 else -1
    val masterMode get() = currentDungeon?.displayName?.startsWith("M") == true
    var inBoss = false
        private set

    fun isHypixel(server: String?): Boolean {
        val host = server?.substringBefore(':')?.trimEnd('.')?.lowercase() ?: return false
        return host == "hypixel.net" || host.endsWith(".hypixel.net")
    }

    fun detect(server: String?, sidebar: Sidebar, tab: List<String>): Floor? {
        if (!isHypixel(server)) return null
        if (!sidebar.skyBlock && tab.none { it.startsWith("Dungeon:", true) }) return null
        // The queue heading and its selected floor can be separate rows. Never infer
        // the active floor from party finder, a previous run or conflicting widgets.
        var floor: Floor? = null
        for (line in sidebar.lines + tab) {
            if (outside.containsMatchIn(line)) return null
            val code = catacombs.matchEntire(line)?.groupValues?.get(1) ?: continue
            val candidate = Floor.entries.firstOrNull { it.displayName.equals(code, true) } ?: continue
            if (floor != null && floor != candidate) return null
            floor = candidate
        }
        return floor
    }

    fun enter(floor: Floor?) {
        currentDungeon = floor
        inBoss = false
    }

    fun onChat(message: String) {
        if (inDungeons && boss.containsMatchIn(message)) inBoss = true
    }

    fun reset() = enter(null)
}
