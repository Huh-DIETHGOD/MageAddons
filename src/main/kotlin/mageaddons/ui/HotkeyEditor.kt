package mageaddons.ui

import com.mojang.blaze3d.platform.InputConstants as Keys
import mageaddons.features.hotkeys.Chord
import mageaddons.features.hotkeys.HotkeyRule
import mageaddons.features.hotkeys.HotkeyScope
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import kotlin.math.roundToInt

internal fun Chord.label(): String = if (!valid) "Record key" else buildString {
    if (modifiers and Keys.MOD_CONTROL != 0) append("Ctrl+")
    if (modifiers and Keys.MOD_SHIFT != 0) append("Shift+")
    if (modifiers and Keys.MOD_ALT != 0) append("Alt+")
    if (modifiers and Keys.MOD_SUPER != 0) append("Cmd/Win+")
    append(Keys.Type.KEYBOARD.getOrCreate(key).displayName.string)
}

internal class HotkeyEditor(
    parent: Screen, private val rules: List<HotkeyRule>, private val index: Int?,
    enable: Boolean, private val commit: (HotkeyRule?) -> Unit
) : RuleEditor("Hotkey Management", parent) {
    private var rule = index?.let { rules[it] } ?: HotkeyRule()
    private var recording = false
    private var confirming = false
    private var error = ""
    private lateinit var name: EditBox
    private lateinit var command: EditBox
    private lateinit var cooldown: EditBox

    init {
        if (enable) rule = rule.copy(enabled = true)
    }

    override fun init() {
        super.init()
        if (::name.isInitialized) return
        name = editBox("Name", 48).apply { value = rule.name }
        command = object : EditBox(font, Component.literal("Command")) {
            override fun insertText(value: String) {
                // Vanilla strips newlines on paste, which could join two commands silently.
                if (!HotkeyRule.isSingleLine(value)) {
                    error = "Paste a single command without formatting codes."
                    return
                }
                super.insertText(value)
            }
        }.apply {
            setBordered(false)
            setTextShadow(false)
            setTextColor(WHITE)
            setMaxLength(512)
            value = rule.command
        }
        cooldown = editBox("Cooldown", 7).apply { value = (rule.cooldownMs / 1000f).toString() }
        listOf(name, command, cooldown).forEach { it.setResponder { error = "" } }
        if (index == null) select(name)
    }

    private fun applyRule() {
        val seconds = cooldown.value.trim().replace(',', '.').toDoubleOrNull()
        val raw = command.value.trim()
        val candidate = rule.copy(
            name = name.value.trim(),
            command = if (raw.startsWith('/')) raw else "/$raw",
            cooldownMs = if (seconds != null && seconds in 0.0..600.0) (seconds * 1000).roundToInt() else -1
        )
        error = candidate.validationError().orEmpty()
        if (error.isNotEmpty() || candidate.conflict(rules, index) != null) return
        commit(candidate)
        onClose()
    }

    override fun extractRenderState(gui: GuiGraphicsExtractor): Unit = with(gui) {
        begin(gui)
        val w = minOf(392, width - 16)
        val h = minOf(218, height - 10)
        val f = Rect((width - w) / 2, (height - h) / 2, w, h)
        val x = f.x + 11
        val right = f.right - 11
        val room = right - x
        val top = f.y
        fill(f.x - 2, top - 2, f.right + 2, f.bottom + 2, 0xA0000000.toInt())
        box(f, PANEL)
        fill(f.x, top, f.right, top + 26, HEADER)
        outline(f.x, top, w, h, EDGE)
        fill(f.x + 1, top + 1, f.right - 1, top + 2, CYAN)
        caption(if (index == null) "New hotkey" else "Edit hotkey", x, top + 9, GOLD)
        button(Rect(right - 65, top + 6, 65, 15), if (rule.enabled) "Enabled" else "Disabled", rule.enabled) {
            rule = rule.copy(enabled = !rule.enabled)
            select(null)
        }

        val split = x + room * 2 / 5
        caption("Key combination", x, top + 34, WHITE, split - x - 8)
        caption("Name (optional)", split, top + 34, WHITE)
        val badge = Rect(x, top + 47, split - x - 8, 19)
        button(badge, if (recording) "Press keys..." else rule.chord.label(), recording) {
            select(null)
            recording = true
            error = ""
        }
        if (!recording) outline(badge.x, badge.y, badge.w, badge.h, CYAN)
        field(name, Rect(split, badge.y, right - split, 19), "e.g. Equipment")
        caption("Command", x, top + 75, WHITE)
        val note = "One command per press"
        caption(note, right - (font.width(note) * .82f).roundToInt(), top + 75, MUTED, 111, .82f)
        field(command, Rect(x, top + 88, room, 19), "/equipment")
        caption("Active in", x, top + 117, WHITE)
        caption("Cooldown (s)", right - 74, top + 117, WHITE, 74)
        val scopes = Rect(x, top + 130, room - 82, 18)
        HotkeyScope.entries.forEachIndexed { i, scope ->
            button(scopes.column(i, HotkeyScope.entries.size, 3), scope.label, scope == rule.scope) {
                rule = rule.copy(scope = scope)
                select(null)
            }
        }
        field(cooldown, Rect(right - 74, top + 130, 74, 18))

        val conflict = rule.conflict(rules, index)
        val binding = if (rule.chord.valid) minecraft.options.keyMappings.firstOrNull {
            it.matches(Keys.Type.KEYBOARD.getOrCreate(rule.chord.key)) && !it.name.startsWith("key.debug.")
        } else null
        val (message, tint) = when {
            recording -> "Hold modifiers and press a key. Esc cancels recording." to CYAN
            error.isNotEmpty() -> error to 0xFFFF8890.toInt()
            conflict != null -> "Key in use by ${conflict.title}. Change the key or disable one rule." to 0xFFFF8890.toInt()
            binding != null -> "Also bound to ${Component.translatable(binding.name).string}. Both actions may run." to GOLD
            else -> "Click the key to record. Supports Ctrl, Shift, Alt and Cmd/Win." to MUTED
        }
        caption(message, x, top + 161, tint, room, .9f)
        val y = f.bottom - 23
        fill(f.x + 1, y - 5, f.right - 1, f.bottom - 1, HEADER)
        if (confirming) {
            hits.clear()
            caption("Delete this hotkey?", x, y + 4, 0xFFFF8890.toInt(), room - 135)
            button(Rect(right - 125, y, 58, 16), "Keep") { confirming = false }
            button(Rect(right - 61, y, 61, 16), "Delete") { commit(null); onClose() }
        } else {
            if (index != null) button(Rect(x, y, 55, 16), "Delete") { confirming = true; select(null) }
            button(Rect(right - 125, y, 58, 16), "Cancel") { onClose() }
            button(Rect(right - 61, y, 61, 16), "Apply", true) { applyRule() }
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        recording = false
        return super.mouseClicked(event, doubleClick)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        when {
            event.isEscape -> when {
                recording -> recording = false
                confirming -> confirming = false
                else -> onClose()
            }
            confirming -> return true
            recording -> {
                val chord = Chord.from(event.key(), event.modifiers())
                if (!event.repeat() && chord.valid) {
                    rule = rule.copy(chord = chord)
                    recording = false
                }
            }
            event.key() == Keys.KEY_TAB -> {
                val fields = listOf(name, command, cooldown)
                val next = fields.indexOf(focus) + if (event.hasShiftDown()) -1 else 1
                select(fields[next.mod(fields.size)])
            }
            event.isConfirmation -> applyRule()
            else -> return focus?.keyPressed(event) ?: false
        }
        return true
    }
}
