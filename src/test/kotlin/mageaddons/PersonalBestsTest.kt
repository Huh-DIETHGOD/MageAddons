package mageaddons

import mageaddons.core.Floor
import mageaddons.features.dungeon.*
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class PersonalBestsTest {
    @Test
    fun parsesServerTimeWithoutFloatingPointRounding() {
        assertEquals(608_000L, DungeonTime.parse("10m 08s"))
        assertEquals(62_500L, DungeonTime.parse("1m 2.5s"))
        assertEquals(123L, DungeonTime.parse("0.123s"))
        assertEquals(3_723_040L, DungeonTime.parse("1:02:03.04"))
        assertEquals(3_723_040L, DungeonTime.parse("1h 02m 03.040s"))
        assertEquals("6:04.020", DungeonTime.format(364_020L))
        for (bad in listOf("0s", "60:64", "-3s", "100h", "4m 20s ago", "NaN", "40h 03m 00s"))
            assertNull(DungeonTime.parse(bad))
    }

    @Test
    fun multipleResultLinesEmitOnceDespiteRepeatedEvents() {
        val run = DungeonRun(Floor.M7)
        run.message("Dungeon starts in 1 second.", 0)
        run.observe(listOf("Time Elapsed: 10m 07s"), 608_000)
        run.message("Team Score: 301 (S+)", 609_000)
        assertNull(run.finish(609_200))
        run.message("☠Defeated Maxor, Storm, Goldor and Necron in 10m 08s", 609_250)
        run.message("> EXTRA STATS <", 609_400)
        val result = assertNotNull(run.finish(611_000))
        assertTrue(result.plus)
        assertEquals(301, result.score)
        assertEquals(608_000L, result.recordMs)
        assertEquals(Floor.M7, result.floor)
        run.message("/showextrastats", 611_001)
        assertNull(run.finish(614_000, flush = true))
    }

    @Test
    fun handlesReversedOrderLateScoreAndWorldChange() {
        val run = DungeonRun(Floor.ENTRANCE)
        run.message("☠ Defeated The Watcher in 52.321s", 100)
        run.message("Team Score: 297 (S)", 200)
        val result = assertNotNull(run.finish(300, flush = true))
        assertEquals(52_321L, result.recordMs)
        assertFalse(result.plus)
        assertNull(run.finish(400, flush = true))
    }

    @Test
    fun partyTextBossDialogueAndDisconnectAreNotResults() {
        val run = DungeonRun(Floor.M7)
        run.message("Party > Alex: Team Score: 310 (S+)", 0)
        run.message("Party > Alex: ☠ Defeated Necron in 1s", 1)
        run.message("[BOSS] Necron: All this, for nothing...", 2)
        run.message("[BOSS] The Wither King: Incredible.", 3)
        assertNull(run.finish(10_000, flush = true))
    }

    @Test
    fun neverSaveFailureApproximationOrUnconfirmedExit() {
        for (line in listOf("☠ Defeated by Scarf in 2m 02s", "You were defeated by Scarf!",
            "Dungeon Failed!", "☠ Your team was defeated!", "> EXTRA STATS <", "Team Score: 305 (S+)")) {
            val run = DungeonRun(Floor.F2)
            run.message("Dungeon starts in 1 second!", 0)
            run.message("[NPC] Mort: Here, I found this map", 1_050)
            run.message(line, 123_000)
            val result = assertNotNull(run.finish(125_000), line)
            assertNull(result.recordMs)
            assertEquals(122_000L, result.estimateMs)
            assertEquals(100_000L, BestTimes(100_000).update(result).overall)
            if (line.contains("defeated", true) || line.contains("failed", true)) assertTrue(result.failed)
        }
        val run = DungeonRun(Floor.F7)
        run.observe(listOf("Time Elapsed: 4m 10s"), 0)
        run.message("Dungeon Cleared in 0s", 100)
        val invalid = assertNotNull(run.finish(2_000))
        assertNull(invalid.recordMs)
        assertTrue(invalid.summary(BestTimes()).contains("~4:10"))
    }

    @Test
    fun tabTimeIsOnlyAnEstimateAndNeverOverrulesResultTime() {
        val partial = DungeonRun(Floor.F6)
        partial.observe(listOf("Time: 5m 17s"), 1_000)
        partial.message("Dungeon Cleared!", 1_500)
        val result = assertNotNull(partial.finish(3_000))
        assertEquals(317_000L, result.estimateMs)
        assertNull(result.recordMs)
        val finished = DungeonRun(Floor.F6)
        finished.message("Dungeon Cleared!", 1_500)
        finished.message("Time Elapsed: 5m 18.950s", 2_000)
        assertEquals(318_950L, assertNotNull(finished.finish(3_100)).recordMs)
        val wipe = DungeonRun(Floor.M3)
        wipe.message("☠ Your party was defeated after 3m 42s", 5_000)
        val failed = assertNotNull(wipe.finish(7_000))
        assertEquals(222_000L, failed.serverMs)
        assertNull(failed.recordMs)
    }

    @Test
    fun durableSeparateFloorsAccountsRanksAndDeltas(@TempDir dir: Path) {
        val path = dir.resolve("one.json")
        fun save(floor: Floor, ms: Long, rank: String): String {
            val run = DungeonRun(floor)
            run.message("Dungeon Cleared in " + DungeonTime.format(ms), 0)
            run.message("Team Score: " + (if (rank == "S+") 300 else 280) + " ($rank)", 20)
            val result = assertNotNull(run.finish(2_000))
            return result.summary(PersonalBests(path).record(result))
        }
        assertTrue("First!" in save(Floor.F7, 330_300, "S"))
        assertTrue("+0:09.700" in save(Floor.F7, 340_000, "S+"))
        assertTrue("Tie" in save(Floor.F7, 340_000, "S+"))
        val faster = save(Floor.F7, 320_000, "S")
        assertTrue("NEW!" in faster && "-0:10.300" in faster)
        save(Floor.M7, 480_000, "S+")
        val all = PersonalBests(path).all()
        assertEquals(BestTimes(320_000, 340_000), all[Floor.F7])
        assertEquals(BestTimes(480_000, 480_000), all[Floor.M7])
        assertEquals(BestTimes(), all[Floor.F6])
        assertEquals(BestTimes(), PersonalBests(dir.resolve("two.json")).all()[Floor.F7])
    }

    @Test
    fun corruptedFileIsNotOverwritten(@TempDir dir: Path) {
        val file = dir.resolve("corrupt.json")
        Files.writeString(file, "{broken")
        val run = DungeonRun(Floor.F1)
        run.message("Defeated Bonzo in 50s", 0)
        val result = assertNotNull(run.finish(2_000))
        assertFails { PersonalBests(file).record(result) }
        assertEquals("{broken", Files.readString(file))
    }
}
