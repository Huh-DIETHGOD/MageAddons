package mageaddons.ui

import java.util.Locale
import kotlin.math.roundToInt
import mageaddons.config.ConfigMenu
import mageaddons.config.Option
import mageaddons.config.Settings
import mageaddons.utils.Color
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox

/** Scalar controls edit the draft. Popups replace the page's hit regions until dismissed. */
internal abstract class OptionPanel(title: String) : PanelScreen(title) {
    protected abstract val values: Settings
    protected var editing: Option<*>? = null
        private set
    protected lateinit var field: EditBox
        private set
    private var invalid = false

    override fun init() {
        super.init()
        field = editBox("Value", 128)
        finishEditor()
    }

    protected fun GuiGraphicsExtractor.drawOption(opt: Option<*>, r: Rect) {
        box(r, if (hot(r)) HOVER else ROW)
        if (opt.changed(values, ConfigMenu.defaults)) fill(r.x, r.y + 3, r.x + 2, r.bottom - 3, CYAN)
        val tw = when (opt) {
            is Option.Toggle -> 32
            is Option.Number -> 56
            else -> minOf(106, r.w * 2 / 5)
        }
        val control = Rect(r.right - tw - 6, r.mid - 7, tw, 14)
        val tx = r.x + 7
        val room = control.x - tx - 5
        caption(opt.name, tx, if (opt.hint.isEmpty()) r.mid - 4 else r.mid - 9, WHITE, room)
        if (opt.hint.isNotEmpty()) caption(opt.hint, tx, r.mid + 2, MUTED, room, .8f)
        hit(r) {
            if (opt is Option.Toggle) opt.key.set(values, !opt.key.get(values))
            else openEditor(opt)
        }
        val x = control.x
        val top = r.mid - 4
        when (opt) {
            is Option.Rules<*> -> return
            is Option.Toggle -> {
                val on = opt.key.get(values)
                box(control, if (on) 0xFF267B73.toInt() else FIELD)
                val k = if (on) x + tw - 12 else x + 2
                fill(k, r.mid - 5, k + 10, r.mid + 5, if (on) CYAN else MUTED)
                caption(if (on) "✓" else "x", if (on) x else x + 12, top, if (on) WHITE else MUTED, tw - 12, centered = true)
            }
            is Option.Choice -> {
                box(control, FIELD)
                val value = opt.labels.getOrElse(opt.key.get(values)) { opt.labels.first() }
                caption(value, x + 5, top, CYAN, tw - 20)
                caption("v", control.right - 11, top, MUTED)
            }
            is Option.Number -> {
                box(control, FIELD)
                caption(opt.key.get(values).toString(), x + 5, top, CYAN)
            }
            is Option.Scale -> {
                val value = opt.key.get(values)
                val bar = Rect(x, control.y, tw - 32, 14)
                slider(bar, (value - opt.min) / (opt.max - opt.min), CYAN) { f ->
                    opt.key.set(values, ((opt.min + f * (opt.max - opt.min)) * 100).roundToInt() / 100f)
                }
                caption(String.format(Locale.ROOT, "%.2f", value), bar.right + 5, top, WHITE, 27, centered = true)
            }
            is Option.Message -> {
                box(control, FIELD)
                caption(opt.key.get(values), x + 4, top, CYAN, tw - 8)
            }
            is Option.Tint -> {
                val color = opt.key.get(values)
                box(control, FIELD)
                fill(x + 2, control.y + 2, x + 16, control.bottom - 2, color.rgb)
                caption(hex(color), x + 19, top, WHITE, tw - 21)
            }
        }
    }

    private fun GuiGraphicsExtractor.slider(r: Rect, fraction: Float, color: Int, change: (Float) -> Unit) {
        val knob = r.x + 2 + ((r.w - 4) * fraction.coerceIn(0f, 1f)).roundToInt()
        fill(r.x, r.mid - 2, r.right, r.mid + 2, FIELD)
        fill(r.x, r.mid - 2, knob, r.mid + 2, color)
        fill(knob - 2, r.mid - 5, knob + 2, r.mid + 5, WHITE)
        hit(r) {
            drag = { x, _ -> change(((x - r.x - 2).toFloat() / (r.w - 4)).coerceIn(0f, 1f)) }
            drag?.invoke(mx, my)
        }
    }

