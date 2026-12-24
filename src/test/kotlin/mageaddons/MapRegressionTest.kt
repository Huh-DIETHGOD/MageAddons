package mageaddons

import kotlin.test.*
import mageaddons.config.Config
import mageaddons.config.ConfigDraft
import mageaddons.core.Floor
import mageaddons.core.map.*
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.map.MapRender
import mageaddons.features.dungeon.map.MapUpdate
import mageaddons.ui.Rect
import mageaddons.ui.rowStep
import mageaddons.utils.*

class MapRegressionTest {
    @AfterTest fun reset() {
        Dungeon.reset()
        Location.reset()
    }

    @Test fun scoreboardTeamKeysDoNotBreakLocationOrStats() {
        for (owner in listOf("🍫", "⚽", "👾", "§a", "\uE123", "\u200B")) {
            val text = Scoreboard.line("§7⏣ §cThe Cata", owner, "§ccombs (M7)", null)
            assertEquals("⏣ The Catacombs (M7)", text)
            assertEquals(Floor.M7, Location.detect("mc.hypixel.net", Sidebar(true, listOf(text)), listOf("Area: Dungeons")))
            assertEquals("Cleared: 76% (251)", Scoreboard.line("Cleared: 7", owner, "6% (251)", null))
        }
        assertEquals("The Catacombs (M5)", Scoreboard.line("The Catacombs (", "M5", ")", null))
        assertEquals("The Catacombs (F5)", Scoreboard.line("The Catacombs (", "🍫", ")", "F5"))
        assertEquals("✦", Scoreboard.line("", "✦", "", null))
    }

    @Test fun fallbackRequiresRunEvidenceWithoutEnablingOtherFeatures() {
        val lines = listOf("Cleared: 47% (171)", "Time Elapsed: 3m 40s")
        val proxy = Location.inspect("proxy.test", Sidebar(true, lines + "The Catacombs (M7)"), emptyList())
        assertNull(proxy.floor)
        assertTrue(proxy.mapOnly)
        val missing = Location.inspect("mc.hypixel.net", Sidebar(true, lines), listOf("Dungeon: Catacombs"))
        assertNull(missing.floor)
        assertTrue(missing.mapOnly)
        for (bad in listOf("Area: Dungeon Hub", "Queue", "Party Finder", "Area: Hub")) {
            val rejected = Location.inspect("mc.hypixel.net", Sidebar(true, lines + bad + "The Catacombs (M7)"), emptyList())
            assertNull(rejected.floor)
            assertFalse(rejected.mapOnly)
        }
        assertFalse(Location.inspect("proxy.test", Sidebar(true, listOf("The Catacombs (F7)")), emptyList()).mapOnly)
        assertFalse(Location.inspect(null, Sidebar(true, lines), emptyList()).mapOnly)
    }

    private fun ByteArray.square(x: Int, z: Int, width: Int, height: Int, color: Int) {
        for (row in z until z + height) fill(color.toByte(), row * 128 + x, row * 128 + x + width)
    }

    @Test fun centeredEntranceAndMasterFloors() {
        val layouts = listOf(
            MapLayout(22,22,18), MapLayout(22,11,18), MapLayout(11,11,18), MapLayout(11,11,18),
            MapLayout(5,16,16), MapLayout(5,5,16), MapLayout(5,5,16), MapLayout(5,5,16)
        )
        for ((floor, grid) in layouts.withIndex()) {
            val pixels = ByteArray(16384)
            val stride = grid.size + 4
            val x = grid.x + stride * 2
            val z = grid.z + stride * 3
            pixels.square(x, z, grid.size, grid.size, 30)
            pixels.square(x + 5, z + 4, 3, 4, 34)
            assertEquals(grid, MapLayout.detect(pixels, floor))
            assertEquals(grid, MapLayout.detect(pixels, -1))
            assertEquals(when (floor) { 0, 1 -> 4; 2, 3 -> 5; else -> 6 }, grid.columns)
            assertEquals(when (floor) { 0 -> 4; in 1..4 -> 5; else -> 6 }, grid.rows)
        }
    }

    @Test fun otherMapsAndPartialImagesDoNotLockTheLayout() {
        val pixels = ByteArray(16384)
        assertNull(MapLayout.detect(pixels, 7))
        pixels.square(5, 5, 16, 1, 30)
        assertNull(MapLayout.detect(pixels, 7))
        pixels.square(5, 6, 16, 15, 30)
        assertEquals(MapLayout(5, 5, 16), MapLayout.detect(pixels, 7))
        pixels[0] = 63
        assertNull(MapLayout.detect(pixels, 7))
    }

    @Test fun wideBridgesFormOneRoomAndNarrowDoorsRemainSeparate() {
        val pixels = ByteArray(16384)
        pixels.square(5,5,36,16,63)
        pixels.square(5,5,16,36,63)
        pixels.square(45,5,16,16,63)
        pixels.square(41,11,4,4,119)
        pixels[13 * 128 + 33] = 34
        MapUpdate.applyMap(pixels, MapLayout(5,5,16))
        repeat(2) { MapUpdate.groupRooms() }
        assertEquals(2, Dungeon.rooms.size)
        val elbow = Dungeon.rooms.first()
        assertEquals(3, elbow.tiles.size)
        assertEquals(RoomState.CLEARED, elbow.state)
        assertEquals(0 to 0, elbow.labelX to elbow.labelZ)
        assertEquals(DoorType.WITHER, assertIs<Door>(Dungeon.tiles[3]).type)
        pixels.square(21,5,4,16,0)
        pixels.square(21,11,4,4,63)
        MapUpdate.applyMap(pixels, MapLayout(5,5,16))
        assertEquals(3, Dungeon.rooms.size)
    }

    @Test fun mapAndStatsFitAfterGuiScaleOrWindowChange() {
        val draft = ConfigDraft(Config)
        try {
            for (size in listOf(321 to 240, 427 to 240, 455 to 269, 1024 to 457)) {
                for (scale in listOf(.1f, 1.25f, 4f)) {
                    Config.mapX = 4096
                    Config.mapY = 4096
                    Config.mapScale = scale
                    val (x, y, actual) = MapRender.place(size.first, size.second, 10, 230, 3)
                    assertTrue(x >= 10 * actual && y >= 10 * actual)
                    assertTrue(x + 162 * actual <= size.first && y + 157 * actual <= size.second - 48)
                    assertEquals(4096, Config.mapX)
                }
            }
        } finally { draft.apply() }
    }

    @Test fun oddSizedControlsShareTheSameEdges() {
        for (width in 100..460) {
            val area = Rect(15, 33, width, 16)
            for (size in listOf(2, 3, 16)) {
                val cells = (0 until size).map { area.column(it, size, 2) }
                assertEquals(area.x, cells.first().x)
                assertEquals(area.right, cells.last().right)
                assertTrue(cells.zipWithNext().all { (a, b) -> a.right + 2 == b.x })
                assertTrue(cells.maxOf { it.w } - cells.minOf { it.w } <= 1)
            }
        }
        assertEquals(25, rowStep(150, 25))
        assertEquals(15, rowStep(150, 15))
    }
}
