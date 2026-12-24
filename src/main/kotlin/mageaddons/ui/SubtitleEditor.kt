package mageaddons.ui

import com.mojang.blaze3d.platform.InputConstants
import java.util.Locale
import kotlin.math.roundToInt
import mageaddons.features.dungeon.subtitles.CaptionBounds
import mageaddons.features.dungeon.subtitles.ChatSource
import mageaddons.features.dungeon.subtitles.SubtitleCaption
import mageaddons.features.dungeon.subtitles.SubtitleMatch
import mageaddons.features.dungeon.subtitles.SubtitleRule
import mageaddons.utils.Location
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import net.minecraft.util.Util

/** Edits a copy. Only Apply (or confirmed deletion) changes the parent screen's draft. */
internal class SubtitleEditor(
    parent: Screen, private val original: SubtitleRule?, private val commit: (SubtitleRule?) -> Unit
) : RuleEditor("Chat Subtitles", parent) {
    private var rule = original ?: SubtitleRule()
    private lateinit var trigger: EditBox
    private lateinit var subtitle: EditBox
    private lateinit var times: List<EditBox>
    private var display = false
    private var placing = false
    private var confirming = false
    private var error = ""
    private var replay: Long? = null
    private var bounds: CaptionBounds? = null
    private var cached: SubtitleCaption? = null
    private val frame get() = Rect((width - minOf(width - 16, 452)) / 2, (height - minOf(height - 12, 246)) / 2,
        minOf(width - 16, 452), minOf(height - 12, 246))
    private val palette = intArrayOf(0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF)
    private val timeNames = listOf("Hold", "Fade in", "Fade out", "Cooldown")

    override fun init() {
        super.init()
        if (!::trigger.isInitialized) {
            trigger = input("Trigger", rule.trigger, 256)
            subtitle = input("Subtitle", rule.text, 512)
            times = listOf(rule.holdMs, rule.fadeInMs, rule.fadeOutMs, rule.cooldownMs).mapIndexed { i, ms ->
                input(timeNames[i], (ms / 1000f).toString(), 7)
            }
            select(trigger)
        }
    }

    private fun input(name: String, initial: String, length: Int) = object : EditBox(font, Component.literal(name)) {
        override fun insertText(value: String) {
            super.insertText(value.replace('§', '&').replace("\r", "").replace("\n", "\\n"))
        }
    }.apply {
        setBordered(false)
        setTextShadow(false)
        setTextColor(WHITE)
        setMaxLength(length)
        value = initial.replace('§', '&')
        setResponder { cached = null; error = "" }
    }

    private fun preview(): SubtitleCaption {
        val sample = trigger.value.ifBlank { "Wither Key" }
        return cached ?: SubtitleCaption(subtitle.value.ifBlank { "&6&l{message} &fready!" },
            sample, Location.currentDungeon?.displayName ?: "F7").also { cached = it }
    }

    private fun saveTimes(): Boolean {
        val values = times.mapIndexed { i, box ->
            val n = box.value.trim().replace(',', '.').toFloatOrNull()
            val range = when (i) { 0 -> .1f..60f; 3 -> 0f..600f; else -> 0f..10f }
            if (n == null || n !in range) {
                error = "${timeNames[i]} must be ${range.start} to ${range.endInclusive} seconds."
                display = true
                select(box)
                return false
            }
            (n * 1000).roundToInt()
        }
        rule = rule.copy(holdMs = values[0], fadeInMs = values[1], fadeOutMs = values[2], cooldownMs = values[3])
        return true
    }

    private fun applyRule() {
        if (!saveTimes()) return
        rule = rule.copy(trigger = trigger.value.trim(), text = subtitle.value)
        val problem = rule.validationError()
        if (problem != null) {
            error = problem
            display = false
            select(if (rule.trigger.isBlank()) trigger else subtitle)
            return
        }
        commit(rule)
        onClose()
    }

    override fun extractBackground(gui: GuiGraphicsExtractor) {
        if (!placing || minecraft.level == null) super.extractBackground(gui)
    }

    override fun extractRenderState(gui: GuiGraphicsExtractor): Unit = with(gui) {
        begin(gui)
        if (placing) {
            placePreview()
            return@with
        }
        val f = frame
        val x = f.x + 10
        val right = f.right - 10
        val w = right - x
        fill(f.x - 2, f.y - 2, f.right + 2, f.bottom + 2, 0xA0000000.toInt())
        fill(f.x, f.y, f.right, f.bottom, PANEL)
        fill(f.x, f.y, f.right, f.y + 25, HEADER)
        outline(f.x, f.y, f.w, f.h, EDGE)
        fill(f.x + 1, f.y + 1, f.right - 1, f.y + 2, CYAN)
        caption(if (original == null) "New chat subtitle" else "Edit chat subtitle", x, f.y + 9, GOLD, w - 138)
        button(Rect(right - 129, f.y + 6, 62, 14), "Message", !display) { display = false; select(null) }
        button(Rect(right - 64, f.y + 6, 64, 14), "Display", display) { display = true; select(null) }
        if (display) timing(x, f.y, w) else message(x, f.y, w)

        val top = f.y + 141
        val bottom = f.bottom - 30
        fill(x, top, right, bottom, FIELD)
        if (error.isEmpty()) {
            preview().draw(this, rule.copy(x = .5f, y = .5f), 1f, x + 3, top + 2, w - 6, bottom - top - 4)
        } else caption(error, x + 6, (top + bottom) / 2 - 4, 0xFFFF8995.toInt(), w - 12)

        val y = f.bottom - 22
        fill(f.x + 1, y - 4, f.right - 1, f.bottom - 1, HEADER)
        if (confirming) {
            hits.clear()
            caption("Delete this rule?", x, y + 4, 0xFFFF8995.toInt(), w - 132)
            button(Rect(right - 123, y, 58, 16), "Keep") { confirming = false }
            button(Rect(right - 60, y, 60, 16), "Delete") { commit(null); onClose() }
        } else {
            button(Rect(x, y, 94, 16), "Preview / Move") {
                if (saveTimes()) {
                    select(null)
                    placing = true
                    replay = null
                }
            }
            if (original != null) button(Rect(x + 99, y, 49, 16), "Delete") { confirming = true; select(null) }
            button(Rect(right - 123, y, 58, 16), "Cancel") { onClose() }
            button(Rect(right - 60, y, 60, 16), "Apply", true) { applyRule() }
        }
    }

    private fun insert(code: String) {
        select(subtitle)
        subtitle.insertText(code)
    }

    private fun GuiGraphicsExtractor.message(x: Int, y: Int, w: Int) {
        val right = x + w
        caption("Trigger", x, y + 34, GOLD, w - 231)
        button(Rect(right - 226, y + 30, 84, 15), rule.source.label) {
            rule = rule.copy(source = ChatSource.entries[(rule.source.ordinal + 1) % ChatSource.entries.size])
        }
        button(Rect(right - 138, y + 30, 71, 15), rule.match.label) {
            rule = rule.copy(match = SubtitleMatch.entries[(rule.match.ordinal + 1) % SubtitleMatch.entries.size])
        }
        button(Rect(right - 63, y + 30, 63, 15), "Match case", rule.caseSensitive) {
            rule = rule.copy(caseSensitive = !rule.caseSensitive)
        }
        field(trigger, Rect(x, y + 48, w, 17), "Text to find in chat")
        caption("Subtitle text", x, y + 73, GOLD, w - 166)
        button(Rect(right - 157, y + 69, 61, 14), "{message}") { insert("{message}") }
        button(Rect(right - 92, y + 69, 51, 14), "{floor}") { insert("{floor}") }
        button(Rect(right - 37, y + 69, 37, 14), "\\n") { insert("\\n") }
        field(subtitle, Rect(x, y + 86, w, 17), "Use &6 for gold, &l for bold or &#RRGGBB")
        val swatches = Rect(x, y + 108, w - 106, 15)
        var hint = "Pick a color or type &#RRGGBB. Use && for a literal &."
        for (i in palette.indices) {
            val tile = swatches.column(i, palette.size, 2)
            val code = "&" + i.toString(16)
            fill(tile.x, tile.y, tile.right, tile.bottom, palette[i] or 0xFF000000.toInt())
            if (tile.has(mouseX(), mouseY())) {
                outline(tile.x - 1, tile.y - 1, tile.w + 2, tile.h + 2, WHITE)
                hint = "Insert $code  ·  #" + "%06X".format(palette[i])
            }
            hits += tile to { insert(code) }
        }
        val styles = listOf("B" to "&l", "I" to "&o", "U" to "&n", "S" to "&m", "R" to "&r")
        for ((i, pair) in styles.withIndex()) {
            val b = Rect(right - 98 + i * 20, y + 108, 18, 15)
            button(b, pair.first) { insert(pair.second) }
            if (b.has(mouseX(), mouseY())) hint = pair.second + "  " +
                listOf("Bold", "Italic", "Underline", "Strikethrough", "Reset")[i]
        }
        caption(hint, x, y + 128, MUTED, w, .85f)
    }

    private fun GuiGraphicsExtractor.timing(x: Int, y: Int, w: Int) {
        val columns = Rect(x, y + 82, w, 17)
        val left = columns.column(0, 2, 10)
        val right = columns.column(1, 2, 10)
        for (i in times.indices) {
            val cell = columns.column(i % 2, 2, 10).copy(y = y + 31 + (i / 2) * 24)
            caption(timeNames[i] + " (s)", cell.x, cell.mid - 4, WHITE, cell.w - 72)
            field(times[i], Rect(cell.right - 66, cell.y, 66, 17))
        }
        button(left, "Text shadow", rule.shadow) { rule = rule.copy(shadow = !rule.shadow) }
        button(right, "Background", rule.background) {
            rule = rule.copy(background = !rule.background)
        }
        caption("Scale  " + String.format(Locale.ROOT, "%.2fx", rule.scale), x, y + 110, GOLD, left.w - 50)
        button(Rect(left.right - 44, y + 106, 20, 16), "-") { resizeBy(-1.0) }
        button(Rect(left.right - 20, y + 106, 20, 16), "+") { resizeBy(1.0) }
        button(right.copy(y = y + 106, h = 16), "Center on screen") { rule = rule.copy(x = .5f, y = .5f) }
        caption("Preview / Move lets you drag the subtitle and replay its timing.", x, y + 128, MUTED, w, .85f)
    }

    private fun resizeBy(amount: Double) {
        rule = rule.copy(scale = ((rule.scale * 10 + amount).roundToInt() / 10f).coerceIn(.5f, 5f))
    }

    private fun GuiGraphicsExtractor.placePreview() {
        val elapsed = replay?.let { Util.getMillis() - it }
        if (elapsed != null && elapsed > rule.totalMs + 400) replay = null
        val alpha = if (replay == null) 1f else rule.opacity(elapsed!!)
        val r = preview().draw(this, rule, alpha)
        bounds = r
        if (replay == null) outline(r.x, r.y, r.width, r.height, CYAN)
        val bar = if (r.y + r.height > height - 27) 4 else height - 25
        fill(4, bar, width - 4, bar + 21, HEADER)
        caption("Drag to move · Scroll to resize", 10, bar + 7, WHITE, width - 179)
        caption(String.format(Locale.ROOT, "%.2fx", rule.scale), width - 157, bar + 7, CYAN, 37)
        button(Rect(width - 117, bar + 3, 53, 15), if (replay == null) "Replay" else "Stop") {
            replay = if (replay == null) Util.getMillis() else null
        }
        button(Rect(width - 60, bar + 3, 51, 15), "Done", true) { placing = false }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (!placing) return super.mouseClicked(event, doubleClick)
        if (!event.isLeftMouse) return true
        val x = event.x().toInt()
        val y = event.y().toInt()
        if (hits.any { it.first.has(x, y) }) return super.mouseClicked(event, doubleClick)
        val r = bounds ?: return true
        if (r.contains(x, y)) {
            replay = null
            drag = { mx, my ->
                rule = rule.copy(
                    x = ((mx - x + r.x).toFloat() / (width - r.width).coerceAtLeast(1)).coerceIn(0f, 1f),
                    y = ((my - y + r.y).toFloat() / (height - r.height).coerceAtLeast(1)).coerceIn(0f, 1f))
            }
        }
        return true
    }

    override fun mouseScrolled(x: Double, y: Double, horizontal: Double, vertical: Double): Boolean {
        if (placing) resizeBy(vertical)
        return true
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (event.codepoint() == '§'.code && focus === subtitle) { insert("&"); return true }
        return super.charTyped(event)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (event.isEscape) {
            when {
                placing -> placing = false
                confirming -> confirming = false
                else -> onClose()
            }
            return true
        }
        if (placing || confirming) return true
        if (event.key() == InputConstants.KEY_TAB || event.isConfirmation) {
            val fields = if (display) times else listOf(trigger, subtitle)
            select(fields[(fields.indexOf(focus) + 1) % fields.size])
            return true
        }
        return focus?.keyPressed(event) ?: false
    }
}
