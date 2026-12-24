package mageaddons.features.dungeon.map

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.util.datafix.fixes.BlockStateData
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState

/** Hash the room's center column in both the original numeric and modern block formats. */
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
    private val cache = mutableMapOf<Block, Sample>()

    internal data class Sample(val id: Int, val token: String, val air: Boolean = false, val gold: Boolean = false)
    internal data class Column(val roof: Int, val modern: Int, val numeric: Int)

    fun legacyId(path: String): Int = legacy[path] ?: 0

    internal fun sample(state: BlockState): Sample = cache.getOrPut(state.block) {
        val path = BuiltInRegistries.BLOCK.getKey(state.block).path
        Sample(legacyId(path), state.block.toString(), state.isAir, state.block == Blocks.GOLD_BLOCK)
    }

    fun hash(read: (Int) -> Int): Int = column { y ->
        val id = read(y)
        Sample(id, "", air = id == 0)
    }.numeric

    internal inline fun column(read: (Int) -> Sample): Column {
        val numeric = StringBuilder(192)
        val modern = StringBuilder(1536)
        var roof = 0
        var foundation = 0
        for (y in 140 downTo 12) {
            val block = read(y)
            // Above the roof both databases use literal zeros. Ignore floating gold markers.
            if (roof == 0) {
                if (block.air || block.gold) {
                    modern.append('0')
                    numeric.append('0')
                    continue
                }
                roof = y
            }
            if (block.air && y < 69 && foundation >= 2) {
                repeat(y - 11) {
                    modern.append('0')
                    numeric.append('0')
                }
                break
            }
            foundation = if (block.id == 7) foundation + 1 else 0
            // Inside a room, air is a block token in the modern format. The legacy
            // database omits every plank variant, the modern one only oak planks.
            if (block.id == 54 || block.id == 146) continue
            if (block.id != 5) numeric.append(block.id)
            if (block.token != "Block{minecraft:oak_planks}") modern.append(block.token)
        }
        return Column(roof, modern.toString().hashCode(), numeric.toString().hashCode())
    }
}
