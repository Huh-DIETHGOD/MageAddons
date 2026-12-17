package mageaddons.features.dungeon.map

import mageaddons.config.Config
import mageaddons.core.RoomData
import mageaddons.core.map.*
import mageaddons.features.dungeon.Dungeon
import mageaddons.mc
import mageaddons.utils.MapUtils
import mageaddons.utils.RoomDataLoader
import mageaddons.utils.Utils.sendClientMessage
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.util.datafix.fixes.BlockStateData
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.levelgen.Heightmap

/** The bundled fingerprints use decimal block IDs from before the Flattening. */
object RoomFingerprint {
    private val legacy by lazy {
        buildMap {
            for (state in 0 until (256 shl 4)) {
                val name = BlockStateData.upgradeBlock(state).removePrefix("minecraft:")
                putIfAbsent(name, state shr 4)
            }
            put("air", 0)
            put("cave_air", 0)
            put("void_air", 0)
            put("stone", 1)
            put("grass_block", 2)
            put("water", 9)
            put("lava", 11)
            put("dirt_path", 208)
            put("short_grass", 31)
            put("grass", 31)
            put("cobweb", 30)
            put("bricks", 45)
            put("oak_sign", 63)
            put("oak_wall_sign", 68)
            put("stone_bricks", 98)
            put("mossy_stone_bricks", 98)
            put("cracked_stone_bricks", 98)
            put("chiseled_stone_bricks", 98)
        }
    }
    private val cache = mutableMapOf<Block, Int>()

    fun legacyId(path: String): Int = legacy[path] ?: 0

    fun hash(read: (Int) -> Int): Int {
        var foundation = 0
        val column = StringBuilder(192)
        for (y in 140 downTo 12) {
            val id = read(y)
            if (id == 0 && y < 69 && foundation >= 2) {
                repeat(y - 11) { column.append('0') }
                break
            }
            foundation = if (id == 7) foundation + 1 else 0
            // Chests and replaceable planks are excluded by the rooms.json format.
            if (id != 5 && id != 54 && id != 146) column.append(id)
        }
        return column.toString().hashCode()
    }

    fun identify(level: ClientLevel, x: Int, z: Int): RoomData? {
        val cursor = BlockPos.MutableBlockPos()
        val chunk = level.getChunk(x shr 4, z shr 4)
        val core = hash { y ->
            val block = chunk.getBlockState(cursor.set(x, y, z)).block
            cache.getOrPut(block) { legacyId(BuiltInRegistries.BLOCK.getKey(block).path) }
        }
        return RoomDataLoader.findRoomData(core)
    }
}

object DungeonScan {
    private val scanned = BooleanArray(121)
    private var summaryShown = false

    fun reset() {
        scanned.fill(false)
        summaryShown = false
    }

    fun scan(manual: Boolean = false) {
        val level = mc.level ?: return
        if (manual) reset()
        val tiles = Dungeon.tiles
        for (index in tiles.indices) {
            val gx = index % 11
            val gz = index / 11
            if (gx % 2 == 1 && gz % 2 == 1) continue
            val previous = tiles[index]
            if (scanned[index] && previous !is Door) continue
            val x = MapUtils.world(gx)
            val z = MapUtils.world(gz)
            if (!level.hasChunk(x shr 4, z shr 4)) continue
            val height = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)
            if (height < 12) continue
            if (gx % 2 == 0 && gz % 2 == 0) {
                val data = RoomFingerprint.identify(level, x, z)
                if (data != null) {
                    tiles[index] = Room(gx, gz, data).also { it.state = previous.state }
                } else if (previous is Unknown) {
                    tiles[index] = Room(gx, gz, RoomData("Unknown", RoomType.NORMAL))
                }
            } else {
                val block = level.getBlockState(BlockPos(x, 69, z)).block
                val type = when {
                    block == Blocks.COAL_BLOCK -> DoorType.WITHER
                    block == Blocks.DYED_TERRACOTTA.red() -> DoorType.BLOOD
                    block == Blocks.INFESTED_STONE || block == Blocks.INFESTED_STONE_BRICKS -> DoorType.ENTRANCE
                    height == 74 || height == 82 -> DoorType.NORMAL
                    else -> null
                }
                if (previous is Door && previous.type == DoorType.WITHER) {
                    previous.opened = block == Blocks.AIR
                } else if (type != null) {
                    tiles[index] = Door(gx, gz, type)
                }
            }
            scanned[index] = true
        }
        MapUpdate.groupRooms()
        if (manual || (!summaryShown && scanned.indices.all { scanned[it] || it % 11 % 2 == 1 || it / 11 % 2 == 1 })) {
            summaryShown = true
            if (manual || Config.scanChatInfo) sendClientMessage(Dungeon.status())
        }
    }
}
