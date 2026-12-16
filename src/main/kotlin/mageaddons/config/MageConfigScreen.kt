package mageaddons.config

import com.mojang.blaze3d.platform.InputConstants
import mageaddons.features.QOL.Autofisher
import mageaddons.features.dungeon.BlessingDisplay
import mageaddons.features.dungeon.DungeonBlockVisuals
import mageaddons.utils.Color
import mageaddons.utils.RenderUtils.at
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.PreeditEvent
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

private val PANEL = 0xFF141720.toInt()
private val HEADER = 0xFF212531.toInt()
private val EDGE = 0xFF41485D.toInt()
private val FIELD = 0xFF0E111A.toInt()
private val ROW = 0xFF242935.toInt()
private val HOVER = 0xFF303848.toInt()
private val ACTIVE = 0xFF20474E.toInt()
private val CYAN = 0xFF6DE6DE.toInt()
private val GOLD = 0xFFFFCF74.toInt()
private val WHITE = 0xFFF0F3FA.toInt()
private val MUTED = 0xFFA6B0C6.toInt()

private data class Rect(val x: Int, val y: Int, val w: Int, val h: Int) {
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

/** Frame geometry is shared by drawing and hit testing, including scrolled and clipped rows. */
class MageConfigScreen(
    private val parent: Screen?, original: Settings, initial: Section
) : Screen(Component.literal("MageAddons")) {
    private val draft = ConfigDraft(original)
    private val values = draft.values
    private var selected = initial
    private var expanded = true
    private var results = ConfigMenu.sections
    private var menuScroll = 0
    private var scroll = 0
    private var menuLimit = 0
    private var limit = 0
    private var editing: Option<*>? = null
    private var preview = false
    private var reloaded = false
    private var invalid = false
    private var drag: ((Int, Int) -> Unit)? = null
    private lateinit var search: EditBox
    private lateinit var field: EditBox
    private var mx = 0
    private var my = 0
    private var clip: Rect? = null
    private val hits = mutableListOf<Pair<Rect, () -> Unit>>()
    private val frame get() = Rect((width - minOf(width - 16, 604)) / 2,
        (height - minOf(height - 14, 383)) / 2, minOf(width - 16, 604), minOf(height - 14, 383))
    private val divider get() = frame.x + (frame.w / 4).coerceIn(94, 132)
    private val main get() = Rect(divider + 5, frame.y + 49, frame.right - divider - 12, frame.h - 76)
    private val nav get() = Rect(frame.x + 4, main.y, divider - frame.x - 8, main.h)
    private val rowHeight get() = if (height < 280) 26 else 30
    private val navHeight get() = if (height < 280) 14 else 17

    override fun init() {
        val query = if (::search.isInitialized) search.value else ""
        search = editBox("Search", 60)
        search.setResponder {
            results = ConfigMenu.search(it)
            if (selected !in results && results.isNotEmpty()) selected = results.keys.first()
            if (it.isNotBlank()) expanded = true
            menuScroll = 0
            scroll = 0
        }
        search.value = query
        field = editBox("Value", 128)
        editing = null
        drag = null
        hits.clear()
    }

    private fun editBox(label: String, length: Int) = EditBox(font, Component.literal(label)).apply {
        setBordered(false)
        setTextShadow(false)
        setTextColor(WHITE)
        setMaxLength(length)
    }

    private fun hot(r: Rect) = r.has(mx, my) && clip?.has(mx, my) != false

    private fun hit(r: Rect, action: () -> Unit) {
        val visible = clip?.intersect(r) ?: r
        if (visible.w > 0 && visible.h > 0) hits += visible to action
    }

    private fun GuiGraphicsExtractor.box(r: Rect, color: Int) = fill(r.x, r.y, r.right, r.bottom, color)

    private fun GuiGraphicsExtractor.caption(
        text: String, x: Int, y: Int, color: Int, maxWidth: Int = 500, scale: Float = 1f
    ) {
        if (maxWidth < 5 || text.isEmpty()) return
        val fit = minOf(scale, maxWidth.toFloat() / font.width(text).coerceAtLeast(1)).coerceAtLeast(.75f)
        val shown = if (font.width(text) * fit <= maxWidth) text else
            font.plainSubstrByWidth(text, (maxWidth / fit).toInt() - 9) + "..."
        at(x.toFloat(), y.toFloat(), fit) { text(font, shown, 0, 0, color, false) }
    }

    private fun GuiGraphicsExtractor.button(r: Rect, label: String, primary: Boolean = false, run: () -> Unit) {
        val on = hot(r)
        box(r, if (primary) { if (on) 0xFF99FCF0.toInt() else CYAN } else if (on) EDGE else HOVER)
        val length = minOf(r.w - 6, font.width(label))
        caption(label, r.x + (r.w - length) / 2, r.mid - 4, if (primary) FIELD else WHITE, r.w - 5)
        hit(r) { run() }
    }

    private fun GuiGraphicsExtractor.viewport(r: Rect, block: () -> Unit) {
        clip = r
        enableScissor(r.x, r.y, r.right, r.bottom)
        try { block() } finally { disableScissor(); clip = null }
    }

    override fun extractBackground(gui: GuiGraphicsExtractor) {
        // Keep the hotbar, map and other mods' HUDs sharp while positioning the panel.
        if (!preview || minecraft.level == null) super.extractBackground(gui)
    }

    override fun extractRenderState(gui: GuiGraphicsExtractor): Unit = with(gui) {
        super.extractRenderState(gui)
        hits.clear()
        mx = mouseX()
        my = mouseY()
        if (preview) {
            drawPreview()
            return@with
        }
        val f = frame
        fill(f.x - 2, f.y - 2, f.right + 2, f.bottom + 2, 0xA0000000.toInt())
        box(f, PANEL)
        outline(f.x, f.y, f.w, f.h, EDGE)
        fill(f.x + 1, f.y + 1, f.right - 1, f.y + 27, HEADER)
        fill(f.x + 1, f.y + 1, f.right - 1, f.y + 2, CYAN)
        caption("§lMage§rAddons", f.x + 10, f.y + 10, CYAN)
        val sr = Rect(f.right - minOf(172, f.w / 2) - 8, f.y + 6, minOf(172, f.w / 2), 16)
        box(sr, FIELD)
        outline(sr.x, sr.y, sr.w, sr.h, if (search.isFocused) CYAN else EDGE)
        outline(sr.x + 5, sr.y + 4, 6, 6, MUTED)
        fill(sr.x + 10, sr.y + 10, sr.x + 12, sr.y + 12, MUTED)
        search.setRectangle(sr.w - 32, 10, sr.x + 16, sr.y + 4)
        search.extractRenderState(this)
        if (search.value.isEmpty() && !search.isFocused) {
            caption("Search settings", sr.x + 16, sr.y + 4, MUTED, sr.w - 43)
            caption("Ctrl F", sr.right - 30, sr.y + 5, MUTED, 26, .8f)
        }
        hit(sr) { search.isFocused = true }
        if (search.value.isNotEmpty()) {
            caption("x", sr.right - 11, sr.y + 4, WHITE)
            hit(Rect(sr.right - 15, sr.y, 15, sr.h)) { search.value = "" }
        }
        fill(divider, f.y + 29, divider + 1, f.bottom - 26, EDGE)
        caption("Categories", nav.x + 6, f.y + 34, GOLD)
        val action = Rect(main.right - 75, f.y + 30, 72, 15)
        caption(if (results.isEmpty()) "Search" else selected.path, main.x + 4, f.y + 34, GOLD,
            main.w - if (selected == Section.BLESSING || selected == Section.BLOCKS) 79 else 10)
        if (results.isNotEmpty()) when (selected) {
            Section.BLESSING -> button(action, "Edit HUD") { preview = true }
            Section.BLOCKS -> button(action, "Reload JSON") {
                DungeonBlockVisuals.load()
                reloaded = true
            }
            else -> Unit
        }
        drawNav()
        drawOptions()
        val y = f.bottom - 24
        fill(f.x + 1, y, f.right - 1, f.bottom - 1, HEADER)
        caption(if (draft.changed) "Unsaved changes" else "Right-click to reset", f.x + 9, y + 8,
            if (draft.changed) GOLD else MUTED, f.w - 154)
        button(Rect(f.right - 142, y + 4, 61, 16), "Cancel") { minecraft.gui.setScreen(parent) }
        button(Rect(f.right - 76, y + 4, 68, 16), "Save", true) { save() }
        editing?.let { drawEditor(it) }
    }

    private fun GuiGraphicsExtractor.drawNav() {
        val groups = results.keys
        val dungeon = groups.any { it.dungeon }
        val pages = groups.filter { !it.dungeon || expanded }
        val total = (pages.size + if (dungeon) 1 else 0) * navHeight
        menuLimit = (total - nav.h).coerceAtLeast(0)
        menuScroll = menuScroll.coerceIn(0, menuLimit)
        var y = nav.y - menuScroll
        viewport(nav) {
            if (dungeon) {
                val head = Rect(nav.x, y, nav.w - 5, navHeight)
                if (hot(head)) box(head, HOVER)
                caption(if (expanded) "-" else "+", nav.x + 5, head.mid - 4, CYAN)
                caption("Dungeon", nav.x + 16, head.mid - 4, WHITE)
                hit(head) { expanded = !expanded }
                y += navHeight
            }
            for (page in pages) {
                val r = Rect(nav.x, y, nav.w - 5, navHeight)
                val on = page == selected
                if (on || hot(r)) box(r, if (on) ACTIVE else HOVER)
                if (page.dungeon) fill(r.x + 7, y, r.x + 8, r.bottom, if (on) CYAN else EDGE)
                if (on) fill(r.x, y, r.x + 2, r.bottom, CYAN)
                val indent = if (page.dungeon) 16 else 5
                caption(page.label, r.x + indent, r.mid - 4, if (on) CYAN else if (page.dungeon) MUTED else WHITE, r.w - indent - 2)
                hit(r) { selected = page; scroll = 0 }
                y += navHeight
            }
        }
        scrollbar(nav, menuScroll, menuLimit) { menuScroll = it }
    }

    private fun GuiGraphicsExtractor.scrollbar(area: Rect, offset: Int, max: Int, change: (Int) -> Unit) {
        if (max <= 0) return
        val thumb = (area.h * area.h / (area.h + max)).coerceAtLeast(12)
        val travel = (area.h - thumb).coerceAtLeast(1)
        val top = area.y + offset * travel / max
        fill(area.right - 3, area.y, area.right, area.bottom, FIELD)
        fill(area.right - 3, top, area.right, top + thumb, EDGE)
        hit(Rect(area.right - 5, area.y, 6, area.h)) {
            val anchor = if (my in top until top + thumb) my - top else thumb / 2
            drag = { _, y -> change(((y - area.y - anchor) * max / travel).coerceIn(0, max)) }
            drag?.invoke(mx, my)
        }
    }

    private fun GuiGraphicsExtractor.drawOptions() {
        val options = results[selected].orEmpty()
        if (options.isEmpty()) caption("No matching settings", main.x + 7, main.y + 10, MUTED)
        val blocks = selected == Section.BLOCKS && options.isNotEmpty()
        limit = (options.size * rowHeight + (if (blocks) 112 else 0) - main.h).coerceAtLeast(0)
        scroll = scroll.coerceIn(0, limit)
        viewport(main) {
            options.forEachIndexed { index, opt ->
                val r = Rect(main.x, main.y + index * rowHeight - scroll, main.w - 6, rowHeight - 2)
                if (r.bottom > main.y && r.y < main.bottom) drawOption(opt, r)
            }
            if (blocks) drawBlockStatus(main.y + rowHeight - scroll)
        }
        scrollbar(main, scroll, limit) { scroll = it }
    }

    private fun GuiGraphicsExtractor.drawBlockStatus(y: Int) {
        val script = DungeonBlockVisuals
        val x = main.x + 7
        val w = main.w - 20
        val error = script.error
        val state = when {
            script.floor == null -> "Inactive outside The Catacombs"
            error != null -> "Inactive · Invalid JSON"
            values.dungeonBlockVisuals != Config.dungeonBlockVisuals -> "Save to apply changes"
            !values.dungeonBlockVisuals -> "Off"
            else -> "${script.floor?.displayName} · ${script.activeCount} rules on this floor"
        }
        box(Rect(main.x, y, main.w - 6, 53), ROW)
        caption("Local rules", x, y + 6, GOLD, w)
        caption("config/${script.FILE}", x, y + 20, WHITE, w)
        val message = error ?: (if (reloaded) "Reloaded" else "Loaded") + " · ${script.count} enabled rules"
        caption(message, x, y + 36, if (error == null) CYAN else 0xFFFF8890.toInt(), w)
        caption(state, x, y + 61, if (script.activeCount > 0) CYAN else GOLD, w)
        caption("Local only. Collision and targeting stay the same.", x, y + 77, MUTED, w, .85f)
        val level = minecraft.level
        val hit = minecraft.hitResult as? BlockHitResult
        val pos = hit?.takeIf { it.type == HitResult.Type.BLOCK && script.floor != null }?.blockPos
        val chunk = pos?.let { level?.chunkSource?.getChunkNow(it.x shr 4, it.z shr 4) }
        if (pos != null && chunk != null) {
            val id = BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(pos).block)
            caption("$id  [${pos.x}, ${pos.y}, ${pos.z}]", x, y + 92, CYAN, w, .85f)
        } else {
            caption("Aim at a dungeon block to see its ID and position.", x, y + 92, MUTED, w, .85f)
        }
    }

