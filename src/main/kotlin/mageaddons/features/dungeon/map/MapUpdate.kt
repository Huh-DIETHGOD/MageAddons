package mageaddons.features.dungeon.map

import mageaddons.core.DungeonClass
import mageaddons.core.DungeonPlayer
import mageaddons.core.RoomData
import mageaddons.core.map.*
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.MimicDetector
import mageaddons.mc
import mageaddons.utils.Location
import mageaddons.utils.MapLayout
import net.minecraft.core.component.DataComponents
import net.minecraft.world.level.saveddata.maps.MapId

object MapUpdate {
    private val recent = linkedSetOf<MapId>()
    private var current: MapId? = null
    private var previous: ByteArray? = null
    private val bridges = BooleanArray(121)
    internal var layout: MapLayout? = null
        private set
    val hasMap get() = current != null
    fun connects(x: Int, z: Int) = bridges[z * 11 + x]

    // Updates can arrive before the floor appears, or while the player has no map item.
    // Keep only IDs. The current ClientLevel owns and patches the actual pixels.
    @JvmStatic
    fun remember(id: MapId) {
        recent.remove(id)
        recent.add(id)
        if (recent.size > 8) recent.remove(recent.first())
    }

    fun reset(keepIncoming: Boolean = false) {
        if (!keepIncoming) recent.clear()
        bridges.fill(false)
        layout = null
        current = null
        previous = null
    }

    // Newly identified tiles need their checkmarks even when the map packet is unchanged.
    internal fun invalidatePixels() { previous = null }

    fun updateRooms() {
        val level = mc.level ?: return
        val inventory = mc.player?.inventory ?: return
        val ids = recent.reversed().toMutableSet()
        // The Magical Map normally occupies the SkyBlock Menu slot. Other maps can
        // be present, so the entrance check is required for every candidate.
        inventory.getItem(8).get(DataComponents.MAP_ID)?.let(ids::add)
        for (slot in 0 until inventory.containerSize) {
            inventory.getItem(slot).get(DataComponents.MAP_ID)?.let(ids::add)
        }
        current?.let(ids::add)
        for (id in ids) {
            val colors = level.getMapData(id)?.colors ?: continue
            if (id == current && colors.contentEquals(previous)) return
            val grid = MapLayout.detect(colors, Location.dungeonFloor) ?: continue
            current = id
            previous = colors.copyOf()
            applyMap(colors, grid)
            return
        }
    }

    fun applyMap(colors: ByteArray, map: MapLayout) {
        layout = map
        bridges.fill(false)
        for (index in Dungeon.tiles.indices) {
            val x = index % 11
            val z = index / 11
            if (x % 2 == 1 && z % 2 == 1) continue
            if (x >= map.columns * 2 - 1 || z >= map.rows * 2 - 1) {
                Dungeon.tiles[index] = Unknown(x, z)
                continue
            }
            val center = map.sample(colors, x, z)
            if (center == 0) continue
            val edge = map.sample(colors, x, z, edge = true)
            val old = Dungeon.tiles[index]
            if (x % 2 != 0 || z % 2 != 0) {
                // A full-width strip joins two sections of one room. A door fills
                // only the middle pixels. Keep the distinction after later chunk scans.
                if (edge != 0) {
                    bridges[index] = true
                    if (old is Door) Dungeon.tiles[index] = Unknown(x, z)
                    continue
                }
                val type = DoorType.fromMapColor(center) ?: continue
                val door = if (old is Door && (type == DoorType.NORMAL || old.type == type)) old else Door(x, z, type)
                if (door.type == DoorType.WITHER && center != 85) door.opened = center != 119
                door.state = if (center == 85) RoomState.UNOPENED else RoomState.DISCOVERED
                Dungeon.tiles[index] = door
                continue
            }
            val type = if (old is Room && old.data.identified) old.data.type
                else RoomType.fromMapColor(edge) ?: (old as? Room)?.data?.type ?: continue
            val room = if (old is Room && old.data.identified) old else Room(x, z, RoomData("Unknown", type))
            room.state = when {
                center == 18 && type == RoomType.PUZZLE -> RoomState.FAILED
                center == 30 && type != RoomType.ENTRANCE -> RoomState.GREEN
                center == 34 -> RoomState.CLEARED
                center == 85 || center == 119 -> RoomState.UNOPENED
                else -> RoomState.DISCOVERED
            }
            Dungeon.tiles[index] = room
        }
        groupRooms()
    }

    fun groupRooms() {
        val tiles = Dungeon.tiles
        val visited = BooleanArray(tiles.size)
        val queue = ArrayDeque<Int>()
        val groups = mutableListOf<UniqueRoom>()
        for (start in tiles.indices) {
            if (visited[start] || tiles[start] !is Room) continue
            val parts = mutableListOf<Room>()
            queue.add(start)
            visited[start] = true
            while (queue.isNotEmpty()) {
                val index = queue.removeFirst()
                val room = tiles[index] as Room
                parts.add(room)
                fun visit(step: Int) {
                    val next = index + 2 * step
                    if (visited[next]) return
                    val adjacent = tiles[next] as? Room ?: return
                    val gap = index + step
                    if (tiles[gap] is Door) return
                    // A blank map patch doesn't invalidate a roof connection. Never join two
                    // distinct identified rooms just because their map colors happen to agree.
                    if (room.data.identified && adjacent.data.identified) {
                        if (room.data.name != adjacent.data.name) return
                    } else {
                        if (!bridges[gap] && !DungeonScan.isBridge(gap)) return
                        if (room.data.type != adjacent.data.type) return
                    }
                    visited[next] = true
                    queue.add(next)
                }
                if (room.x >= 2) visit(-1)
                if (room.x <= 8) visit(1)
                if (room.z >= 2) visit(-11)
                if (room.z <= 8) visit(11)
            }
            val group = UniqueRoom(parts.firstOrNull { it.data.identified } ?: parts.first())
            parts.forEach(group::addTile)
            groups.add(group)
        }
        Dungeon.rooms = groups
        Dungeon.rooms.forEach { it.hasMimic = it.name == MimicDetector.roomName }
    }

    fun updatePlayers(tab: List<String>) {
        val level = mc.level ?: return
        Dungeon.teammates = level.players().mapNotNull { player ->
            if (player == mc.player) return@mapNotNull null
            val name = player.scoreboardName
            val entry = tab.firstOrNull { it.contains(name, true) } ?: return@mapNotNull null
            val role = DungeonClass.entries.firstOrNull {
                it != DungeonClass.EMPTY && entry.contains(it.displayName, true)
            } ?: DungeonClass.EMPTY
            DungeonPlayer(name, role, player.x, player.z)
        }
    }
}
