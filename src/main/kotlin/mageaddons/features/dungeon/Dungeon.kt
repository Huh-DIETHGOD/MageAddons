package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.core.DungeonPlayer
import mageaddons.core.Floor
import mageaddons.core.map.*
import mageaddons.features.combat.RagAxe
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.map.DungeonScan
import mageaddons.features.dungeon.map.MapUpdate
import mageaddons.features.dungeon.subtitles.ChatSubtitles
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals
import mageaddons.mc
import mageaddons.utils.*
import mageaddons.utils.Utils.clean

object Dungeon {
    val tiles = Array<Tile>(121) { Unknown(it % 11, it / 11) }
    var rooms = emptyList<UniqueRoom>()
    var teammates = emptyList<DungeonPlayer>()
    var keys = 0
        private set
    var startTime = 0L
        private set
    private var ended = false
    private var updates = 0
    private var missed = 0
    private val keyGain = Regex("""(?i)(?:has obtained (?:a )?(?:wither|blood) key|(?:wither|blood) key was picked up)""")
    private val keyUsed = Regex("""(?i)(?:blood door has been opened|opened a wither door)""")

    fun update() {
        val sidebar = Scoreboard.read()
        val tab = TabList.entries()
        val detected = Location.detect(mc.currentServer?.ip, sidebar, tab)
        // Only the map and statistics tolerate a briefly missing floor. Subtitles and terrain
        // follow live evidence even while the HUD is showing its F7 demo or the previous floor.
        DungeonBlockVisuals.observe(detected)
        ChatSubtitles.observe(detected)
        val floor = if (Config.forceSkyblock) Floor.F7 else detected
        if (floor == null && Location.inDungeons && ++missed < 4) return
        missed = 0
        if (floor != Location.currentDungeon) {
            reset()
            Location.enter(floor)
        }
        if (!Location.inDungeons) return
        if (updates++ % 4 == 0) {
            if (Config.autoScan && !Location.inBoss) DungeonScan.scan()
            if (Location.dungeonFloor >= 6 && !MimicDetector.killed && !Location.inBoss) MimicDetector.scan()
            if (Config.dragonHelper) WitherDragonManager.update()
        }
        MapUpdate.updateRooms()
        MapUpdate.updatePlayers(tab)
        val lines = sidebar.lines + tab
        RunInformation.update(lines)
        BlessingDisplay.update(lines, TabList.footer())
        ScoreCalculation.update()
    }

    fun onTick() {
        if (Config.witherDoorESP == 0 && !Config.dragonBox) return
        mc.collectPerTickGizmos().use {
            if (Location.inBoss) WitherDragonManager.draw() else WitherDoorESP.draw()
        }
    }

    fun onMessage(raw: String) {
        if (!Location.inDungeons) return
        val text = raw.clean()
        if (text.startsWith("Party >")) { onPartyMessage(text); return }
        Location.onChat(text)
        if (Config.bloodCampHelper) BloodCamp.onChatMessage(text)
        if (Config.ragAxe) RagAxe.onChatMessage(text)
        if (keyGain.containsMatchIn(text)) keys++
        if (keyUsed.containsMatchIn(text)) keys = (keys - 1).coerceAtLeast(0)
        if (text.contains("Here, I found this map") || text.contains("Dungeon starts in 1 second")) {
            startTime = System.currentTimeMillis()
        }
        if (text.contains("/showextrastats") || text.startsWith("EXTRA STATS")) {
            if (!ended && Config.teamInfo) PlayerTracker.onDungeonEnd()
            ended = true
        }
        if (text.startsWith("Mimic") || text.startsWith("The Mimic")) MimicDetector.onMessage(text)
    }

    fun onPartyMessage(raw: String) {
        if (!Location.inDungeons) return
        val message = raw.clean()
        if (message.startsWith("Party >")) MimicDetector.onMessage(message.substringAfter(": "))
    }

    fun status(): String {
        val floor = Location.currentDungeon?.displayName ?: return "Not in The Catacombs"
        val known = rooms.filter { it.room.data.identified }
        val puzzles = known.filter { it.type == RoomType.PUZZLE }.joinToString { it.name }
        val doors = tiles.filterIsInstance<Door>().count { it.type == DoorType.WITHER }
        return "$floor · ${known.size}/${rooms.size} rooms identified · $doors wither doors · " +
            "${known.sumOf { it.room.data.secrets }} known secrets · ${known.sumOf { it.room.data.crypts }} crypts" +
            if (puzzles.isBlank()) "" else " · $puzzles"
    }

    fun reset() {
        tiles.indices.forEach { tiles[it] = Unknown(it % 11, it / 11) }
        rooms = emptyList()
        teammates = emptyList()
        startTime = 0L
        ended = false
        keys = 0
        updates = 0
        missed = 0
        MapUpdate.reset()
        DungeonScan.reset()
        RunInformation.reset()
        ScoreCalculation.reset()
        BlessingDisplay.reset()
        MimicDetector.reset()
        WitherDragonManager.reset()
        BloodCamp.reset()
        RagAxe.reset()
    }
}
