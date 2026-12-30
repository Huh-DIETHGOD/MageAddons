package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.core.DungeonPlayer
import mageaddons.core.Floor
import mageaddons.core.map.*
import mageaddons.features.combat.RagAxe
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.dragons.WitherDragonManager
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
    internal var liveFloor: Floor? = null
        private set
    internal var liveTab = emptyList<String>()
        private set
    private var evidence = DungeonEvidence(null, "Waiting for scoreboard")
    private var fallback = false
    val mapOnly get() = fallback && MapUpdate.hasMap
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
        evidence = Location.inspect(mc.currentServer?.ip, sidebar, tab, mc.connection?.serverBrand())
        val detected = evidence.floor
        val lines = sidebar.lines + tab
        DungeonRecords.observe(detected, lines)
        // Only the map and statistics tolerate a briefly missing floor. Inventory tools and terrain
        // follow live evidence even while the HUD is showing its F7 demo or the previous floor.
        liveFloor = detected
        liveTab = if (detected == null) emptyList() else tab
        DungeonBlockVisuals.observe(detected)
        ChatSubtitles.observe(detected)
        val floor = if (Config.forceSkyblock) Floor.F7 else detected
        if (detected != Floor.M7) WitherDragonManager.reset()
        if (floor == null && Location.inDungeons && ++missed < 4) return
        missed = 0
        val mapFallback = floor == null && evidence.mapOnly
        if (floor != Location.currentDungeon || fallback != mapFallback) {
            // Preserve early map updates on entry. Never reuse a previous run after leaving.
            resetRun(keepIncoming = mapFallback || !Location.inDungeons && floor != null)
            fallback = mapFallback
            Location.enter(floor)
        }
        if (fallback) {
            MapUpdate.updateRooms()
            if (MapUpdate.hasMap) {
                DungeonScan.scan()
                MapUpdate.updatePlayers(tab)
            }
            return
        }
        if (!Location.inDungeons) return
        if (detected == Floor.M7) WitherDragonManager.update()
        MapUpdate.updateRooms()
        DungeonScan.scan()
        if (updates++ % 4 == 0 && Location.dungeonFloor >= 6 && !MimicDetector.killed && !Location.inBoss)
            MimicDetector.scan()
        MapUpdate.updatePlayers(tab)
        RunInformation.update(lines)
        BlessingDisplay.update(lines, TabList.footer())
        ScoreCalculation.update()
    }

    fun onTick() {
        if (Config.witherDoorESP == 0 && !Config.dragonBox && !Config.dragonZones) return
        mc.collectPerTickGizmos().use {
            if (Location.inBoss) WitherDragonManager.draw() else WitherDoorESP.draw()
        }
    }

    fun onMessage(raw: String) {
        val text = raw.clean()
        DungeonRecords.onMessage(text)
        if (!Location.inDungeons) return
        if (text.startsWith("Party >")) { onPartyMessage(text); return }
        Location.onChat(text)
        if (Config.bloodCampHelper) BloodCamp.onChatMessage(text)
        if (Config.ragAxe) RagAxe.onChatMessage(text)
        if (keyGain.containsMatchIn(text)) keys++
        if (keyUsed.containsMatchIn(text)) keys = (keys - 1).coerceAtLeast(0)
        if (text.contains("Here, I found this map") || text.contains("Dungeon starts in 1 second")) {
            startTime = System.currentTimeMillis()
        }
        if (text.contains("/showextrastats") || DungeonRun.isExtraStats(text)) {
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

    fun mapStatus(): String {
        val detection = when {
            Config.forceSkyblock -> "F7 demo"
            mapOnly -> "Map only · ${evidence.reason}"
            else -> evidence.reason
        }
        val state = when {
            !Config.mapEnabled -> "Disabled in General"
            mc.gui.hud.isHidden -> "HUD hidden (F1)"
            Config.mapHideInBoss && Location.inBoss -> "Hidden in boss"
            MapUpdate.hasMap -> "Server map · ${rooms.size} rooms"
            rooms.isNotEmpty() -> "Chunk scan · ${rooms.size} rooms"
            Location.inDungeons || fallback -> "Waiting for dungeon map"
            else -> "Inactive"
        }
        val scan = when {
            liveFloor == null && !mapOnly -> ""
            Location.inBoss -> " · Scan paused in boss"
            !Config.autoScan -> " · Automatic scan off"
            else -> " · ${DungeonScan.coverage()}"
        }
        return "Map · $detection · $state$scan"
    }

    fun status(): String {
        val floor = Location.currentDungeon?.displayName ?: return "Not in The Catacombs"
        if (liveFloor == Floor.M7 && Config.dragonHelper && Location.inBoss) {
            val colors = WitherDragonManager.trackedColors()
            if (colors.isNotEmpty()) return "M7 · Dragons · " + colors.joinToString()
        }
        val known = rooms.filter { it.room.data.identified }
        val puzzles = known.filter { it.type == RoomType.PUZZLE }.joinToString { it.name }
        val doors = tiles.filterIsInstance<Door>().count { it.type == DoorType.WITHER }
        return "$floor · ${known.size}/${rooms.size} rooms identified · $doors wither doors · " +
            "${known.sumOf { it.room.data.secrets }} known secrets · ${known.sumOf { it.room.data.crypts }} crypts" +
            if (puzzles.isBlank()) "" else " · $puzzles"
    }

    fun reset() {
        evidence = DungeonEvidence(null, "Waiting for scoreboard")
        fallback = false
        liveFloor = null
        liveTab = emptyList()
        resetRun()
    }

    private fun resetRun(keepIncoming: Boolean = false) {
        tiles.indices.forEach { tiles[it] = Unknown(it % 11, it / 11) }
        rooms = emptyList()
        teammates = emptyList()
        startTime = 0L
        ended = false
        keys = 0
        updates = 0
        missed = 0
        MapUpdate.reset(keepIncoming)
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
