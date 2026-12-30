package mageaddons.features.dungeon

import mageaddons.core.Floor

/** Only the server's result time is comparable across reconnects and different client frame rates. */
internal object DungeonTime {
    private val units = Regex("""(?i)(?:(\d{1,2})h\s*)?(?:(\d{1,4})m\s*)?(\d{1,2})(?:\.(\d{1,3}))?s""")
    private val clock = Regex("""(?:(\d{1,2}):)?(\d{1,4}):(\d{2})(?:\.(\d{1,3}))?""")

    fun parse(input: String): Long? {
        val text = input.trim()
        val parts = (units.matchEntire(text) ?: clock.matchEntire(text))?.groupValues ?: return null
        val hours = parts[1].toLongOrNull() ?: 0
        val minutes = parts[2].toLongOrNull() ?: 0
        val seconds = parts[3].toLong()
        if (seconds >= 60 || (parts[1].isNotEmpty() && minutes >= 60)) return null
        val ms = ((hours * 60 + minutes) * 60 + seconds) * 1000 + parts[4].padEnd(3, '0').toLong()
        return ms.takeIf { it in 1..86_400_000L }
    }

    fun format(ms: Long): String {
        val minutes = ms / 60_000
        val seconds = (ms / 1000 % 60).toString().padStart(2, '0')
        val fraction = if (ms % 1000 == 0L) "" else "." + (ms % 1000).toString().padStart(3, '0')
        return "$minutes:$seconds$fraction"
    }
}

internal data class DungeonResult(
    val floor: Floor, val cleared: Boolean, val failed: Boolean, val score: Int?, val rank: String?,
    val serverMs: Long?, val estimateMs: Long?,
) {
    val recordMs get() = serverMs?.takeIf { cleared && !failed && it in 1..86_400_000L }
    val plus get() = rank?.let { it == "S+" } ?: ((score ?: 0) >= 300)
}

/** One live Catacombs instance. Chat lines can arrive on different ticks and in either order. */
internal class DungeonRun(val floor: Floor) {
    private var start: Long? = null
    private var end: Long? = null
    private var resultTime: Long? = null
    private var extraTime: Long? = null
    private var lastTimer: Long? = null
    private var lastTimerAt = 0L
    private var score: Int? = null
    private var rank: String? = null
    private var cleared = false
    private var failed = false
    private var emitted = false
    val ending get() = end != null

    fun observe(lines: List<String>, now: Long) {
        if (ending) return
        for (line in lines) {
            val time = elapsed(line) ?: continue
            lastTimer = time
            lastTimerAt = now
            break
        }
    }

    fun message(text: String, now: Long) {
        if (emitted) return
        startDelay(text)?.let {
            if (start == null) start = now + it
            return
        }
        val team = teamScore.matchEntire(text)
        val win = victory.matchEntire(text)
        val loss = defeat.matchEntire(text)
        when {
            team != null -> {
                score = team.groupValues[1].toInt()
                rank = team.groupValues[2].uppercase().ifBlank { null }
            }
            loss != null -> {
                failed = true
                DungeonTime.parse(loss.groupValues[1])?.let { resultTime = it }
            }
            win != null -> {
                cleared = true
                DungeonTime.parse(win.groupValues[1])?.let { resultTime = it }
            }
            clearOnly.matches(text) -> cleared = true
            isExtraStats(text) -> Unit
            else -> {
                if (ending) elapsed(text)?.let { extraTime = it }
                return
            }
        }
        if (end == null) end = now
    }

    fun finish(now: Long, flush: Boolean = false): DungeonResult? {
        val stop = end ?: return null
        if (emitted || (!flush && now - stop < 1_500L)) return null
        emitted = true
        val estimate = lastTimer?.takeIf { stop - lastTimerAt <= 5_000L }
            ?: start?.let { stop - it }?.takeIf { it > 0 }
        return DungeonResult(floor, cleared && !failed, failed, score, rank, resultTime ?: extraTime, estimate)
    }

    companion object {
        private val timer = Regex("""(?i)^Time(?: Elapsed)?:\s*(.+)$""")
        private val teamScore = Regex("""(?i)^Team Score:\s*(\d{1,3})(?:\s*\(([SABCD]\+?)\))?$""")
        private val clearOnly = Regex("""(?i)^(?:☠\s*)?(?:Dungeon|The Catacombs) (?:Cleared|Completed)[!.]?$""")
        private val victory = Regex(
            """(?i)^(?:☠\s*)?(?:Defeated (?!by\b)[^:>]+? in|(?:Dungeon|The Catacombs) (?:Cleared|Completed) in)\s+(.+?)[!.]?$"""
        )
        private val defeat = Regex(
            """(?i)^(?:☠\s*)?(?:(?:You (?:were|have been) |Your (?:team|party) was )?Defeated by [^:>]+?|(?:Your (?:team|party) )?(?:was defeated|has been defeated|failed the dungeon)|You (?:were defeated|failed the dungeon)|Dungeon Failed)(?: (?:in|after) (.+?))?[!.]?$"""
        )
        private val extraStats = Regex("""(?i)^(?:>\s*)?EXTRA STATS(?:\s*<)?$|^/showextrastats$""")
        private val countdown = Regex("""(?i)^Dungeon starts in 1 second[!.]?$""")

        private fun elapsed(text: String) = timer.matchEntire(text)?.let { DungeonTime.parse(it.groupValues[1]) }
        fun isExtraStats(text: String) = extraStats.matches(text)
        fun startDelay(text: String): Long? = when {
            countdown.matches(text) -> 1_000L
            text.startsWith("[NPC] Mort: Here, I found this map") -> 0L
            else -> null
        }
    }
}
