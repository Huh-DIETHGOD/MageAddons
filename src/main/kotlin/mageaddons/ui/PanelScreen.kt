package mageaddons.ui

import kotlin.math.roundToInt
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

/** Fit whole rows, using the same step for drawing, clipping and input. */
internal fun rowStep(height: Int, target: Int): Int =
    height / (height.toFloat() / target).roundToInt().coerceAtLeast(1)

internal data class Rect(val x: Int, val y: Int, val w: Int, val h: Int) {
    val right get() = x + w
    val bottom get() = y + h
    val mid get() = y + h / 2
    fun has(px: Int, py: Int) = px in x until right && py in y until bottom
    /** Share leftover pixels across columns so the final cell ends at the right edge. */
    fun column(index: Int, count: Int, gap: Int): Rect {
        val step = w + gap
        val left = step * index / count
        return Rect(x + left, y, step * (index + 1) / count - gap - left, h)
    }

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
        text: String, x: Int, y: Int, color: Int, maxWidth: Int = 500, scale: Float = 1f, centered: Boolean = false
    ) {
        if (maxWidth < 5 || text.isEmpty()) return
        val natural = font.width(text)
        val fit = minOf(scale, maxWidth.toFloat() / natural.coerceAtLeast(1)).coerceAtLeast(.75f)
        val budget = (maxWidth / fit).toInt()
        val shown = if (natural <= budget) text else {
            val remaining = budget - font.width("...")
            if (remaining < 1) return
            font.plainSubstrByWidth(text, remaining) + "..."
        }
        // Anchor the fitted glyphs, including ellipses, to the same center as the hit box.
        val left = if (centered) x + ((maxWidth - font.width(shown) * fit) / 2).roundToInt() else x
        val top = y + (4 * (1 - fit)).roundToInt()
        at(left.toFloat(), top.toFloat(), fit) { text(font, shown, 0, 0, color, false) }
    }

    protected fun GuiGraphicsExtractor.button(r: Rect, label: String, primary: Boolean = false, run: () -> Unit) {
        val on = hot(r)
        box(r, if (primary) { if (on) 0xFF99FCF0.toInt() else CYAN } else if (on) EDGE else HOVER)
        caption(label, r.x + 3, r.mid - 4, if (primary) FIELD else WHITE, r.w - 6, centered = true)
        hit(r) { run() }
    }

    protected fun GuiGraphicsExtractor.viewport(r: Rect, block: () -> Unit) {
        clip = r
        enableScissor(r.x, r.y, r.right, r.bottom)
        try { block() } finally { disableScissor(); clip = null }
    }
}
