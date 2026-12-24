package mageaddons.features.dungeon.leap

import mageaddons.core.DungeonClass
import mageaddons.core.DungeonClass.*

internal data class LeapTarget(
    val slot: Int, val name: String, val role: DungeonClass = EMPTY, val level: String = "", val unavailable: Boolean = false
)

/** Head slots are authoritative for interaction. Tab supplies class, level and death status. */
internal object LeapRoster {
    private val head = Regex("""(?:\[[^]]+]\s+)*([A-Za-z0-9_]{1,16})""")
    private val party = Regex("""^(?:\[[^]]+]\s+)*(\w{1,16})\s+.*?\((\w+)(?:\s+(\w+))?\)$""")
    private val defaults = mapOf(ARCHER to 0, BERSERK to 1, HEALER to 2, TANK to 3, MAGE to 3)

    fun read(heads: Map<Int, String>, tab: List<String>, self: String): List<LeapTarget> {
        val members = tab.mapNotNull { party.matchEntire(it)?.groupValues }.associateBy { it[1].lowercase() }
        val targets = heads.mapNotNull { (slot, label) ->
            val name = head.matchEntire(label)?.groupValues?.get(1) ?: return@mapNotNull null
            if (name.equals(self, true)) return@mapNotNull null
            val member = members[name.lowercase()]
            val status = member?.get(2).orEmpty()
            val role = DungeonClass.fromName(status)
            val blocked = status.uppercase() in setOf("DEAD", "OFFLINE", "DISCONNECTED")
            LeapTarget(slot, name, role, member?.get(3).orEmpty(), blocked)
        }
        return if (targets.size <= 4 && targets.distinctBy { it.name.lowercase() }.size == targets.size) targets else emptyList()
    }

    fun arrange(targets: List<LeapTarget>, sort: Int): List<LeapTarget?> {
        val cards = MutableList<LeapTarget?>(4) { null }
        val sorted = when (sort) {
            1 -> targets.sortedBy { it.role.displayName }
            2 -> targets.sortedBy { it.name.lowercase() }
            3 -> targets.sortedBy { it.slot }
            else -> {
                // Tank keeps the bottom-right corner when a Mage is also present.
                val remaining = targets.sortedBy { when (it.role) { BERSERK -> 0; TANK -> 1; else -> 2 } }
                return placeByClass(remaining, cards)
            }
        }
        sorted.take(4).forEachIndexed { index, target -> cards[index] = target }
        return cards
    }

    private fun placeByClass(targets: List<LeapTarget>, cards: MutableList<LeapTarget?>): List<LeapTarget?> {
        val overflow = ArrayDeque<LeapTarget>()
        for (target in targets) {
            val corner = defaults[target.role]
            if (corner == null || cards[corner] != null) overflow.addLast(target)
            else cards[corner] = target
        }
        for (i in cards.indices) if (cards[i] == null) cards[i] = overflow.removeFirstOrNull()
        return cards
    }
}
