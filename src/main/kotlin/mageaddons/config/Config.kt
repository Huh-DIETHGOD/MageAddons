package mageaddons.config

import kotlin.reflect.KMutableProperty1
import mageaddons.features.dungeon.subtitles.SubtitleRule
import mageaddons.features.hotkeys.HotkeyRule
import mageaddons.ui.MageConfigScreen
import mageaddons.utils.Color
import net.minecraft.client.gui.screens.Screen

fun Settings.createConfigScreen(parent: Screen?, initial: Section = Section.GENERAL): Screen =
    MageConfigScreen(parent, this, initial)

enum class Section(val label: String, val dungeon: Boolean = true) {
    GENERAL("General"), MESSAGE("Message"), MAP("Map"), RENDER("Map Render"), P5("P5 Dragons"),
    BLESSING("Blessing"), COLORS("Colors"), SCORE("Score"), RUN("Run Info"),
    BLOCKS("Block Visuals"), SUBTITLES("Chat Subtitles"),
    TERMINALS("Terminals"), LEAP("Leap GUI"),
    COMBAT("Combat", false), QOL("QOL", false), HOTKEYS("Hotkey Management", false),
    OTHER("Other Features", false), DEBUG("Debug", false);

    val path get() = when {
        dungeon -> "Dungeon / $label"
        this == HOTKEYS -> "QOL / $label"
        else -> label
    }
}

typealias Key<T> = KMutableProperty1<Settings, T>

sealed class Option<T>(val name: String, val key: Key<T>, val hint: String = "") {
    fun copy(from: Settings, to: Settings) = key.set(to, key.get(from))
    fun changed(a: Settings, b: Settings) = key.get(a) != key.get(b)

    class Toggle(name: String, key: Key<Boolean>, hint: String) : Option<Boolean>(name, key, hint)
    class Number(name: String, key: Key<Int>, val max: Int, hint: String) : Option<Int>(name, key, hint)
    class Scale(name: String, key: Key<Float>, val min: Float, val max: Float) : Option<Float>(name, key)
    class Choice(name: String, key: Key<Int>, val labels: List<String>) : Option<Int>(name, key)
    class Message(name: String, key: Key<String>) : Option<String>(name, key)
    class Tint(name: String, key: Key<Color>) : Option<Color>(name, key)
    // A list occupies the remaining rows of its page and is edited in a child screen.
    sealed class Rules<T>(name: String, key: Key<List<T>>, hint: String) : Option<List<T>>(name, key, hint)
    class Subtitles : Rules<SubtitleRule>("Subtitle rules", Settings::subtitleRules,
        "Chat message triggers, keywords, color codes and display timing")
    class Hotkeys : Rules<HotkeyRule>("Hotkey rules", Settings::hotkeys,
        "Keyboard shortcuts, custom commands, equipment, wardrobe, cooldown and scope")
}

/** Option keys define the whole draft. List editors replace immutable entries on Apply. */
class ConfigDraft(private val original: Settings) {
    val values = Settings().also { copy -> ConfigMenu.all.forEach { it.copy(original, copy) } }
    val changed get() = ConfigMenu.all.any { it.changed(original, values) }
    fun apply() = ConfigMenu.all.forEach { it.copy(values, original) }
}
