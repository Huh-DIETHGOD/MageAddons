package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.core.map.Door
import mageaddons.core.map.DoorType
import mageaddons.mc
import mageaddons.utils.MapUtils.world
import mageaddons.utils.RenderUtils
import net.minecraft.world.phys.AABB

object WitherDoorESP {
    fun draw() {
        if (Config.witherDoorESP == 0) return
        val player = mc.player ?: return
        val doors = Dungeon.tiles.filterIsInstance<Door>().filter { it.type == DoorType.WITHER && !it.opened }
        val nearest = if (Config.witherDoorESP == 1) doors.minByOrNull {
            player.distanceToSqr(world(it.x) + 0.5, 70.0, world(it.z) + 0.5)
        } else null
        for (door in doors) {
            if (nearest != null && door != nearest) continue
            val x = world(door.x) + 0.5
            val z = world(door.z) + 0.5
            val dx = if (door.x % 2 == 0) 1.55 else 0.55
            val dz = if (door.z % 2 == 0) 1.55 else 0.55
            val color = if (Dungeon.keys > 0) Config.witherDoorKeyColor else Config.witherDoorNoKeyColor
            RenderUtils.box(AABB(x - dx, 68.0, z - dz, x + dx, 73.0, z + dz), color)
        }
    }
}
