package mageaddons.utils

import com.google.gson.JsonParser
import mageaddons.core.RoomData
import mageaddons.core.map.RoomType

object RoomDataLoader {
    private var byCore = emptyMap<Int, RoomData>()
    private var modern = emptyMap<Int, RoomData>()
    val modernSize get() = modern.size
    val size get() = byCore.size

    fun load() {
        byCore = read("rooms.json")
        modern = read("rooms-modern.json")
    }

    private fun read(file: String): Map<Int, RoomData> {
        val stream = requireNotNull(javaClass.getResourceAsStream("/assets/mageaddons/$file"))
        val rooms = stream.bufferedReader().use { JsonParser.parseReader(it).asJsonArray }
        return buildMap {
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

    // The two encodings have independent hash spaces. Never try one key in the other index.
    fun identify(modernCore: Int, legacyCore: Int): RoomData? = modern[modernCore] ?: byCore[legacyCore]

    fun findRoomData(core: Int): RoomData? = byCore[core]
}
