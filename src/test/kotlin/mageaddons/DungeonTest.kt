package mageaddons

import java.nio.file.Path
import kotlin.test.*
import mageaddons.config.Config
import mageaddons.config.Settings
import mageaddons.core.Blessing
import mageaddons.core.Floor
import mageaddons.core.map.*
import mageaddons.features.dungeon.*
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.map.MapUpdate
import mageaddons.features.dungeon.map.RoomFingerprint
import mageaddons.utils.*
import org.junit.jupiter.api.io.TempDir

class DungeonTest {
    @AfterTest
    fun reset() {
        Dungeon.reset()
        Location.reset()
    }

    @Test
    fun onlyRecognizeActiveHypixelRuns() {
        val sb = Sidebar(true, listOf("⏣ The Catacombs (M7)"))
        assertEquals(Floor.M7, Location.detect("MC.HYPIXEL.NET:25565", sb, emptyList()))
        assertEquals(Floor.ENTRANCE, Location.detect("hypixel.net", Sidebar(true, listOf("The Catacombs (E)")), emptyList()))
        assertNull(Location.detect("nothypixel.net", sb, emptyList()))
        assertNull(Location.detect("mc.hypixel.net", Sidebar(true, listOf("Dungeon Queue: The Catacombs (F7)")), emptyList()))
        assertNull(Location.detect(null, sb, emptyList()))
    }

    @Test
    fun roomDataUsesSignedCoresAndNumericCryptCounts() {
        RoomDataLoader.load()
        assertEquals(255, RoomDataLoader.size)
        val altar = assertNotNull(RoomDataLoader.findRoomData(-1690727070))
        assertSame(altar, RoomDataLoader.findRoomData(1823952110))
        assertEquals(6, altar.secrets)
        assertEquals(3, altar.crypts)
        assertEquals(RoomType.ENTRANCE, RoomDataLoader.findRoomData(274652966)?.type)
    }

    @Test
    fun legacyBlockMappingAndColumnHash() {
        assertEquals(7, RoomFingerprint.legacyId("bedrock"))
        assertEquals(98, RoomFingerprint.legacyId("stone_bricks"))
        assertEquals(5, RoomFingerprint.legacyId("oak_planks"))
        assertEquals(146, RoomFingerprint.legacyId("trapped_chest"))
        val expected = "0".repeat(70) + "177" + "0".repeat(55)
        assertEquals(expected.hashCode(), RoomFingerprint.hash {
            when (it) {
                70 -> 54
                69 -> 1
                68, 67 -> 7
                66 -> 0
                else -> if (it > 70) 0 else 2
            }
        })
    }

    @Test
    fun roomGroupingIsIdempotent() {
        RoomDataLoader.load()
        val data = assertNotNull(RoomDataLoader.findRoomData(1823952110))
        Dungeon.tiles[0] = Room(0, 0, data)
        Dungeon.tiles[2] = Room(2, 0, data).apply { state = RoomState.GREEN }
        repeat(10) { MapUpdate.groupRooms() }
        val room = Dungeon.rooms.single()
        assertEquals(2, room.tiles.size)
        assertEquals(6, room.room.data.secrets)
        assertEquals(RoomState.GREEN, room.state)
    }

    @Test
    fun mapColorsUpdateRoomsAndDoorInPlace() {
        val pixels = ByteArray(128 * 128)
        for (z in 5..20) for (x in 5..20) pixels[z * 128 + x] = 30
        val layout = assertNotNull(MapLayout.detect(pixels, 7))
        assertEquals(MapLayout(5, 5, 16), layout)
        pixels[13 * 128 + 23] = 119
        pixels[6 * 128 + 26] = 66
        pixels[13 * 128 + 33] = 18
        MapUpdate.applyMap(pixels, layout)
        val door = assertIs<Door>(Dungeon.tiles[1])
        assertEquals(DoorType.WITHER, door.type)
        assertFalse(door.opened)
        assertEquals(RoomState.FAILED, Dungeon.tiles[2].state)
        pixels[13 * 128 + 23] = 63
        pixels[13 * 128 + 33] = 30
        MapUpdate.applyMap(pixels, layout)
        assertTrue(door.opened)
        assertEquals(RoomState.GREEN, Dungeon.tiles[2].state)
        assertEquals(0, layout.sample(pixels, 100, 0))
    }

    @Test
    fun repeatedTabSnapshotsNeverAccumulateCounts() {
        Location.enter(Floor.M7)
        val lines = listOf("Cleared: 100% (304)", "Puzzles: (2)", "Blaze: [✔]", "Ice Path: [✔]",
            "Deaths: (1)", "Crypts: 5", "Secrets Found: 60", "Secrets Found: 100.0%")
        repeat(50) { RunInformation.update(lines) }
        assertEquals(0, RunInformation.missingPuzzles)
        assertEquals(60, RunInformation.secrets)
        assertEquals(304, RunInformation.score)
        assertEquals(304, ScoreCalculation.estimate())
        assertEquals(5, RunInformation.crypts)
    }

    @Test
    fun clearTransientStateOnWorldChange() {
        Location.enter(Floor.F7)
        Dungeon.onMessage("[BOSS] Maxor: testing")
        Dungeon.onMessage("A Wither Key was picked up!")
        BlessingDisplay.update(listOf("Power XIV   Time IX  Stone 2"))
        assertTrue(Location.inBoss)
        assertEquals(1, Dungeon.keys)
        assertEquals(14, BlessingDisplay.blessings[Blessing.POWER])
        assertEquals(9, BlessingDisplay.blessings[Blessing.TIME])
        assertEquals(2, BlessingDisplay.blessings[Blessing.STONE])
        reset()
        assertFalse(Location.inDungeons)
        assertFalse(Location.inBoss)
        assertTrue(BlessingDisplay.blessings.isEmpty())
        assertEquals(0, Dungeon.keys)
        assertNull(RunInformation.score)
    }

    @Test
    fun settingsDoNotPersistSessionSwitches(@TempDir dir: Path) {
        val saved = dir.resolve("before.json")
        Settings.save(saved)
        try {
            val file = dir.resolve("settings.json")
            Config.mapX = 42
            Config.autofisher = true
            Config.forceSkyblock = true
            Settings.save(file)
            Config.mapX = 1
            Settings.load(file)
            assertEquals(42, Config.mapX)
            assertFalse(Config.autofisher)
            assertFalse(Config.forceSkyblock)
        } finally {
            Settings.load(saved)
        }
    }
}
