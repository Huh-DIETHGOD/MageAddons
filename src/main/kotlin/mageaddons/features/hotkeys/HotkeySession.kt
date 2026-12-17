package mageaddons.features.hotkeys

/** Rebuild the lookup only when a saved list replaces the previous snapshot. */
internal class HotkeySession {
    private var source: List<HotkeyRule>? = null
    private val bindings = mutableMapOf<Chord, HotkeyRule>()
    private val lastUse = mutableMapOf<Chord, Long>()

    fun clear() {
        source = null
        bindings.clear()
        lastUse.clear()
    }

    fun resolve(rules: List<HotkeyRule>, chord: Chord, now: Long, allowed: (HotkeyScope) -> Boolean): String? {
        if (source !== rules) {
            clear()
            source = rules
            for (rule in rules) {
                if (rule.enabled && rule.validationError() == null) bindings.putIfAbsent(rule.chord, rule)
            }
        }
        // Check scope last. Reading the live scoreboard is unnecessary for unrelated keys
        // or a binding still cooling down. A rejected press never consumes its cooldown.
        val rule = bindings[chord] ?: return null
        val previous = lastUse[chord]
        if (previous != null && now - previous < rule.cooldownMs) return null
        if (!allowed(rule.scope)) return null
        lastUse[chord] = now
        return rule.payload
    }
}