    private fun hex(c: Color) = String.format(Locale.ROOT, "#%08X", c.rgb)
    private fun colorValue(): Color? {
        val raw = field.value.trim().removePrefix("#")
        if (raw.length != 6 && raw.length != 8) return null
        val value = raw.toUIntOrNull(16)?.toInt() ?: return null
        return Color(value ushr 16 and 255, value ushr 8 and 255, value and 255, if (raw.length == 8) value ushr 24 else 255)
    }

    private fun openEditor(opt: Option<*>) {
        invalid = false
        editing = opt
        field.value = when (opt) {
            is Option.Tint -> hex(opt.key.get(values))
            is Option.Choice -> ""
            else -> opt.key.get(values).toString()
        }
        field.isFocused = opt !is Option.Choice
        field.moveCursorToEnd(false)
        field.setHighlightPos(0)
    }

    protected fun finishEditor() {
        field.isFocused = false
        editing = null
        invalid = false
    }

    protected fun acceptEditor() {
        val text = field.value.trim()
        invalid = true
        when (val opt = editing) {
            is Option.Message -> opt.key.set(values, field.value)
            is Option.Number -> opt.key.set(values, text.toIntOrNull()?.takeIf { it in 0..opt.max } ?: return)
            is Option.Scale -> opt.key.set(values, text.toFloatOrNull()?.takeIf { it in opt.min..opt.max } ?: return)
            is Option.Tint -> opt.key.set(values, colorValue() ?: return)
            else -> return
        }
        finishEditor()
    }

    protected fun GuiGraphicsExtractor.drawEditor(opt: Option<*>) {
        nextStratum()
        hits.clear()
        fill(0, 0, width, height, 0xAC060810.toInt())
        val h = when (opt) {
            is Option.Choice -> 33 + opt.labels.size * 19
            is Option.Tint -> 149
            else -> 86
        }
        val w = minOf(236, width - 20)
        val p = Rect((width - w) / 2, (height - h) / 2, w, h)
        box(p, HEADER)
        outline(p.x, p.y, p.w, p.h, EDGE)
        caption(opt.name, p.x + 10, p.y + 9, GOLD)
        button(Rect(p.right - 22, p.y + 5, 16, 14), "x") { finishEditor() }
        if (opt is Option.Choice) {
            opt.labels.forEachIndexed { i, value ->
                button(Rect(p.x + 8, p.y + 24 + i * 19, w - 16, 17), value, opt.key.get(values) == i) {
                    opt.key.set(values, i)
                    finishEditor()
                }
            }
            return
        }
        val r = Rect(p.x + 10, p.y + 23, w - 20, 17)
        box(r, FIELD)
        outline(r.x, r.y, r.w, r.h, if (invalid) 0xFFFF6977.toInt() else CYAN)
        field.setRectangle(r.w - 10, 10, r.x + 5, r.mid - 4)
        field.extractRenderState(this)
        hit(r) { field.isFocused = true }
        val hint = when (opt) {
            is Option.Tint -> "#AARRGGBB or #RRGGBB"
            is Option.Scale -> "${opt.min} to ${opt.max}"
            is Option.Number -> "0 to ${opt.max}"
            else -> "Local notification text"
        }
        caption((if (invalid) "Invalid value  " else "") + hint, r.x, r.bottom + 5,
            if (invalid) 0xFFFF8890.toInt() else MUTED, r.w)
        if (opt is Option.Tint) {
            val color = colorValue() ?: opt.key.get(values)
            val channels = intArrayOf(color.red, color.green, color.blue, color.alpha)
            val tints = intArrayOf(0xFFFF7178.toInt(), 0xFF7FE0AB.toInt(), 0xFF73AFFF.toInt(), WHITE)
            for (i in channels.indices) {
                val y = p.y + 56 + 16 * i
                caption("RGBA"[i].toString(), r.x, y + 3, tints[i])
                slider(Rect(r.x + 14, y, r.w - 62, 14), channels[i] / 255f, tints[i]) { f ->
                    channels[i] = (f * 255).roundToInt()
                    field.value = hex(Color(channels[0], channels[1], channels[2], channels[3]))
                    invalid = false
                }
                caption(channels[i].toString(), r.right - 46, y + 3, WHITE, 27, centered = true)
            }
            fill(r.right - 19, p.y + 57, r.right, p.y + 118, color.rgb)
        }
        button(Rect(p.right - 124, p.bottom - 23, 54, 15), "Cancel") { finishEditor() }
        button(Rect(p.right - 64, p.bottom - 23, 54, 15), "Apply", true) { acceptEditor() }
    }
}
