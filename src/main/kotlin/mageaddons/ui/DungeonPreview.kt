package mageaddons.ui

import mageaddons.config.Section
import mageaddons.config.Settings
import mageaddons.core.DungeonClass.*
import mageaddons.features.dungeon.dragons.*
import mageaddons.features.dungeon.leap.LeapCards
import mageaddons.features.dungeon.leap.LeapTarget
import mageaddons.features.dungeon.terminals.*
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent

/** Preview uses the unsaved draft and synthetic data. It never opens a chest or dispatches an input. */
internal class DungeonPreview(private val parent: Screen, private val settings: Settings, private val page: Section) :
    PanelScreen("Dungeon preview") {
    private val party = listOf(
        LeapTarget(11, "Aster", MAGE, "XLII"), LeapTarget(12, "Quill", ARCHER, "XLV"),
        LeapTarget(13, "Juniper", HEALER, "XXXIX"), LeapTarget(14, "Rune", BERSERK, "XL")
    )
    private var example = 0
    private val samples = listOf(
        "Change all to same color!" to listOf("red", "yellow", "green", "blue", "orange", "green", "green", "yellow", "orange"),
        "Click in order!" to listOf("8", "2", "7", "4", "6", "9", "1", "5", "10", "3")
    )

    override fun extractRenderState(gui: GuiGraphicsExtractor) = with(gui) {
        super.extractRenderState(gui)
        begin(gui)
        fill(0, 0, width, height, 0x770B1020)
        when (page) {
            Section.LEAP -> LeapCards.draw(this, settings, party, null)
            Section.P5 -> {
                val rows = listOf(DragonRow(Dragon.RED, 3200), DragonRow(Dragon.BLUE, 0, 1, 465_000_000f))
                DragonHud.draw(this, settings, rows, 0, preview = true)
            }
            Section.TERMINALS -> terminal()
            else -> Unit
        }
        if (page != Section.LEAP) caption("Preview  ·  ${page.label}", 10, height - 17, WHITE)
        button(Rect(width - 67, height - 22, 58, 16), "Done", true) { onClose() }
    }

    private fun GuiGraphicsExtractor.terminal() {
        val (title, entries) = samples[example]
        val same = example == 0
        val cols = if (same) 3 else 5
        val cells = entries.mapIndexed { i, label ->
            val slot = (1 + i / cols) * 9 + i % cols + (9 - cols) / 2
            if (same) Cell(slot, label + "_stained_glass_pane") else Cell(slot, "red_stained_glass_pane", amount = label.toInt())
        }
        val marks = TerminalSolver().hints(title, if (same) 45 else 36, cells, settings.terminalNumbers + 1, settings.terminalReverse, false)
        val x = width / 2
        val y = height / 2 - 3
        box(Rect(x - 106, y - 75, 212, 150), PANEL)
        box(Rect(x - 106, y - 75, 212, 24), HEADER)
        caption(title, x - font.width(title) / 2, y - 66, WHITE)
        val colors = mapOf("red" to 0xBC4342, "green" to 0x558743, "blue" to 0x4364C0, "orange" to 0xE98625, "yellow" to 0xEDD04D)
        cells.forEachIndexed { i, cell ->
            val px = x + (i % cols - cols / 2) * 26 - 8
            val py = y + (i / cols - 1) * 26 - 8 + if (same) 0 else 13
            box(Rect(px - 3, py - 3, 22, 22), FIELD)
            box(Rect(px, py, 16, 16), 0xFF000000.toInt() or colors.getValue(cell.id.substringBefore('_')))
            if (!same) caption(cell.amount.toString(), px + 8 - font.width(cell.amount.toString()) / 2, py + 4, WHITE)
            marks.find { it.slot == cell.slot }?.let { TerminalOverlay.drawMark(this, px, py, it) }
        }
        val hint = if (same) "L  Left click     R  Right click" else "Green marks the next number"
        caption(hint, x - font.width(hint) / 2, y + 50, MUTED)
        button(Rect(width - 145, height - 22, 72, 16), "Next puzzle") { example = (example + 1) % samples.size }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (event.isLeftMouse) hits.lastOrNull { it.first.has(event.x().toInt(), event.y().toInt()) }?.second?.invoke()
        return true
    }

    override fun onClose() = minecraft.gui.setScreen(parent)
}
