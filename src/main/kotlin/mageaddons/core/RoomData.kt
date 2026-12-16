package mageaddons.core

import mageaddons.core.map.RoomType

data class RoomData(
    val name: String,
    val type: RoomType,
    val cores: List<Int> = emptyList(),
    val secrets: Int = 0,
    val crypts: Int = 0,
    val trappedChests: Int = 0,
) {
    val identified get() = cores.isNotEmpty()
}
