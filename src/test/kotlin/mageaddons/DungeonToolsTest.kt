package mageaddons

import kotlin.test.*
import mageaddons.core.DungeonClass.*
import mageaddons.features.dungeon.dragons.*
import mageaddons.features.dungeon.leap.*
import mageaddons.features.dungeon.terminals.*

class DungeonToolsTest {
    private fun solve(title: String, size: Int, vararg cells: Cell) =
        TerminalSolver().hints(title, size, cells.toList(), 2, reverse = true, melody = true)

    @Test fun panesUseOnlyPlayableSlotsAndExpectedWindow() {
        val title = "Correct all the panes!"
        val red = Cell(11, "red_stained_glass_pane")
        assertEquals(listOf(Hint(11)), solve(title, 45, red, red.copy(slot = 0), red.copy(slot = 46), Cell(12, "lime_stained_glass_pane")))
        assertTrue(solve(title, 36, red).isEmpty())
        assertTrue(solve("My $title", 45, red).isEmpty())
    }

    @Test fun numbersAreSortedWithLookahead() {
        val red = Cell(11, "red_stained_glass_pane", amount = 8)
        assertEquals(listOf(Hint(12, "1"), Hint(13, "4", Marker.SECOND)),
            solve("Click in order!", 36, red, red.copy(slot = 13, amount = 4), red.copy(slot = 12, amount = 1)))
    }

    @Test fun colorCycleUsesBothDirectionsAndRetainsItsGoal() {
        val solver = TerminalSolver()
        val title = "Change all to same color!"
        val slots = listOf(12, 13, 14, 21, 22, 23, 30, 31, 32)
        val green = slots.map { Cell(it, "green_stained_glass_pane") }
        val blue = slots.map { Cell(it, "blue_stained_glass_pane") }
        val mixed = green.drop(2) + blue[0] + Cell(13, "orange_stained_glass_pane")
        assertTrue(solver.hints(title, 45, blue.drop(1), 1, true, true).isEmpty())
        assertEquals(listOf(Hint(12, "R1", Marker.REVERSE), Hint(13, "L2")),
            solver.hints(title, 45, mixed, 1, true, true))
        assertEquals(8, solver.hints(title, 45, blue.drop(1) + green.first(), 1, true, true).size)
        assertTrue(solver.hints(title, 45, mixed, 1, false, true).all { it.label.startsWith('L') })
        assertTrue(solver.hints(title, 45, green, 1, true, true).isEmpty())
    }

    @Test fun colorsRespectDyesAndNamePuzzlesIgnoreAlreadySelectedItems() {
        val lapis = Cell(10, "lapis_lazuli", "Lapis Lazuli")
        val pale = Cell(11, "light_blue_dye", "Light Blue Dye")
        val marked = Cell(12, "blue_wool", "Blue Wool", selected = true)
        assertEquals(listOf(Hint(10)), solve("Select all the BLUE items!", 54, lapis, pale, marked))
        assertEquals(listOf(Hint(11)), solve("Select all the LIGHT BLUE items!", 54, lapis, pale, marked))
        assertEquals(listOf(Hint(13)), solve("Select all the SILVER items!", 54, Cell(13, "light_gray_dye", "Light Gray Dye")))
        assertEquals(listOf(Hint(10), Hint(11)), solve("What starts with: 'l'?", 45, lapis, pale, marked))
        assertTrue(solve("What starts with: 'B'?", 45, marked).isEmpty())
    }

    @Test fun melodyNeedsMatchingColumnAndActiveRow() {
        val title = "Click the button on time!"
        val button = Cell(25, "lime_terracotta")
        val target = Cell(4, "magenta_stained_glass_pane")
        val cursor = Cell(22, "lime_stained_glass_pane")
        assertEquals(Hint(25, "GO"), solve(title, 54, target, cursor, button).last())
        assertEquals(Marker.WAIT, solve(title, 54, target, cursor.copy(slot = 21), button).last().marker)
        assertTrue(solve(title, 54, target, cursor.copy(slot = 13), button).isEmpty())
        assertTrue(TerminalSolver().hints(title, 54, listOf(target, cursor, button), 1, true, false).isEmpty())
    }

    @Test fun leapDoesNotGuessFromSimilarNames() {
        val targets = LeapRoster.read(mapOf(11 to "[MVP+] Oak", 12 to "Oak2", 13 to "Self", 14 to "Go Back"),
            listOf("[400] [VIP] Oak2 ✧ (DEAD)", "[180] Oak (Mage XL)"), "Self")
        assertEquals(listOf(LeapTarget(11, "Oak", MAGE, "XL"), LeapTarget(12, "Oak2", unavailable = true)), targets)
        assertTrue(LeapRoster.read(mapOf(11 to "Oak", 12 to "Oak"), emptyList(), "Self").isEmpty())
    }

    @Test fun leapCornersKeepDuplicatesAndRespectTankPriority() {
        val players = listOf(LeapTarget(11, "Zed", MAGE), LeapTarget(12, "Bro", BERSERK),
            LeapTarget(13, "Bee", ARCHER), LeapTarget(15, "Ara", TANK))
        assertEquals(listOf(13, 12, 11, 15), LeapRoster.arrange(players, 0).map { it?.slot })
        assertEquals(listOf(15, 13, 12, 11), LeapRoster.arrange(players, 2).map { it?.slot })
        assertEquals(players, LeapRoster.arrange(players, 3))
        assertEquals(4, LeapRoster.arrange(players.map { it.copy(role = MAGE) }, 0).filterNotNull().distinct().size)
    }

    @Test fun simultaneousSpawnsDoNotResetEachOther() {
        val tracker = DragonTracker()
        assertNull(tracker.spawn(27.1, 59.0, 0))
        assertNull(tracker.spawn(55.0, 70.0, 0))
        assertEquals(Dragon.RED, tracker.spawn(27.0, 59.0, 0))
        assertEquals(Dragon.BLUE, tracker.spawn(84.0, 94.0, 250))
        assertNull(tracker.spawn(27.0, 59.0, 800))
        assertEquals(listOf(5000L, 5250L), tracker.rows.map { it.until })
        tracker.update(emptyList(), 7600)
        assertEquals(Dragon.BLUE, tracker.rows.single().dragon)
        tracker.clear()
        assertTrue(tracker.rows.isEmpty())
    }

    @Test fun healthFollowsEntityUntilDeathOrTimeout() {
        val tracker = DragonTracker()
        val red = SeenDragon(25, 27.0, 59.0, 200f)
        val blue = SeenDragon(68, 84.0, 94.0, 70f)
        tracker.update(listOf(red, blue), 5000)
        tracker.update(listOf(blue.copy(health = 0f), red.copy(x = blue.x, z = blue.z, health = 120f)), 5300)
        assertEquals(Dragon.RED, tracker.rows.single().dragon)
        assertEquals(120f, tracker.rows.single().health)
        tracker.update(emptyList(), 7000)
        assertTrue(tracker.rows.isEmpty())
    }
}
