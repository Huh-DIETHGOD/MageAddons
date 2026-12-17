package mageaddons

import kotlin.test.*
import mageaddons.core.Floor
import mageaddons.features.dungeon.visuals.BlockVisualScript
import mageaddons.utils.Location
import mageaddons.utils.Sidebar

class BlockVisualTest {
    @Test
    fun allDungeonFloorsAndServerBoundaries() {
        for (floor in Floor.entries) {
            val row = "⏣ The Catacombs (${floor.displayName})"
            val board = Sidebar(true, listOf(row))
            assertEquals(floor, Location.detect("MC.HYPIXEL.NET.:25565", board, emptyList()))
            assertEquals(floor, Location.detect("hypixel.net", Sidebar(), listOf("Dungeon: $row")))
            assertEquals(floor, Location.detect("hypixel.net", Sidebar(true), listOf("Area: The Catacombs (${floor.displayName})")))
            assertNull(Location.detect("mc.hypixel.net.example", board, emptyList()))
            assertNull(Location.detect(null, board, emptyList()))
            assertNull(Location.detect("hypixel.net", Sidebar(false, listOf(row)), emptyList()))
        }
    }

    @Test
    fun queueHubAndConflictingFloorAreNotActiveRuns() {
        val row = "⏣ The Catacombs (M7)"
        fun detect(vararg rows: String) = Location.detect("mc.hypixel.net", Sidebar(true, rows.toList()), emptyList())
        assertNull(detect("Dungeon Queue", row))
        assertNull(detect("Queued for", row))
        assertNull(detect("⏣ Dungeon Hub", row))
        assertNull(detect("Party Finder: The Catacombs (F2)"))
        assertNull(detect("Last run: The Catacombs (M6)"))
        assertNull(detect("The Catacombs (M6)", row))
        assertNull(detect("The Catacombs (F8)"))
        assertNull(Location.detect("mc.hypixel.net", Sidebar(true, listOf(row)), listOf("Area: Hub")))
        assertEquals(Floor.M7, detect(row, "Cleared: 45% (151)"))
    }

    @Test
    fun ruleBoundsAndOptionalFields() {
        val rules = BlockVisualScript.parse("""{"version":1,"rules":[
            {"pos":[-22,78,55],"to":"stone"},
            {"floors":["M7","f7"],"from":"oak_log[axis=y]","to":"stone","min":[-12,0,1],"max":[-1,10,11]},
            {"enabled":false,"from":"stone","to":"gold_block"}
        ]}""")
        assertTrue(rules[0].contains(-22,78,55))
        assertFalse(rules[0].contains(-21,78,55))
        assertEquals(setOf(Floor.F7,Floor.M7), rules[1].floors)
        assertTrue(rules[1].contains(-12,0,1))
        assertTrue(rules[1].contains(-1,10,11))
        assertFalse(rules[1].contains(0,10,11))
        assertFalse(rules[2].enabled)
        assertTrue(rules[2].contains(1,2,3))
    }

    @Test
    fun failClosedOnInvalidRules() {
        for (item in listOf(
            """{"from":"stone","to":"gold_block","url":"https://invalid"}""",
            """{"from":"stone","to":"gold_block","command":"foo"}""",
            """{"from":"stone","to":"gold_block","floors":["M9"]}""",
            """{"from":"stone","to":"gold_block","enabled":"false"}""",
            """{"from":"stone","to":"gold_block","min":[1,2,3]}""",
            """{"from":"stone","to":"gold_block","to":"dirt"}""",
            """{"pos":[1,2,3,4],"to":"stone"}""", """{"pos":[1,2.25,3],"to":"stone"}""",
            """{"to":"stone"}""", """{"from":"stone"}"""
        )) assertFails(item) { BlockVisualScript.parse("""{"rules":[$item]}""") }
        assertFails { BlockVisualScript.parse("""{"rules":[], "version":2}""") }
        assertFails { BlockVisualScript.parse("""{"rules":[]} []""") }
        assertFails { BlockVisualScript.parse("""{"rules":[${List(257) { """{"from":"stone","to":"dirt"}""" }.joinToString()}]}""") }
    }

    @Test
    fun defaultExampleLoads() {
        val text = javaClass.getResourceAsStream("/dungeon-blocks.example.json")!!.bufferedReader().use { it.readText() }
        assertEquals(1, BlockVisualScript.parse(text).count { it.enabled })
    }
}
