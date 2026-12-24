package mageaddons.ui

import com.mojang.blaze3d.platform.InputConstants
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt
import mageaddons.client.applySettings
import mageaddons.config.*
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.PreeditEvent
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

/** Frame geometry is shared by drawing and hit testing, including scrolled and clipped rows. */
internal class MageConfigScreen(
    private val parent: Screen?, original: Settings, initial: Section
) : OptionPanel("MageAddons") {
    private val draft = ConfigDraft(original)
    override val values = draft.values
    private var selected = initial
    private var expanded = true
    private var results = ConfigMenu.sections
    private var menuScroll = 0
    private var scroll = 0
    private var scrollFraction = 0.0
    private var menuLimit = 0
    private var limit = 0
    private var preview = false
    private var reloaded = false
    private var revealRule: Int? = null
    private val actionPages = setOf(Section.MAP, Section.P5, Section.TERMINALS, Section.LEAP, Section.BLESSING, Section.BLOCKS, Section.SUBTITLES, Section.QOL, Section.HOTKEYS)
    private lateinit var search: EditBox
    private val frame get() = Rect((width - minOf(width - 16, 604)) / 2,
        (height - minOf(height - 14, 383)) / 2, minOf(width - 16, 604), minOf(height - 14, 383))
    private val divider get() = frame.x + (frame.w / 4).coerceIn(94, 132)
    private val available get() = frame.h - 76
    private val rowHeight get() = rowStep(available, if (height < 280) 25 else 29)
    private val navHeight get() = rowStep(available, if (height < 280) 15 else 17)
    private val main get() = Rect(divider + 5, frame.y + 49, frame.right - divider - 12, available / rowHeight * rowHeight)
    private val nav get() = Rect(frame.x + 4, main.y, divider - frame.x - 8, available / navHeight * navHeight)

    private fun snap(pixels: Int, step: Int) = (pixels.toFloat() / step).roundToInt() * step

    override fun init() {
        super.init()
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
        if (query.isBlank()) {
            menuScroll = ((selected.ordinal + 2) * navHeight - nav.h).coerceAtLeast(0)
        }
    }

    override fun extractBackground(gui: GuiGraphicsExtractor) {
        // Keep the hotbar, map and other mods' HUDs sharp while positioning the panel.
        if (!preview || minecraft.level == null) super.extractBackground(gui)
    }

    override fun extractRenderState(gui: GuiGraphicsExtractor): Unit = with(gui) {
        super.extractRenderState(gui)
        begin(gui)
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
            caption("Ctrl F", sr.right - 30, sr.y + 4, MUTED, 26, .8f)
        }
        hit(sr) { search.isFocused = true }
        if (search.value.isNotEmpty()) {
            caption("x", sr.right - 11, sr.y + 4, WHITE)
            hit(Rect(sr.right - 15, sr.y, 15, sr.h)) { search.value = "" }
        }
        fill(divider, f.y + 29, divider + 1, f.bottom - 26, EDGE)
        caption("Categories", nav.x + 6, f.y + 34, GOLD)
        val action = Rect(main.right - 78, f.y + 30, 72, 16)
        caption(if (results.isEmpty()) "Search" else selected.path, main.x + 7, action.mid - 4, GOLD,
            main.w - if (selected in actionPages) 91 else 14)
        if (results.isNotEmpty()) when (selected) {
            Section.P5, Section.TERMINALS, Section.LEAP -> button(action, "Preview") {
                minecraft.gui.setScreen(DungeonPreview(this@MageConfigScreen, values, selected))
            }
            Section.MAP -> button(action, "Reset HUD") {
                values.mapScale = ConfigMenu.defaults.mapScale
                values.mapX = ConfigMenu.defaults.mapX
                values.mapY = ConfigMenu.defaults.mapY
            }
            Section.BLESSING -> button(action, "Edit HUD") { preview = true }
            Section.SUBTITLES -> button(action, "+ Add rule", true) { editRule(null) }
            Section.QOL -> button(action, "Hotkeys") {
                search.value = ""
                selected = Section.HOTKEYS
                menuScroll = menuLimit
            }
            Section.HOTKEYS -> button(action, "+ Add key", true) { editHotkey(null) }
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
        val hint = when {
            selected == Section.HOTKEYS && !values.hotkeysEnabled -> "Hotkeys off · Enable above"
            draft.changed -> "Unsaved changes"
            else -> "Right-click to reset"
        }
        caption(hint, f.x + 9, y + 8,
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
        menuScroll = snap(menuScroll, navHeight).coerceIn(0, menuLimit)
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
                val nested = page.dungeon || page == Section.HOTKEYS
                if (nested) fill(r.x + 7, y, r.x + 8, r.bottom, if (on) CYAN else EDGE)
                if (on) fill(r.x, y, r.x + 2, r.bottom, CYAN)
                val indent = if (nested) 16 else 5
                val label = if (page == Section.HOTKEYS) "Hotkeys" else page.label
                val tint = if (on) CYAN else if (nested) MUTED else WHITE
                caption(label, r.x + indent, r.mid - 4, tint, r.w - indent - 2)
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
        val rules = (options.lastOrNull() as? Option.Rules<*>)?.key?.get(values)
        val extra = when {
            blocks -> 112
            rules == null -> 0
            rules.isEmpty() -> 58 - rowHeight
            else -> (rules.size - 1) * rowHeight
        }
        limit = (options.size * rowHeight + extra - main.h).coerceAtLeast(0)
        revealRule?.let {
            val index = options.indexOfFirst { option -> option is Option.Rules<*> }
            if (index >= 0) scroll = ((index + it + 1) * rowHeight - main.h).coerceAtLeast(0)
            revealRule = null
        }
        scroll = snap(scroll, rowHeight).coerceIn(0, limit)
        viewport(main) {
            options.forEachIndexed { index, opt ->
                val r = Rect(main.x, main.y + index * rowHeight - scroll, main.w - 6, rowHeight - 2)
                if (opt is Option.Hotkeys) drawHotkeys(r)
                else if (opt is Option.Subtitles) drawRules(r)
                else if (r.bottom > main.y && r.y < main.bottom) drawRow(opt, r)
            }
            if (blocks) drawBlockStatus(main.y + rowHeight - scroll)
        }
        scrollbar(main, scroll, limit) { scroll = it }
    }

    private fun <T : Any> updateRule(key: Key<List<T>>, index: Int?, rule: T?) {
        val list = key.get(values).toMutableList()
        when {
            index == null && rule != null -> list.add(rule)
            index != null && rule != null -> list[index] = rule
            index != null -> list.removeAt(index)
        }
        key.set(values, list.toList())
        revealRule = index ?: list.lastIndex
    }

    private fun editHotkey(index: Int?, enable: Boolean = false) {
        minecraft.gui.setScreen(HotkeyEditor(this, values.hotkeys, index, enable) { rule ->
            updateRule(Settings::hotkeys, index, rule)
        })
    }

    private fun GuiGraphicsExtractor.drawHotkeys(area: Rect) {
        val list = values.hotkeys
        if (list.isEmpty()) {
            caption("No hotkeys yet", area.x + 7, area.y + 10, GOLD)
            caption("Bind one key or combination to a command.", area.x + 7, area.y + 25, MUTED, area.w - 12, .85f)
            button(Rect(area.x + 7, area.y + 39, 92, 15), "Create hotkey") { editHotkey(null) }
        }
        val labels = list.map { it.chord.label() }
        val keyWidth = ((labels.maxOfOrNull { font.width(it) } ?: 0) + 12).coerceIn(26, maxOf(26, area.w / 3))
        list.forEachIndexed { i, rule ->
            val r = area.copy(y = area.y + i * rowHeight)
            if (r.bottom <= main.y || r.y >= main.bottom) return@forEachIndexed
            box(r, if (hot(r)) HOVER else ROW)
            hit(r) { editHotkey(i) }
            val key = labels[i]
            val badge = Rect(r.x + 6, r.mid - 8, keyWidth, 16)
            box(badge, FIELD)
            caption(key, badge.x + 3, badge.mid - 4, if (rule.enabled) CYAN else MUTED, keyWidth - 6, centered = true)
            val x = badge.right + 7
            val room = r.right - x - 92
            caption(rule.title, x, r.mid - 9, if (rule.enabled) WHITE else MUTED, room)
            val detail = when {
                rule.name.isBlank() -> rule.scope.label
                room < 90 -> rule.command
                else -> "${rule.command} · ${rule.scope.label}"
            }
            caption(detail, x, r.mid + 2, MUTED, room, .8f)
            button(Rect(r.right - 84, r.mid - 7, 34, 14), if (rule.enabled) "On" else "Off", rule.enabled) {
                val next = rule.copy(enabled = !rule.enabled)
                if (next.conflict(list, i) != null) editHotkey(i, enable = true)
                else values.hotkeys = list.toMutableList().apply { set(i, next) }
            }
            button(Rect(r.right - 46, r.mid - 7, 40, 14), "Edit") { editHotkey(i) }
        }
    }

    private fun editRule(index: Int?) {
        minecraft.gui.setScreen(SubtitleEditor(this, index?.let { values.subtitleRules[it] }) { rule ->
            if (rule != null && values.subtitleRules.isEmpty()) values.chatSubtitles = true
            updateRule(Settings::subtitleRules, index, rule)
        })
    }

    private fun GuiGraphicsExtractor.drawRules(area: Rect) {
        val list = values.subtitleRules
        if (list.isEmpty()) {
            caption("No rules yet", area.x + 7, area.y + 10, GOLD)
            caption("Add a keyword to turn a chat line into a subtitle.", area.x + 7, area.y + 25, MUTED, area.w - 12, .85f)
            button(Rect(area.x + 7, area.y + 39, 92, 15), "Create rule") { editRule(null) }
        }
        list.forEachIndexed { i, rule ->
            val r = area.copy(y = area.y + i * rowHeight)
            if (r.bottom <= main.y || r.y >= main.bottom) return@forEachIndexed
            box(r, if (hot(r)) HOVER else ROW)
            val space = r.w - 115
            caption("${i + 1}. ${rule.trigger}", r.x + 6, r.mid - 9, if (rule.enabled) WHITE else MUTED, space)
            caption("${rule.match.label} · ${rule.holdMs / 1000f}s · ${rule.source.label}",
                r.x + 6, r.mid + 2, MUTED, space, .8f)
            hit(r) { editRule(i) }
            if (i > 0) button(Rect(r.right - 103, r.mid - 7, 15, 14), "↑") {
                values.subtitleRules = list.toMutableList().apply { add(i - 1, removeAt(i)) }
            }
            button(Rect(r.right - 84, r.mid - 7, 34, 14), if (rule.enabled) "On" else "Off", rule.enabled) {
                values.subtitleRules = list.toMutableList().apply { set(i, rule.copy(enabled = !rule.enabled)) }
            }
            button(Rect(r.right - 46, r.mid - 7, 40, 14), "Edit") { editRule(i) }
        }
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

    private fun GuiGraphicsExtractor.drawRow(opt: Option<*>, r: Rect) {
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
        drawOption(opt, r)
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
                results[selected]?.getOrNull((my - main.y + scroll) / rowHeight)
                    ?.takeUnless { it is Option.Rules<*> }?.copy(ConfigMenu.defaults, values)
            }
        } else if (event.isLeftMouse) hit.second()
        return true
    }

    override fun mouseScrolled(x: Double, y: Double, horizontal: Double, vertical: Double): Boolean {
        if (editing != null) return true
        if (preview) {
            values.blessingScale = ((values.blessingScale * 20 + vertical).roundToInt() / 20f).coerceIn(.1f, 4f)
        } else if (x < divider) {
            menuScroll = wheel(menuScroll, vertical, navHeight, menuLimit)
        } else scroll = wheel(scroll, vertical, rowHeight, limit)
        return true
    }

    private fun wheel(offset: Int, delta: Double, step: Int, limit: Int): Int {
        if (delta == 0.0) return offset
        if (scrollFraction * delta < 0) scrollFraction = 0.0
        scrollFraction += delta
        val rows = scrollFraction.toInt()
        scrollFraction -= rows
        return (offset - rows * step).coerceIn(0, limit)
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
        applySettings(draft)
        minecraft.gui.setScreen(parent)
    }

    override fun onClose() = save()
}
