package mageaddons

import mageaddons.features.dungeon.*
import kotlin.test.*

class DungeonRegressionTest {
    @AfterTest
    fun reset() = Dungeon.reset()

    @Test
    fun watcherRequiresAWholeZero() {
        val watcher = "[BOSS] The Watcher: "
        for (n in listOf(1, 10, 20, 100)) assertFalse(BloodCamp.isClear("$watcher$n remaining!"))
        assertTrue(BloodCamp.isClear("${watcher}0 remain!"))
        assertTrue(BloodCamp.isClear("${watcher}You have proven yourself. You may pass."))
        assertFalse(BloodCamp.isClear("Party > Alex: 0 remaining"))
    }

    @Test
    fun scoreExpiresWhenItDisappears() {
        RunInformation.update(listOf("Cleared: 95% (301)"))
        assertEquals(301, RunInformation.score)
        RunInformation.update(listOf("Cleared: 96%"))
        assertNull(RunInformation.score)
        RunInformation.update(listOf("Total Score: 306"))
        assertEquals(306, RunInformation.score)
        RunInformation.update(emptyList())
        assertNull(RunInformation.score)
    }
}