    private fun GuiGraphicsExtractor.drawOption(opt: Option<*>, r: Rect) {
        if (opt.key == Settings::dungeonBlockVisuals && DungeonBlockVisuals.floor == null) {
            box(r, ROW)
            caption(opt.name, r.x + 7, r.mid - 9, WHITE, r.w - 70)
            val saved = values.dungeonBlockVisuals
            caption(if (saved) "Saved for your next dungeon." else "Enter The Catacombs to enable.",
                r.x + 7, r.mid + 2, MUTED, r.w - 70, .8f)
            if (saved) button(Rect(r.right - 58, r.mid - 7, 52, 14), "Disable") {
                values.dungeonBlockVisuals = false
            } else caption("Locked", r.right - 41, r.mid - 4, MUTED)
            return
        }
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
            is Option.Toggle -> {
                val on = opt.key.get(values)
                box(control, if (on) 0xFF267B73.toInt() else FIELD)
                val k = if (on) x + tw - 12 else x + 2
                fill(k, r.mid - 5, k + 10, r.mid + 5, if (on) CYAN else MUTED)
                caption(if (on) "✓" else "x", if (on) x + 4 else x + tw - 11, top, if (on) WHITE else MUTED)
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
                caption(String.format(Locale.ROOT, "%.2f", value), bar.right + 5, top, WHITE)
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

    private fun finishEditor() {
        field.isFocused = false
        editing = null
        invalid = false
    }

    private fun acceptEditor() {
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

    private fun GuiGraphicsExtractor.drawEditor(opt: Option<*>) {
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
        field.setRectangle(r.w - 10, 10, r.x + 5, r.y + 5)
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
                caption(channels[i].toString(), r.right - 43, y + 3, WHITE)
            }
            fill(r.right - 19, p.y + 57, r.right, p.y + 118, color.rgb)
        }
        button(Rect(p.right - 124, p.bottom - 23, 54, 15), "Cancel") { finishEditor() }
        button(Rect(p.right - 64, p.bottom - 23, 54, 15), "Apply", true) { acceptEditor() }
    }

    private fun GuiGraphicsExtractor.drawPreview() {
        val rows = BlessingDisplay.preview(values)
        val (w, h) = BlessingDisplay.bounds(rows)
        val scale = minOf(values.blessingScale, width.toFloat() / w, height.toFloat() / h)
        val maxX = (width - ceil(w * scale).toInt()).coerceAtLeast(0)
        val maxY = (height - ceil(h * scale).toInt()).coerceAtLeast(0)
        val x = values.blessingX.coerceIn(0, maxX)
        val y = values.blessingY.coerceIn(0, maxY)
        if (rows.isEmpty()) {
            caption("Enable a blessing row or bonus first.", 12, 16, WHITE, width - 24)
        } else {
            val panel = Rect(x, y, width - maxX, height - maxY)
            BlessingDisplay.draw(this, values, rows, x, y, scale)
            outline(x, y, panel.w, panel.h, CYAN)
            hit(panel) {
                val dx = mx - x
                val dy = my - y
                drag = { px, py ->
                    values.blessingX = (px - dx).coerceIn(0, maxX)
                    values.blessingY = (py - dy).coerceIn(0, maxY)
                }
            }
        }
        val bar = if (y + height - maxY > height - 28) 4 else height - 25
        val state = if (BlessingDisplay.blessings.isEmpty()) "Sample F7" else "Live"
        fill(4, bar, width - 4, bar + 21, HEADER)
        caption("$state   Drag to move · Scroll to resize", 10, bar + 7, WHITE, width - 122)
        caption(String.format(Locale.ROOT, "%.2fx", scale), width - 104, bar + 7, CYAN)
        button(Rect(width - 69, bar + 3, 60, 15), "Done", true) { preview = false }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        mx = event.x().toInt()
        my = event.y().toInt()
        if (event.isLeftMouse && editing == null && !preview && search.isMouseOver(event.x(), event.y())) {
            search.isFocused = true
            return search.mouseClicked(event, doubleClick)
        }
        search.isFocused = false
        if (event.isLeftMouse && editing != null && editing !is Option.Choice && field.isMouseOver(event.x(), event.y())) {
            field.isFocused = true
            return field.mouseClicked(event, doubleClick)
        }
        val hit = hits.lastOrNull { it.first.has(mx, my) } ?: return true
        if (event.isRightMouse) {
            if (editing == null && !preview && main.has(mx, my) && mx < main.right - 6) {
                results[selected]?.getOrNull((my - main.y + scroll) / rowHeight)?.copy(ConfigMenu.defaults, values)
            }
        } else if (event.isLeftMouse) hit.second()
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        drag?.invoke(event.x().toInt(), event.y().toInt())
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        drag = null
        return true
    }

    override fun mouseScrolled(x: Double, y: Double, horizontal: Double, vertical: Double): Boolean {
        if (editing != null) return true
        if (preview) {
            values.blessingScale = ((values.blessingScale * 20 + vertical).roundToInt() / 20f).coerceIn(.1f, 4f)
        } else if (x < divider) {
            menuScroll = (menuScroll - (vertical * navHeight * 2).roundToInt()).coerceIn(0, menuLimit)
        } else scroll = (scroll - (vertical * rowHeight).roundToInt()).coerceIn(0, limit)
        return true
    }

    private fun activeField() = when {
        editing != null && field.isFocused -> field
        search.isFocused -> search
        else -> null
    }
    override fun charTyped(event: CharacterEvent) = activeField()?.charTyped(event) ?: false
    override fun preeditUpdated(event: PreeditEvent?) = activeField()?.preeditUpdated(event) ?: false

    override fun keyPressed(event: KeyEvent): Boolean {
        if (event.isEscape) {
            when {
                preview -> preview = false
                editing != null -> finishEditor()
                search.value.isNotEmpty() -> search.value = ""
                else -> onClose()
            }
            return true
        }
        if (preview) return true
        if (event.isConfirmation) {
            if (editing != null) acceptEditor() else search.isFocused = false
            return true
        }
        if (editing == null && event.hasControlDownWithQuirk() && event.key() == InputConstants.KEY_F) {
            search.isFocused = true
            search.moveCursorToEnd(false)
            search.setHighlightPos(0)
            return true
        }
        activeField()?.let { return it.keyPressed(event) }
        if (editing == null && (event.isUp || event.isDown)) {
            scroll = (scroll + if (event.isUp) -rowHeight else rowHeight).coerceIn(0, limit)
            return true
        }
        return super.keyPressed(event)
    }

    private fun save() {
        if (draft.changed) {
            val wasFishing = Config.autofisher
            val oldVisuals = Config.dungeonBlockVisuals
            if (!oldVisuals && DungeonBlockVisuals.floor == null) values.dungeonBlockVisuals = false
            draft.apply()
            if (oldVisuals != Config.dungeonBlockVisuals) DungeonBlockVisuals.refresh()
            if (wasFishing != Config.autofisher) Autofisher.syncFromConfig()
            BlessingDisplay.refresh()
            Settings.save()
        }
        minecraft.gui.setScreen(parent)
    }

    override fun onClose() = save()
}
