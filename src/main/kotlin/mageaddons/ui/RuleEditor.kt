package mageaddons.ui

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.PreeditEvent

/** A child editor owns its text input. The parent keeps the draft until Save or Cancel. */
internal abstract class RuleEditor(title: String, private val parent: Screen) : PanelScreen(title) {
    protected var focus: EditBox? = null
        private set

    protected fun select(field: EditBox?) {
        focus?.isFocused = false
        focus = field
        field?.isFocused = true
    }

    protected fun GuiGraphicsExtractor.field(box: EditBox, r: Rect, hint: String = "") {
        fill(r.x, r.y, r.right, r.bottom, FIELD)
        outline(r.x, r.y, r.w, r.h, if (focus == box) CYAN else EDGE)
        box.setRectangle(r.w - 10, 10, r.x + 5, r.mid - 4)
        box.extractRenderState(this)
        if (box.value.isEmpty() && focus != box) caption(hint, r.x + 5, r.mid - 4, MUTED, r.w - 10)
        hits += r to { select(box) }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (!event.isLeftMouse) return true
        val action = hits.lastOrNull { it.first.has(event.x().toInt(), event.y().toInt()) }
        if (action == null) select(null) else {
            action.second()
            focus?.takeIf { it.isMouseOver(event.x(), event.y()) }?.mouseClicked(event, doubleClick)
        }
        return true
    }

    override fun charTyped(event: CharacterEvent) = focus?.charTyped(event) ?: false
    override fun preeditUpdated(event: PreeditEvent?) = focus?.preeditUpdated(event) ?: false
    override fun onClose() = minecraft.gui.setScreen(parent)
}
