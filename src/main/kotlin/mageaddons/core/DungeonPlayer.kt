package mageaddons.core

import mageaddons.utils.impl.DungeonClass

data class DungeonPlayer(
    val name: String,
    val dungeonClass: DungeonClass,
    val posX: Double,
    val posZ: Double,
)
