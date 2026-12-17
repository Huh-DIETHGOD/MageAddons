package mageaddons.features.hotkeys

import com.mojang.blaze3d.platform.InputConstants as Keys

enum class HotkeyScope(val label: String) {
    SKYBLOCK("SkyBlock"), DUNGEON("Dungeons"), ANY("Any world")
}

/** SDL reports separate bits for left/right modifiers. Persist the same chord for either side. */
@JvmRecord
data class Chord(val key: Int = 0, val modifiers: Int = 0) {
    val valid get() = key in Keys.KEY_A until SDL_SCANCODE_COUNT && key != Keys.KEY_ESCAPE &&
        key !in Keys.KEY_LCONTROL..Keys.KEY_RGUI && modifiers == normalize(modifiers)

    companion object {
        private const val SDL_SCANCODE_COUNT = 512
        private val masks = intArrayOf(Keys.MOD_CONTROL, Keys.MOD_SHIFT, Keys.MOD_ALT, Keys.MOD_SUPER)
        private fun normalize(raw: Int) = masks.fold(0) { bits, mask ->
            if (raw and mask == 0) bits else bits or mask
        }

        fun from(key: Int, rawModifiers: Int) = Chord(key, normalize(rawModifiers))
    }
}

/** Rules are immutable so an editor can be cancelled without affecting live dispatch. */
@JvmRecord
data class HotkeyRule(
    val name: String = "",
    val command: String = "",
    val chord: Chord = Chord(),
    val enabled: Boolean = true,
    val scope: HotkeyScope = HotkeyScope.SKYBLOCK,
    val cooldownMs: Int = 500
) {
    val title get() = name.ifBlank { command }
    val payload get() = command.trim().removePrefix("/")

    fun validationError(): String? = when {
        !chord.valid -> "Press a key to bind this command."
        name.length > 48 || name.any { it.isISOControl() } -> "Use a short, single-line name."
        !isSingleLine(command) -> "Use one line without formatting codes."
        payload.isBlank() || payload.first().isWhitespace() -> "Enter a command, e.g. /equipment."
        payload.length > 255 -> "Use at most 255 characters after /."
        cooldownMs !in 0..600000 -> "Cooldown must be 0 to 600 seconds."
        else -> null
    }

    fun conflict(rules: List<HotkeyRule>, editing: Int?): HotkeyRule? =
        if (!enabled) null else rules.withIndex().firstOrNull { (index, rule) ->
            index != editing && rule.enabled && rule.chord == chord
        }?.value

    companion object {
        fun isSingleLine(text: String) = text.none { it.isISOControl() || it in "§\u2028\u2029" }

        fun presets() = listOf(
            HotkeyRule("Equipment", "/equipment", Chord(Keys.KEY_R), enabled = false),
            HotkeyRule("Wardrobe", "/wardrobe", Chord(Keys.KEY_X), enabled = false)
        )
    }
}
