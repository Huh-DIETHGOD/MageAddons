package mageaddons.features.dungeon.map

import mageaddons.config.Config
import mageaddons.core.RoomData
import mageaddons.core.map.*
import mageaddons.features.dungeon.Dungeon
import mageaddons.mc
import mageaddons.utils.Location
import mageaddons.utils.MapLayout
import mageaddons.utils.MapUtils
import mageaddons.utils.RoomDataLoader
import mageaddons.utils.Utils.sendClientMessage
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.InfestedBlock
import net.minecraft.world.level.chunk.LevelChunk

/** One room center or passage per chunk, starting at (-185, -185). No chunk tickets or requests. */
object DungeonScan {
    private enum class Result { PENDING, EMPTY, UNKNOWN, MATCHED, DOOR, BRIDGE }
    private val results = Array(121) { Result.PENDING }
    private val dirty = BooleanArray(121)
    private var pass = 0
    private var lastLayout: MapLayout? = null
    private var summaryShown = false
    private val grid get() = MapUpdate.layout ?: MapLayout.forFloor(Location.dungeonFloor)
    private val eligible get() = (Dungeon.liveFloor != null || Dungeon.mapOnly) && !Location.inBoss

    fun register() {
        ClientChunkEvents.CHUNK_LOAD.register { level, chunk ->
            if (level !== mc.level) return@register
            val x = chunk.pos.x - (MapUtils.ORIGIN shr 4)
            val z = chunk.pos.z - (MapUtils.ORIGIN shr 4)
            if (x in 0..10 && z in 0..10) dirty[z * 11 + x] = true
        }
    }

    fun reset() {
        results.fill(Result.PENDING)
        dirty.fill(false)
        pass = 0
        lastLayout = null
        summaryShown = false
    }

    internal fun isBridge(index: Int) = results[index] == Result.BRIDGE

    fun scan(manual: Boolean = false) {
        if (!eligible) {
            if (manual) sendClientMessage("§eEnter The Catacombs before scanning. Scanning pauses in boss.")
            return
        }
        if (!manual && !Config.autoScan) return
        val source = mc.level?.chunkSource ?: return
        // The first pass includes chunks delivered before the sidebar. Subsequent passes process
        // arrivals every five ticks and retry incomplete columns and door changes once a second.
        val layout = grid
        if (layout != lastLayout) {
            lastLayout = layout
            pass = 0
            summaryShown = false
            for (i in results.indices) {
                if (i % 11 >= layout.columns * 2 - 1 || i / 11 >= layout.rows * 2 - 1)
                    results[i] = Result.PENDING
            }
        }
        val retry = pass++ % 4 == 0
        var changed = false
        for (z in 0..2 * (layout.rows - 1)) for (x in 0..2 * (layout.columns - 1)) {
            if (x % 2 == 1 && z % 2 == 1) continue
            val index = z * 11 + x
            val last = results[index]
            if (!manual && !dirty[index] && (!retry || last == Result.MATCHED)) continue
            val chunk = source.getChunkNow(MapUtils.world(x) shr 4, MapUtils.world(z) shr 4) ?: continue
            dirty[index] = false
            val old = Dungeon.tiles[index]
            val result = if (x % 2 == 0 && z % 2 == 0) readRoom(chunk, index) else readPassage(chunk, index)
            // A transient empty column during a resend must not erase an earlier positive match.
            if (result == Result.EMPTY && last != Result.PENDING) continue
            results[index] = result
            if (last != result || old !== Dungeon.tiles[index]) changed = true
        }
        if (changed) {
            MapUpdate.groupRooms()
            MapUpdate.invalidatePixels()
        }
        if (!manual && (summaryShown || !changed || !Config.scanChatInfo)) return
        val progress = coverage()
        if (manual || progress.complete) {
            if (progress.complete) summaryShown = true
            sendClientMessage(progress.toString())
            if (Dungeon.liveFloor != null) sendClientMessage(Dungeon.status())
        }
    }

