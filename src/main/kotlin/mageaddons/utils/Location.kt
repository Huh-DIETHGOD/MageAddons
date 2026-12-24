package mageaddons.utils

import mageaddons.core.Floor
import mageaddons.utils.Utils.clean

/** A fallback is only permission to look for a dungeon map. It is never an active floor. */
internal data class DungeonEvidence(val floor: Floor?, val reason: String, val mapOnly: Boolean = false)

object Location {
    private val catacombs = Regex(
        """(?i)^(?:(?:Dungeon|Area)\s*:\s*)?[^\p{L}\d]*(?:the\s+)?catacombs\s*\(\s*(E|[FM][1-7])\s*\)[^\p{L}\d]*$"""
    )
    private val outside = Regex(
        """(?i)\b(?:queue(?:d)?|queuing|dungeon hub|party finder)\b|^Area\s*:\s*(?!(?:The )?Catacombs\b|Dungeons?\b)\S"""
    )
    private val context = Regex("""(?i)^(?:Dungeon\s*:|Area\s*:\s*(?:Dungeons?|(?:The )?Catacombs)\b)""")
    private val cleared = Regex("""(?i)^Cleared\s*:\s*\d{1,3}(?:\.\d+)?%""")
    private val elapsed = Regex("""(?i)^Time Elapsed\s*:\s*\d""")
    private val brandName = Regex("""(?i)\bhypixel\b""")
    private val invisible = Regex("""[\p{Cf}\p{Co}\uFE00-\uFE0F]""")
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

    fun detect(server: String?, sidebar: Sidebar, tab: List<String>): Floor? =
        inspect(server, sidebar, tab).floor

    internal fun inspect(server: String?, sidebar: Sidebar, tab: List<String>, brand: String? = null): DungeonEvidence {
        val official = isHypixel(server)
        if (!official && server.isNullOrBlank()) return DungeonEvidence(null, "No multiplayer server")
        var floor: Floor? = null
        var dungeonHeader = false
        var area = false
        var progress = false
        var time = false
        for (raw in sidebar.lines + tab) {
            val line = raw.clean().replace(invisible, "").trim()
            if (outside.containsMatchIn(line)) return DungeonEvidence(null, "Queue, hub or other area")
            if (line.startsWith("Dungeon:", true)) dungeonHeader = true
            if (context.containsMatchIn(line)) area = true
            if (cleared.containsMatchIn(line)) progress = true
            if (elapsed.containsMatchIn(line)) time = true
            val code = catacombs.matchEntire(line)?.groupValues?.get(1) ?: continue
            val candidate = Floor.entries.firstOrNull { it.displayName.equals(code, true) } ?: continue
            if (floor != null && floor != candidate) return DungeonEvidence(null, "Conflicting floor labels")
            floor = candidate
        }
        if (!sidebar.skyBlock && !dungeonHeader && !(progress && time))
            return DungeonEvidence(null, "No SkyBlock sidebar or dungeon header")
        if (official && floor != null) return DungeonEvidence(floor, floor.displayName)
        // No menu input, hotkey, terrain change or other dungeon feature may rely on
        // map pixels or an unverified proxy. Require corroboration before showing even the map.
        val run = progress && (area || time || floor != null)
        val proxy = floor != null && sidebar.skyBlock && brandName.containsMatchIn(brand.orEmpty())
        return DungeonEvidence(null, if (official) "No floor label" else "Unverified server address", run || proxy)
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
