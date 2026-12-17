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
import mageaddons.utils.MapUtils

object MapUpdate {
    private var layout: MapLayout? = null
    private var previous: ByteArray? = null

    fun reset() {
        layout = null
        previous = null
    }

    fun updateRooms() {
        val colors = MapUtils.colors() ?: return
        if (colors.contentEquals(previous)) return
        previous = colors.copyOf() // MapItemSavedData mutates its existing array in place.
        val map = layout ?: MapLayout.detect(colors, Location.dungeonFloor)?.also { layout = it } ?: return
        applyMap(colors, map)
    }

    fun applyMap(colors: ByteArray, map: MapLayout) {
        for (index in Dungeon.tiles.indices) {
            val x = index % 11
            val z = index / 11
            if (x % 2 == 1 && z % 2 == 1) continue
            val center = map.sample(colors, x, z)
            if (center == 0) continue
            val edge = map.sample(colors, x, z, edge = true)
            val old = Dungeon.tiles[index]
            if (x % 2 != 0 || z % 2 != 0) {
                if (edge != 0) continue
                val type = DoorType.fromMapColor(center) ?: continue
                if (old is Door && old.type == DoorType.WITHER) {
                    old.opened = center != 119 && center != 85
                } else {
                    Dungeon.tiles[index] = Door(x, z, type).also {
                        it.state = if (center == 85) RoomState.UNOPENED else RoomState.DISCOVERED
                    }
                }
                continue
            }
            val type = RoomType.fromMapColor(edge) ?: (old as? Room)?.data?.type ?: continue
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
        val groups = linkedMapOf<String, UniqueRoom>()
        for (tile in Dungeon.tiles.filterIsInstance<Room>()) {
            val key = if (tile.data.identified) tile.data.name else "@${tile.x},${tile.z}"
            groups.getOrPut(key) { UniqueRoom(tile) }.addTile(tile)
        }
        Dungeon.rooms = groups.values.toList()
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
