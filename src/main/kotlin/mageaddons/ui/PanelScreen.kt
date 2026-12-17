package mageaddons.ui

import mageaddons.utils.RenderUtils.at
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

internal val PANEL = 0xFF141720.toInt()
internal val HEADER = 0xFF212531.toInt()
internal val EDGE = 0xFF41485D.toInt()
internal val FIELD = 0xFF0E111A.toInt()
internal val ROW = 0xFF242935.toInt()
internal val HOVER = 0xFF303848.toInt()
internal val ACTIVE = 0xFF20474E.toInt()
internal val CYAN = 0xFF6DE6DE.toInt()
internal val GOLD = 0xFFFFCF74.toInt()
internal val WHITE = 0xFFF0F3FA.toInt()
internal val MUTED = 0xFFA6B0C6.toInt()

internal data class Rect(val x: Int, val y: Int, val w: Int, val h: Int) {
    val right get() = x + w
    val bottom get() = y + h
    val mid get() = y + h / 2
    fun has(px: Int, py: Int) = px in x until right && py in y until bottom
    fun intersect(other: Rect): Rect {
        val left = maxOf(x, other.x)
        val top = maxOf(y, other.y)
        return Rect(left, top, minOf(right, other.right) - left, minOf(bottom, other.bottom) - top)
    }
}

/** Hit regions use the same clipped rectangles as drawing. Later controls win overlaps. */
internal abstract class PanelScreen(title: String) : Screen(Component.literal(title)) {
    protected var mx = 0
    protected var my = 0
    private var clip: Rect? = null
    protected val hits = mutableListOf<Pair<Rect, () -> Unit>>()
    protected var drag: ((Int, Int) -> Unit)? = null

    override fun init() {
        hits.clear()
        drag = null
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        drag?.invoke(event.x().toInt(), event.y().toInt())
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        drag = null
        return true
    }

    protected fun begin(gui: GuiGraphicsExtractor) {
        hits.clear()
        mx = gui.mouseX()
        my = gui.mouseY()
    }

    protected fun editBox(label: String, length: Int) = EditBox(font, Component.literal(label)).apply {
        setBordered(false)
        setTextShadow(false)
        setTextColor(WHITE)
        setMaxLength(length)
    }

    protected fun hot(r: Rect) = r.has(mx, my) && clip?.has(mx, my) != false

    protected fun hit(r: Rect, action: () -> Unit) {
        val visible = clip?.intersect(r) ?: r
        if (visible.w > 0 && visible.h > 0) hits += visible to action
    }

    protected fun GuiGraphicsExtractor.box(r: Rect, color: Int) = fill(r.x, r.y, r.right, r.bottom, color)

    protected fun GuiGraphicsExtractor.caption(
        text: String, x: Int, y: Int, color: Int, maxWidth: Int = 500, scale: Float = 1f
    ) {
        if (maxWidth < 5 || text.isEmpty()) return
        val fit = minOf(scale, maxWidth.toFloat() / font.width(text).coerceAtLeast(1)).coerceAtLeast(.75f)
        val shown = if (font.width(text) * fit <= maxWidth) text else
            font.plainSubstrByWidth(text, (maxWidth / fit).toInt() - 9) + "..."
        at(x.toFloat(), y.toFloat(), fit) { text(font, shown, 0, 0, color, false) }
    }

    protected fun GuiGraphicsExtractor.button(r: Rect, label: String, primary: Boolean = false, run: () -> Unit) {
        val on = hot(r)
        box(r, if (primary) { if (on) 0xFF99FCF0.toInt() else CYAN } else if (on) EDGE else HOVER)
        val length = minOf(r.w - 6, font.width(label))
        caption(label, r.x + (r.w - length) / 2, r.mid - 4, if (primary) FIELD else WHITE, r.w - 5)
        hit(r) { run() }
    }

    protected fun GuiGraphicsExtractor.viewport(r: Rect, block: () -> Unit) {
        clip = r
        enableScissor(r.x, r.y, r.right, r.bottom)
        try { block() } finally { disableScissor(); clip = null }
    }
}
