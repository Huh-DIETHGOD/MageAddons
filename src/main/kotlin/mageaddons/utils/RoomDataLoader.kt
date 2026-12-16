package mageaddons.utils

import com.google.gson.JsonParser
import mageaddons.core.RoomData
import mageaddons.core.map.RoomType

object RoomDataLoader {
    private var byCore = emptyMap<Int, RoomData>()
    val size get() = byCore.size

    fun load() {
        val stream = requireNotNull(javaClass.getResourceAsStream("/assets/mageaddons/rooms.json"))
        val rooms = stream.bufferedReader().use { JsonParser.parseReader(it).asJsonArray }
        byCore = buildMap {
            for (element in rooms) {
                val json = element.asJsonObject
                val room = RoomData(
                    name = json["name"].asString,
                    type = RoomType.valueOf(json["type"].asString),
                    cores = json["cores"].asJsonArray.map { it.asInt },
                    secrets = json["secrets"]?.asInt ?: 0,
                    crypts = json["crypts"]?.asInt ?: 0,
                    trappedChests = json["trappedChests"]?.asInt ?: 0,
                )
                require(room.name.isNotBlank() && room.cores.isNotEmpty())
                room.cores.forEach { require(put(it, room) == null) { "Duplicate fingerprint $it" } }
            }
        }
    }

    fun findRoomData(core: Int): RoomData? = byCore[core]
}
