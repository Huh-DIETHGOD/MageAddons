package mageaddons.features.fishing

import mageaddons.config.Config
import mageaddons.mc
import mageaddons.utils.Utils.sendClientMessage
import net.minecraft.client.sounds.SoundEventListener
import net.minecraft.network.chat.Component

object Autofisher {
    private var enabled = false
    private var wait = 0
    private var hooked = false
    private var lastHook = -1
    private var alerted = false
    private var splash = false
    private val listener = SoundEventListener { sound, _, _, _ ->
        if (sound.identifier.path == "entity.fishing_bobber.splash") {
            val bobber = mc.player?.fishing
            if (bobber != null && bobber.distanceToSqr(sound.x, sound.y, sound.z) <= 16.0) splash = true
        }
    }

    fun toggle() {
        Config.autofisher = !enabled
        syncFromConfig()
    }

    fun syncFromConfig() {
        if (Config.autofisher == enabled) return
        if (!Config.autofisher || mc.level == null) {
            disconnect()
            sendClientMessage("Fishing helper off")
            return
        }
        enabled = true
        wait = 20
        mc.soundManager.addListener(listener)
        sendClientMessage(if (mc.hasSingleplayerServer()) "Singleplayer autofisher on" else "Bite alerts on · reel in manually")
    }

    fun disconnect() {
        if (enabled) mc.soundManager.removeListener(listener)
        enabled = false
        Config.autofisher = false
        hooked = false
        lastHook = -1
        splash = false
        alerted = false
    }

    fun onTick() {
        if (!enabled || mc.gui.screen() != null) return
        val bobber = mc.player?.fishing
        if (bobber == null) {
            if (lastHook != -1) wait = Config.autofisherTickBetweenFish
            lastHook = -1
            hooked = false
            splash = false
            if (mc.hasSingleplayerServer() && AutofisherUtils.isHoldingRod() && --wait <= 0) {
                AutofisherUtils.useRod()
                wait = 40
            }
            return
        }
        if (lastHook != bobber.id) {
            lastHook = bobber.id
            alerted = false
            hooked = false
        }
        val dipping = bobber.tickCount > 20 && bobber.isInWater && bobber.deltaMovement.y < -0.05
        if (!alerted && (splash || dipping)) {
            alerted = true
            mc.player?.sendOverlayMessage(Component.literal("§b§lBite!"))
            hooked = mc.hasSingleplayerServer()
            wait = Config.autofisherPullBackTick
        }
        splash = false
        if (hooked && --wait <= 0) {
            hooked = false
            AutofisherUtils.useRod()
        }
    }
}
