package mageaddons.features.dungeon.dragons

import mageaddons.utils.Color

internal enum class Dragon(val label: String, val color: Color, val x: Int, val z: Int, private val smokeX: Int = x) {
    RED("Red", Color(255, 100, 100), 27, 59),
    ORANGE("Orange", Color(255, 175, 72), 85, 56),
    GREEN("Green", Color(106, 235, 135), 27, 94, 26),
    BLUE("Blue", Color(98, 199, 255), 84, 94, 85),
    PURPLE("Purple", Color(203, 136, 255), 56, 125);

    fun matches(x: Int, z: Int) = x in smokeX - 3..smokeX + 3 && z in this.z - 3..this.z + 3
    fun distance(x: Double, z: Double) = (x - this.x) * (x - this.x) + (z - this.z) * (z - this.z)
}

internal data class SeenDragon(val id: Int, val x: Double, val z: Double, val health: Float)
internal data class DragonRow(val dragon: Dragon, val until: Long, val entity: Int? = null, val health: Float? = null)

/** Each color has its own clock. Once seen, a dragon keeps its identity even when it flies across another statue. */
internal class DragonTracker {
    private val active = linkedMapOf<Dragon, DragonRow>()
    private val lastSeen = mutableMapOf<Int, Long>()
    val rows get() = active.values.toList()

    fun spawn(x: Double, z: Double, now: Long): Dragon? {
        if (x % 1 != 0.0 || z % 1 != 0.0) return null
        val color = Dragon.entries.firstOrNull { it.matches(x.toInt(), z.toInt()) } ?: return null
        if (color in active) return null
        active[color] = DragonRow(color, now + 5000)
        return color
    }

    fun update(entities: List<SeenDragon>, now: Long) {
        for (entity in entities) {
            val tracked = active.values.find { it.entity == entity.id }?.dragon
            if (entity.health <= 0f) {
                if (tracked != null) active.remove(tracked)
                lastSeen.remove(entity.id)
                continue
            }
            // A missed particle can be recovered near the spawn, never by guessing from a distant dragon.
            val color = tracked ?: Dragon.entries.filter { active[it]?.entity == null }
                .minByOrNull { it.distance(entity.x, entity.z) }
                ?.takeIf { it.distance(entity.x, entity.z) <= 144 } ?: continue
            active[color] = DragonRow(color, now, entity.id, entity.health)
            lastSeen[entity.id] = now
        }
        // A timeout only removes the readout. Unloaded entities are not confirmed kills.
        active.values.removeIf { row ->
            if (row.entity == null) now > row.until + 2500
            else now - lastSeen.getValue(row.entity) > 1500
        }
        lastSeen.entries.removeIf { now - it.value > 1500 }
    }

    fun clear() {
        active.clear()
        lastSeen.clear()
    }
}
