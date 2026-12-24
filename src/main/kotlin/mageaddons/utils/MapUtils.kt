package mageaddons.utils

object MapUtils {
    const val ORIGIN = -185
    const val STEP = 16
    fun world(grid: Int) = ORIGIN + grid * STEP
    fun grid(world: Double) = (world - ORIGIN) / STEP
}

data class MapLayout(val x: Int, val z: Int, val size: Int) {
    // The server centers the room grid in its 128px map. A 4px passage separates rooms.
    val columns get() = ((128 - 2 * x + 4) / (size + 4)).coerceIn(1, 6)
    val rows get() = ((128 - 2 * z + 4) / (size + 4)).coerceIn(1, 6)

    fun sample(colors: ByteArray, gx: Int, gz: Int, edge: Boolean = false): Int {
        if (gx !in 0..2 * (columns - 1) || gz !in 0..2 * (rows - 1)) return 0
        val pitch = (size + 4) / 2
        val px = x + gx * pitch + if (edge && gx % 2 == 0) 1 else size / 2
        val pz = z + gz * pitch + if (edge && gz % 2 == 0) 1 else size / 2
        if (px !in 0..127 || pz !in 0..127) return 0
        return colors[pz * 128 + px].toInt() and 255
    }

    companion object {
        // Use the floor until we can measure the actual layout from the Magical Map.
        fun forFloor(floor: Int) = when (floor) {
            0 -> MapLayout(22, 22, 18)
            1 -> MapLayout(22, 11, 18)
            2, 3 -> MapLayout(11, 11, 18)
            4 -> MapLayout(5, 16, 16)
            else -> MapLayout(5, 5, 16)
        }

        // Derive the grid from a green entrance square. A single stripe or a checkmark
        // on an unrelated map does not identify a dungeon. The first intact row need
        // not be the top edge when the level is still receiving partial map patches.
        fun detect(colors: ByteArray, floor: Int): MapLayout? {
            if (colors.size != 16384 || colors[0].toInt() != 0) return null
            for (z in 0..127) {
                var x = 0
                while (x < 128) {
                    if (colors[z * 128 + x].toInt() != 30) { x++; continue }
                    val left = x
                    while (x < 128 && colors[z * 128 + x].toInt() == 30) x++
                    val size = x - left
                    if (size != 16 && size != 18) continue
                    fun green(y: Int, col: Int) = colors[y * 128 + col].toInt() == 30
                    var top = z
                    while (top > 0 && green(top - 1, left + 1) && green(top - 1, x - 2)) top--
                    if (top + size > 128) continue
                    if (!green(top + 1, left + 1) || !green(top + 1, x - 2) ||
                        !green(top + size - 2, left + 1) || !green(top + size - 2, x - 2)) continue
                    val stride = size + 4
                    fun offset(start: Int, padded: Boolean) =
                        if (padded && start >= stride && start % stride == 0) stride else start % stride
                    return MapLayout(offset(left, floor in -1..1), offset(top, floor in -1..0), size)
                }
            }
            return null
        }
    }
}
