package mageaddons.utils

import mageaddons.mc
import net.minecraft.core.component.DataComponents

object MapUtils {
    const val ORIGIN = -185
    const val STEP = 16
    fun world(grid: Int) = ORIGIN + grid * STEP
    fun grid(world: Double) = (world - ORIGIN) / STEP

    fun colors(): ByteArray? {
        val inventory = mc.player?.inventory ?: return null
        for (slot in 0 until inventory.containerSize) {
            val id = inventory.getItem(slot).get(DataComponents.MAP_ID) ?: continue
            val data = mc.level?.getMapData(id) ?: continue
            if (data.colors.size == 128 * 128) return data.colors
        }
        return null
    }
}

data class MapLayout(val x: Int, val z: Int, val size: Int) {
    fun sample(colors: ByteArray, gx: Int, gz: Int, edge: Boolean = false): Int {
        val pitch = (size + 4) / 2
        val px = x + gx * pitch + if (edge && gx % 2 == 0) 1 else size / 2
        val pz = z + gz * pitch + if (edge && gz % 2 == 0) 1 else size / 2
        if (px !in 0..127 || pz !in 0..127) return 0
        return colors[pz * 128 + px].toInt() and 255
    }

    companion object {
        // An uninterrupted green entrance edge fixes the offset and scale of the server map.
        fun detect(colors: ByteArray, floor: Int): MapLayout? {
            if (colors.size != 16384) return null
            for (z in 0..127) {
                var x = 0
                while (x < 128) {
                    if (colors[z * 128 + x].toInt() != 30) { x++; continue }
                    val left = x
                    while (x < 128 && colors[z * 128 + x].toInt() == 30) x++
                    val size = x - left
                    if (size != 16 && size != 18) continue
                    return when (floor) {
                        0 -> MapLayout(22, 22, size)
                        1 -> MapLayout(22, 11, size)
                        2, 3 -> MapLayout(11, 11, size)
                        else -> MapLayout(left % (size + 4), z % (size + 4), size)
                    }
                }
            }
            return null
        }
    }
}
