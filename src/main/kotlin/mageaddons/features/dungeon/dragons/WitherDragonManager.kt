package mageaddons.features.dungeon.dragons

import mageaddons.config.Config
import mageaddons.core.Floor
import mageaddons.features.dungeon.Dungeon
import mageaddons.mc
import mageaddons.utils.Location
import mageaddons.utils.Utils.sendClientMessage
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.gizmos.GizmoStyle
import net.minecraft.gizmos.Gizmos
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket
import net.minecraft.world.entity.boss.enderdragon.EnderDragon
import net.minecraft.world.phys.AABB

object WitherDragonManager {
    private val tracker = DragonTracker()
    private val zones = mapOf(
        Dragon.RED to AABB(14.5, 13.0, 45.5, 39.5, 28.0, 70.5),
        Dragon.ORANGE to AABB(72.0, 8.0, 47.0, 102.0, 28.0, 77.0),
        Dragon.GREEN to AABB(7.0, 8.0, 80.0, 37.0, 28.0, 110.0),
        Dragon.BLUE to AABB(71.5, 13.0, 82.5, 96.5, 26.0, 107.5),
        Dragon.PURPLE to AABB(45.5, 13.0, 113.5, 68.5, 23.0, 136.5)
    )
    private fun now() = System.nanoTime() / 1_000_000
    private fun active() = Config.dragonHelper && Dungeon.liveFloor == Floor.M7 && Location.inBoss &&
        (mc.player?.y ?: Double.MAX_VALUE) <= 45.0

    /** Observe the server's flame burst after vanilla has processed it on the client thread. */
    @JvmStatic
    fun onParticles(packet: ClientboundLevelParticlesPacket) {
        if (!active() || packet.count != 20 || packet.y != 19.0 || packet.particle.type != ParticleTypes.FLAME ||
            packet.xDist != 2f || packet.yDist != 3f || packet.zDist != 2f ||
            packet.xMaxSpeed != 0f || packet.yMaxSpeed != 0f || packet.zMaxSpeed != 0f) return
        val dragon = tracker.spawn(packet.x, packet.z, now()) ?: return
        if (Config.dragonAlerts) sendClientMessage("§6M7 §8· §f${dragon.label} dragon spawning!")
    }

    fun update() {
        if (!active()) return reset()
        val level = mc.level ?: return reset()
        val entities = level.entitiesForRendering().filterIsInstance<EnderDragon>().map {
            SeenDragon(it.id, it.x, it.z, if (it.isAlive) it.health else 0f)
        }
        tracker.update(entities, now())
    }

    fun render(gui: GuiGraphicsExtractor) {
        if (active()) DragonHud.draw(gui, Config, tracker.rows, now())
    }

    fun draw() {
        if ((!Config.dragonBox && !Config.dragonZones) || !active()) return
        for (row in tracker.rows) {
            val stroke = GizmoStyle.stroke(row.dragon.color.rgb, 2f)
            if (Config.dragonZones) Gizmos.cuboid(zones.getValue(row.dragon), stroke)
            if (Config.dragonBox && row.entity != null) {
                val entity = mc.level?.getEntity(row.entity) as? EnderDragon ?: continue
                if (entity.isAlive) Gizmos.cuboid(entity.boundingBox.inflate(.5), stroke)
            }
        }
    }

    fun trackedColors(): List<String> = tracker.rows.map { it.dragon.label }

    fun reset() = tracker.clear()
}
