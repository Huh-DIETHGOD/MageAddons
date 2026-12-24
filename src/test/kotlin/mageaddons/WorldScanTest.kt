package mageaddons

import kotlin.test.*
import mageaddons.core.map.*
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.map.DungeonScan
import mageaddons.features.dungeon.map.MapUpdate
import mageaddons.features.dungeon.map.RoomFingerprint
import mageaddons.features.dungeon.map.RoomFingerprint.Sample
import mageaddons.utils.Location
import mageaddons.utils.MapLayout
import mageaddons.utils.MapUtils
import mageaddons.utils.RoomDataLoader

class WorldScanTest {
    @AfterTest fun reset() {
        Dungeon.reset()
        Location.reset()
    }

    @Test fun numericAndModernColumnsShareOneRead() {
        val air = Sample(0, "Block{minecraft:air}", air = true)
        val stone = Sample(1, "Block{minecraft:stone}")
        val bedrock = Sample(7, "Block{minecraft:bedrock}")
        val gold = Sample(41, "Block{minecraft:gold_block}", gold = true)
        val reads = mutableListOf<Int>()
        val result = RoomFingerprint.column { y ->
            reads.add(y)
            when (y) {
                140, 110, 69 -> gold
                75 -> stone
                74 -> Sample(5, "Block{minecraft:oak_planks}")
                73 -> Sample(54, "Block{minecraft:chest}")
                72 -> Sample(146, "Block{minecraft:trapped_chest}")
                71 -> Sample(5, "Block{minecraft:birch_planks}")
                68, 67 -> bedrock
                else -> air
            }
        }
        assertEquals(75, result.roof)
        assertEquals((140 downTo 66).toList(), reads)
        val start = "0".repeat(65)
        val end = "0".repeat(55)
        assertEquals((start + "104177" + end).hashCode(), result.numeric)
        val tokens = stone.token + "Block{minecraft:birch_planks}" + air.token + gold.token + bedrock.token.repeat(2)
        assertEquals((start + tokens + end).hashCode(), result.modern)
        assertEquals(0, RoomFingerprint.column { gold }.roof)
    }

    @Test fun independentDatabasesRejectAmbiguousAndCrossFormatKeys() {
        RoomDataLoader.load()
        assertEquals(255, RoomDataLoader.size)
        assertEquals(273, RoomDataLoader.modernSize)
        assertEquals(RoomType.ENTRANCE, RoomDataLoader.identify(-16485885, 0)?.type)
        assertEquals("Ice Fill", RoomDataLoader.identify(-1871216735, 0)?.name)
        assertEquals(6, RoomDataLoader.identify(1591923028, 0)?.secrets)
        assertEquals("Altar", RoomDataLoader.identify(0, -1690727070)?.name)
        assertNull(RoomDataLoader.identify(1140917779, 0))
        assertNull(RoomDataLoader.identify(274652966, -16485885))
    }

    @Test fun floorBoundsAndChunkAlignmentBeforeMapArrival() {
        for ((floor, total) in listOf(16, 20, 25, 25, 30, 36, 36, 36).withIndex()) {
            val layout = MapLayout.forFloor(floor)
            assertEquals(total, layout.columns * layout.rows)
        }
        for (index in 0..10) {
            assertEquals(index - 12, MapUtils.world(index) shr 4)
            assertEquals(7, MapUtils.world(index) and 15)
        }
        assertFalse(DungeonScan.coverage().complete)
    }

    @Test fun serverProgressPreservesNamesAndRejectsFalseConnections() {
        RoomDataLoader.load()
        val puzzle = assertNotNull(RoomDataLoader.identify(-1871216735, 0))
        Dungeon.tiles[0] = Room(0, 0, puzzle)
        Dungeon.tiles[2] = Room(2, 0, assertNotNull(RoomDataLoader.identify(-1129249963, 0)))
        val pixels = ByteArray(16384)
        for (row in 5..20) pixels.fill(85, row * 128 + 5, row * 128 + 41)
        MapUpdate.applyMap(pixels, MapLayout.forFloor(7))
        assertEquals(2, Dungeon.rooms.size)
        val room = Dungeon.tiles[0] as Room
        assertEquals(puzzle, room.data)
        assertEquals(RoomState.UNOPENED, room.state)
        assertEquals(mageaddons.config.Config.colorPuzzle, room.color)
        pixels[13 * 128 + 13] = 34
        MapUpdate.applyMap(pixels, MapLayout.forFloor(7))
        assertEquals(RoomState.CLEARED, room.state)
        assertEquals(puzzle, room.data)
    }
}