    private fun readRoom(chunk: LevelChunk, index: Int): Result {
        val x = index % 11
        val z = index / 11
        val cursor = BlockPos.MutableBlockPos(MapUtils.world(x), 0, MapUtils.world(z))
        val column = RoomFingerprint.column { y ->
            RoomFingerprint.sample(chunk.getBlockState(cursor.setY(y)))
        }
        val data = RoomDataLoader.identify(column.modern, column.numeric)
        val previous = Dungeon.tiles[index]
        if (data != null) {
            if (previous !is Room || previous.data != data) {
                Dungeon.tiles[index] = Room(x, z, data).also { it.state = previous.state }
            }
            return Result.MATCHED
        }
        if (previous is Room && previous.data.identified) return Result.MATCHED
        if (column.roof < 69) return Result.EMPTY
        if (previous is Unknown) Dungeon.tiles[index] = Room(x, z, RoomData("Unknown", RoomType.NORMAL))
        return Result.UNKNOWN
    }

    private fun readPassage(chunk: LevelChunk, index: Int): Result {
        val x = index % 11
        val z = index / 11
        val cursor = BlockPos.MutableBlockPos(MapUtils.world(x), 69, MapUtils.world(z))
        val marker = chunk.getBlockState(cursor)
        val old = Dungeon.tiles[index] as? Door
        if (old?.type == DoorType.WITHER && marker.isAir) old.opened = true
        val roof = (140 downTo 69).firstOrNull {
            val state = chunk.getBlockState(cursor.setY(it))
            !state.isAir && state.block != Blocks.GOLD_BLOCK
        } ?: return Result.EMPTY
        if (MapUpdate.connects(x, z)) return Result.BRIDGE
        // Legacy height values 74 and 82 refer to the first air block above the door.
        val type = when {
            marker.block == Blocks.COAL_BLOCK -> DoorType.WITHER
            marker.block == Blocks.DYED_TERRACOTTA.red() -> DoorType.BLOOD
            marker.block is InfestedBlock -> DoorType.ENTRANCE
            roof == 73 || roof == 81 -> DoorType.NORMAL
            else -> {
                // A partial column can briefly resemble a low door frame. Only retract a
                // locally inferred door, never a narrow strip confirmed by the server map.
                if (old?.state == RoomState.UNDISCOVERED) Dungeon.tiles[index] = Unknown(x, z)
                return Result.BRIDGE
            }
        }
        if (old == null) {
            Dungeon.tiles[index] = Door(x, z, type)
        } else {
            if (type != DoorType.NORMAL) old.type = type
            if (old.type == DoorType.WITHER) old.opened = marker.isAir
        }
        return Result.DOOR
    }

    internal data class Coverage(
        val roofs: Int, val total: Int, val unmatched: Int, val gaps: Int, val links: Int, val empty: Int
    ) {
        val complete get() = roofs == total && gaps == links
        override fun toString(): String {
            val pending = total - roofs - empty
            val missing = if (roofs == total) "" else " · $pending pending · $empty empty"
            return "Scan · $roofs/$total roofs$missing · $unmatched unmatched · $gaps/$links passages checked"
        }
    }

    internal fun coverage(): Coverage {
        val layout = grid
        var roofs = 0
        var unmatched = 0
        var empty = 0
        var gaps = 0
        for (z in 0..2 * (layout.rows - 1)) for (x in 0..2 * (layout.columns - 1)) {
            val result = results[z * 11 + x]
            if (x % 2 == 0 && z % 2 == 0) {
                if (result == Result.MATCHED || result == Result.UNKNOWN) roofs++
                if (result == Result.UNKNOWN) unmatched++
                if (result == Result.EMPTY) empty++
            } else if (x % 2 != z % 2 && result != Result.PENDING) gaps++
        }
        val total = layout.columns * layout.rows
        return Coverage(roofs, total, unmatched, gaps, 2 * total - layout.columns - layout.rows, empty)
    }
}
