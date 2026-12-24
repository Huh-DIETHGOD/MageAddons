package mageaddons.features.dungeon.terminals

import mageaddons.config.Config
import mageaddons.core.Floor
import mageaddons.features.dungeon.Dungeon
import mageaddons.mc
import mageaddons.utils.Utils.clean
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.DyeColor
import net.minecraft.world.item.Items

/** Only the upper chest is read. The solver has no input hooks. */
class TerminalOverlay {
    private val solver = TerminalSolver()
    private var previous: List<Cell>? = null
    private var marks = emptyList<Hint>()

    fun draw(screen: ContainerScreen, gui: GuiGraphicsExtractor, left: Int, top: Int) {
        if (!Config.terminalSolver || (Dungeon.liveFloor != Floor.F7 && Dungeon.liveFloor != Floor.M7)) return
        val title = screen.title.string.clean()
        if (title !in fixedTitles && !title.startsWith("What starts with: ") && !title.startsWith("Select all the ")) return
        val named = title !in fixedTitles
        val menu = screen.menu
        val size = menu.rowCount * 9
        val cells = (0 until size).mapNotNull { slot ->
            val stack = menu.getSlot(slot).item
            if (stack.isEmpty || stack.item == Items.STAINED_GLASS_PANE.pick(DyeColor.BLACK)) return@mapNotNull null
            // Some puzzle items already shine before the server marks them as selected.
            val marked = named && stack.hasFoil() && (stack.isEnchanted ||
                (stack.item != Items.GOLDEN_APPLE && !stack.item.components().has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)) ||
                (stack.item == Items.GOLDEN_APPLE && stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE) == true))
            Cell(slot, BuiltInRegistries.ITEM.getKey(stack.item).path, if (named) stack.hoverName.string.clean() else "", stack.count, marked)
        }
        if (cells != previous) {
            previous = cells
            marks = solver.hints(title, size, cells, Config.terminalNumbers + 1, Config.terminalReverse, Config.terminalMelody)
        }
        for (hint in marks) {
            val slot = menu.getSlot(hint.slot)
            drawMark(gui, left + slot.x, top + slot.y, hint)
        }
    }

    companion object {
        private val fixedTitles = setOf("Correct all the panes!", "Click in order!", "Change all to same color!", "Click the button on time!")

        internal fun drawMark(gui: GuiGraphicsExtractor, x: Int, y: Int, hint: Hint) {
            val color = when (hint.marker) {
                Marker.NEXT -> 0xFF65FFD0
                Marker.SECOND -> 0xFFFFD278
                Marker.THIRD -> 0xFF7DBFFF
                Marker.FOURTH -> 0xFFCF98FF
                Marker.REVERSE -> 0xFFFF9D7C
                Marker.TARGET -> 0xFFFF84EB
                Marker.WAIT -> 0xFFADB8C8
            }.toInt()
            val background = if (hint.label.isBlank()) (color and 0xFFFFFF) or 0x55000000 else 0xEB0D1621.toInt()
            gui.fill(x, y, x + 16, y + 16, background)
            gui.outline(x - 1, y - 1, 18, 18, color)
            if (hint.label.isNotEmpty()) {
                gui.text(mc.font, hint.label, x + 8 - mc.font.width(hint.label) / 2, y + 4, color, false)
            }
        }
    }
}
