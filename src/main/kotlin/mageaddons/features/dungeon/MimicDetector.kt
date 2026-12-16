package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.core.map.RoomType
import mageaddons.mc
import mageaddons.utils.MapUtils.world
import mageaddons.utils.Utils.sendClientMessage
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity

object MimicDetector {
    var roomName: String? = null
        private set
    var killed = false
        private set
    private val announcement = Regex("""(?i)^(?:the )?mimic (?:killed|dead|defeated|has been killed)\b""")

    fun scan() {
        if (roomName != null) return
        val level = mc.level ?: return
        for (room in Dungeon.rooms) {
            if (!room.room.data.identified || room.type != RoomType.NORMAL) continue
            var traps = 0
            for ((gx, gz) in room.tiles) {
                val x = world(gx)
                val z = world(gz)
                for (cx in (x - 15 shr 4)..(x + 15 shr 4)) for (cz in (z - 15 shr 4)..(z + 15 shr 4)) {
                    if (!level.hasChunk(cx, cz)) continue
                    traps += level.getChunk(cx, cz).blockEntities.count { (pos, entity) ->
                        entity is TrappedChestBlockEntity && pos.x in x-15..x+15 && pos.z in z-15..z+15
                    }
                }
            }
            if (traps > room.room.data.trappedChests) {
                roomName = room.name
                room.hasMimic = true
                if (Config.scanChatInfo) sendClientMessage("Possible mimic · ${room.name}")
                return
            }
        }
    }

    fun onMessage(text: String) {
        if (!killed && announcement.containsMatchIn(text)) {
            killed = true
            if (Config.mimicMessageEnabled) sendClientMessage(Config.mimicMessage)
        }
    }

    fun reset() {
        roomName = null
        killed = false
    }
}
