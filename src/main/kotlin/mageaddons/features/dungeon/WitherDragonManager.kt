package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.mc
import mageaddons.utils.Color
import mageaddons.utils.Location
import mageaddons.utils.RenderUtils
import mageaddons.utils.Utils.sendClientMessage
import net.minecraft.world.entity.boss.enderdragon.EnderDragon

object WitherDragonManager {
    private var targetId: Int? = null

    fun update() {
        val player = mc.player ?: return
        val level = mc.level ?: return
        if (Location.dungeonFloor != 7 || !Location.inBoss) return
        val dragons = level.entitiesForRendering().filterIsInstance<EnderDragon>().filter { it.isAlive }
        val target = dragons.find { it.id == targetId } ?: dragons.minByOrNull { it.distanceToSqr(player) }
        if (target != null && target.id != targetId) sendClientMessage("§cDragon · ${target.name.string}")
        targetId = target?.id
    }

    fun draw() {
        if (!Config.dragonHelper || !Config.dragonBox) return
        val target = mc.level?.getEntity(targetId ?: return) as? EnderDragon ?: return
        RenderUtils.box(target.boundingBox.inflate(0.5), Color.RED)
    }

    fun reset() { targetId = null }
}
