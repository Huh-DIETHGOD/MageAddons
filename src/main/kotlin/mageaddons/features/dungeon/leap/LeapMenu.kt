package mageaddons.features.dungeon.leap

import com.mojang.blaze3d.platform.InputConstants
import mageaddons.config.Config
import mageaddons.features.dungeon.Dungeon
import mageaddons.mc
import mageaddons.utils.Location
import mageaddons.utils.Scoreboard
import mageaddons.utils.TabList
import mageaddons.utils.Utils.clean
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.world.item.Items

/** Lives exactly as long as its vanilla screen. A card cannot outlive the chest it came from. */
class LeapMenu {
    private var cards = emptyList<Card>()
    private var vanilla = false
    private var swallowRelease = false

    fun active() = cards.isNotEmpty()

    private fun targets(screen: ContainerScreen, tab: List<String>): List<LeapTarget> {
        if (vanilla || !Config.leapMenu || Dungeon.liveFloor == null) return emptyList()
        val menu = screen.menu
        val player = mc.player ?: return emptyList()
        if (player.containerMenu !== menu || menu.rowCount != 3 || !menu.carried.isEmpty) return emptyList()
        val title = screen.title.string.clean()
        if (title != "Spirit Leap" && title != "Teleport to Player") return emptyList()
        val heads = buildMap {
            for (slot in 11..15) {
                val stack = menu.getSlot(slot).item
                if (stack.item == Items.PLAYER_HEAD) put(slot, stack.hoverName.string.clean())
            }
        }
        return LeapRoster.read(heads, tab, player.scoreboardName)
    }

    fun visible(screen: ContainerScreen) = targets(screen, Dungeon.liveTab).isNotEmpty()

    fun draw(screen: ContainerScreen, gui: GuiGraphicsExtractor): Boolean {
        val roster = targets(screen, Dungeon.liveTab)
        cards = if (roster.isEmpty()) emptyList() else LeapCards.draw(gui, Config, roster, screen.menu)
        return active()
    }

    fun mouse(screen: ContainerScreen, event: MouseButtonEvent): Int {
        swallowRelease = true
        if (!event.isLeftMouse) return -1
        val card = cards.firstOrNull { it.rect.has(event.x().toInt(), event.y().toInt()) }
        return verify(screen, card)
    }

    fun release(): Boolean {
        val consumed = swallowRelease || active()
        swallowRelease = false
        return consumed
    }

    fun key(screen: ContainerScreen, event: KeyEvent): Int {
        if (event.repeat() || event.modifiers() != 0) return -1
        if (event.key() == InputConstants.KEY_V) {
            vanilla = true
            return -1
        }
        if (!Config.leapKeys) return -1
        return verify(screen, cards.getOrNull(event.key() - InputConstants.KEY_1))
    }

    private fun verify(screen: ContainerScreen, card: Card?): Int {
        val target = card?.target ?: return -1
        if (target.unavailable || mc.gui.screen() !== screen) return -1
        val tab = TabList.entries()
        val floor = Location.detect(mc.currentServer?.ip, Scoreboard.read(), tab) ?: return -1
        if (floor != Dungeon.liveFloor) return -1
        return targets(screen, tab).singleOrNull {
            it.slot == target.slot && it.name == target.name && !it.unavailable
        }?.slot ?: -1
    }
}
