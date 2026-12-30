package mageaddons

import mageaddons.client.ClientControls
import mageaddons.client.drawDungeonHud
import mageaddons.config.Settings
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.DungeonRecords
import mageaddons.features.dungeon.map.DungeonScan
import mageaddons.features.dungeon.subtitles.ChatSource
import mageaddons.features.dungeon.subtitles.ChatSubtitles
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals
import mageaddons.features.fishing.Autofisher
import mageaddons.features.hotkeys.HotkeyManager
import mageaddons.utils.Location
import mageaddons.utils.RoomDataLoader
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory

val mc: Minecraft get() = Minecraft.getInstance()
val logger = LoggerFactory.getLogger("MageAddons")

class MageAddons : ClientModInitializer {
    // Sample sidebar and tab data four times per second. Rendering and key events stay independent.
    private var ticks = 0

    override fun onInitializeClient() {
        Settings.load()
        DungeonBlockVisuals.load()
        RoomDataLoader.load()
        DungeonScan.register()
        ClientControls.register()
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register { _, _ -> reset() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> reset() }
        ClientReceiveMessageEvents.GAME.register { text, overlay ->
            if (!overlay) {
                val message = text.string
                ChatSubtitles.receive(message, ChatSource.GAME)
                Dungeon.onMessage(message)
            }
        }
        ClientReceiveMessageEvents.CHAT.register { text, _, _, _, _ ->
            val message = text.string
            ChatSubtitles.receive(message, ChatSource.PLAYER)
            Dungeon.onPartyMessage(message)
        }
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            if (client.level == null || client.player == null) return@register
            Autofisher.onTick()
            if (ticks++ % 5 == 0) Dungeon.update()
            if (Location.inDungeons) Dungeon.onTick()
        }
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("mageaddons", "dungeon")
        ) { gui -> drawDungeonHud(gui) }
        val version = FabricLoader.getInstance().getModContainer("mageaddons").get().metadata.version.friendlyString
        logger.info("MageAddons {} initialized with {} modern and {} legacy room fingerprints",
            version, RoomDataLoader.modernSize, RoomDataLoader.size)
    }

    /** Both events can fire during one transition. Clear only session state and keep saved rules. */
    private fun reset() {
        ticks = 0
        ClientControls.reset()
        HotkeyManager.reset()
        DungeonBlockVisuals.reset()
        ChatSubtitles.observe(null)
        Location.reset()
        DungeonRecords.reset()
        Dungeon.reset()
        Autofisher.disconnect()
    }
}
