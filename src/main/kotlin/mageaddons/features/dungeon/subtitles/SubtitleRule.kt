package mageaddons.features.dungeon.subtitles

import mageaddons.core.Floor
import mageaddons.utils.Utils.clean

enum class ChatSource(val label: String) {
    ANY("All messages"), GAME("Game messages"), PLAYER("Player chat")
}

enum class SubtitleMatch(val label: String) {
    CONTAINS("Contains"), EXACT("Equals"), STARTS("Starts with"), ENDS("Ends with")
}

/** Immutable so the settings draft, editor and live HUD never mutate one another's rules. */
@JvmRecord
data class SubtitleRule(
    val trigger: String = "",
    val text: String = "",
    val enabled: Boolean = true,
    val match: SubtitleMatch = SubtitleMatch.CONTAINS,
    val source: ChatSource = ChatSource.ANY,
    val caseSensitive: Boolean = false,
    val holdMs: Int = 3000,
    val fadeInMs: Int = 150,
    val fadeOutMs: Int = 350,
    val cooldownMs: Int = 1000,
    val scale: Float = 2f,
    val x: Float = .5f,
    val y: Float = .35f,
    val shadow: Boolean = true,
    val background: Boolean = false
) {
    val totalMs get() = fadeInMs + holdMs + fadeOutMs

    fun validationError(): String? = when {
        trigger.isBlank() || trigger.length > 256 -> "Enter a chat trigger."
        text.length > 512 || text.replace(format, "").isBlank() -> "Enter visible subtitle text."
        holdMs !in 100..60000 || fadeInMs !in 0..10000 || fadeOutMs !in 0..10000 ||
            cooldownMs !in 0..600000 -> "Check the timing values."
        scale !in .5f..5f || x !in 0f..1f || y !in 0f..1f -> "Check scale and position."
        else -> null
    }

    fun matches(message: String, kind: ChatSource): Boolean {
        if (!enabled || trigger.isBlank() || (source != ChatSource.ANY && source != kind)) return false
        val query = trigger.trim()
        return when (match) {
            SubtitleMatch.CONTAINS -> message.contains(query, !caseSensitive)
            SubtitleMatch.EXACT -> message.equals(query, !caseSensitive)
            SubtitleMatch.STARTS -> message.startsWith(query, !caseSensitive)
            SubtitleMatch.ENDS -> message.endsWith(query, !caseSensitive)
        }
    }

    fun opacity(ms: Long): Float = when {
        ms < 0 || ms >= totalMs -> 0f
        ms < fadeInMs -> ms.toFloat() / fadeInMs
        ms < fadeInMs + holdMs -> 1f
        else -> (totalMs - ms).toFloat() / fadeOutMs
    }

    companion object {
        private val format = Regex("""(?i)[&§](?:#[a-f0-9]{6}|[0-9a-fk-or])|\\n""")
    }
}

data class SubtitleHit(val rule: SubtitleRule, val message: String, val floor: Floor, val start: Long)

/** One foreground caption. The first eligible rule wins, newer messages replace old captions. */
class SubtitleSession {
    var floor: Floor? = null
        private set
    private var current: SubtitleHit? = null
    private val readyAt = mutableMapOf<Int, Long>()

    fun observe(value: Floor?) {
        if (floor != value) clear()
        floor = value
    }

    fun clear() {
        readyAt.clear()
        current = null
    }

    fun accept(rules: List<SubtitleRule>, raw: String, source: ChatSource, now: Long) {
        val activeFloor = floor ?: return
        val message = raw.clean()
        if (message.isEmpty()) return
        for ((index, rule) in rules.withIndex()) {
            if ((readyAt[index] ?: Long.MIN_VALUE) > now || !rule.matches(message, source)) continue
            current = SubtitleHit(rule, message, activeFloor, now)
            readyAt[index] = now + rule.cooldownMs
            return
        }
    }

    fun active(now: Long): SubtitleHit? {
        val hit = current ?: return null
        if (now - hit.start >= hit.rule.totalMs) current = null
        return current
    }
}
