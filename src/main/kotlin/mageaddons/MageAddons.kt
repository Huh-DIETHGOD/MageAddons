package mageaddons

import com.mojang.blaze3d.platform.InputConstants
import mageaddons.config.Config
import mageaddons.config.createConfigScreen
import mageaddons.config.Settings
import mageaddons.config.Section
import mageaddons.features.QOL.Autofisher
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.DungeonBlockVisuals
import mageaddons.features.dungeon.DungeonScan
import mageaddons.features.dungeon.MapRender
import mageaddons.utils.Location
import mageaddons.utils.RoomDataLoader
import mageaddons.utils.Utils.sendClientMessage
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory

val mc: Minecraft get() = Minecraft.getInstance()
val logger = LoggerFactory.getLogger("MageAddons")

class MageAddons : ClientModInitializer {
    private var openSettings: Section? = null
    private var ticks = 0

    override fun onInitializeClient() {
        Settings.load()
        DungeonBlockVisuals.load()
        RoomDataLoader.load()
        val category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mageaddons", "main"))
        fun key(id: String) = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.mageaddons.$id", InputConstants.UNKNOWN.value, category)
        )
        val configKey = key("config")
        val fishingKey = key("autofisher")
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register { _, _ -> reset() }
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> reset() }
        ClientReceiveMessageEvents.GAME.register { text, overlay ->
            if (!overlay) Dungeon.onMessage(text.string)
        }
        ClientReceiveMessageEvents.CHAT.register { text, _, _, _, _ ->
            Dungeon.onPartyMessage(text.string)
        }
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            if (client.level == null || client.player == null) return@register
            while (configKey.consumeClick()) openSettings = Section.GENERAL
            while (fishingKey.consumeClick()) Autofisher.toggle()
            // Chat closes its own screen after running a command. Open ours on the next tick.
            openSettings?.let { section ->
                openSettings = null
                client.gui.setScreen(Config.createConfigScreen(null, section))
            }
            Autofisher.onTick()
            if (ticks++ % 5 == 0) Dungeon.update()
            if (Location.inDungeons) Dungeon.onTick()
        }
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("mageaddons", "dungeon")
        ) { gui ->
            if (mc.level != null && Location.inDungeons && !mc.gui.hud.isHidden) MapRender.render(gui)
        }
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            for (name in listOf("ma", "mageaddons")) {
                val root = literal(name).executes { openSettings = Section.GENERAL; 1 }
                fun subcommand(id: String, run: () -> Unit) {
                    root.then(literal(id).executes { run(); 1 })
                }
                subcommand("config") { openSettings = Section.GENERAL }
                subcommand("blessings") { openSettings = Section.BLESSING }
                subcommand("help") { sendClientMessage("/ma config, /ma blessings, /ma scan, /ma status, /ma af") }
                subcommand("status") { sendClientMessage(Dungeon.status()) }
                subcommand("scan") {
                    if (Location.inDungeons) DungeonScan.scan(manual = true)
                    else sendClientMessage("§eEnter The Catacombs before scanning.")
                }
                subcommand("af") { Autofisher.toggle() }
                subcommand("autofisher") { Autofisher.toggle() }
                dispatcher.register(root)
            }
        }
        val version = FabricLoader.getInstance().getModContainer("mageaddons").get().metadata.version.friendlyString
        logger.info("MageAddons {} initialized with {} room fingerprints", version, RoomDataLoader.size)
    }

    private fun reset() {
        ticks = 0
        openSettings = null
        DungeonBlockVisuals.reset()
        Location.reset()
        Dungeon.reset()
        Autofisher.disconnect()
    }
}
