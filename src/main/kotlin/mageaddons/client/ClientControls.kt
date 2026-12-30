package mageaddons.client

import com.mojang.blaze3d.platform.InputConstants
import mageaddons.config.Config
import mageaddons.core.Floor
import mageaddons.config.Section
import mageaddons.config.createConfigScreen
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.DungeonRecords
import mageaddons.features.dungeon.map.DungeonScan
import mageaddons.features.fishing.Autofisher
import mageaddons.utils.Location
import mageaddons.utils.Utils.sendClientMessage
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.resources.Identifier

/** Fixed Minecraft bindings and local /ma commands share one deferred screen request. */
internal object ClientControls {
    private var openSettings: Section? = null

    fun register() {
        val category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mageaddons", "main"))
        fun key(id: String) = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.mageaddons.$id", InputConstants.UNKNOWN.value, category)
        )
        val configKey = key("config")
        val fishingKey = key("autofisher")
        ClientTickEvents.END_CLIENT_TICK.register { client ->
            if (client.level == null || client.player == null) return@register
            while (configKey.consumeClick()) openSettings = Section.GENERAL
            while (fishingKey.consumeClick()) Autofisher.toggle()
            // Chat closes its own screen after running a command. Open ours on the next tick.
            openSettings?.let { section ->
                openSettings = null
                client.gui.setScreen(Config.createConfigScreen(null, section))
            }
        }
        registerCommands()
    }

    private fun registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            for (name in listOf("ma", "mageaddons")) {
                val root = literal(name).executes { openSettings = Section.GENERAL; 1 }
                fun subcommand(id: String, run: () -> Unit) {
                    root.then(literal(id).executes { run(); 1 })
                }
                subcommand("config") { openSettings = Section.GENERAL }
                subcommand("map") { openSettings = Section.MAP }
                subcommand("blessings") { openSettings = Section.BLESSING }
                subcommand("subtitles") { openSettings = Section.SUBTITLES }
                subcommand("hotkeys") { openSettings = Section.HOTKEYS }
                subcommand("leap") { openSettings = Section.LEAP }
                subcommand("terminals") { openSettings = Section.TERMINALS }
                subcommand("dragons") { openSettings = Section.P5 }
                subcommand("help") {
                    sendClientMessage("/ma config, /ma map, /ma blessings, /ma subtitles, /ma hotkeys, /ma terminals, /ma dragons, /ma leap, /ma scan, /ma status, /ma pb [floor], /ma af")
                }
                val pb = literal("pb").executes { DungeonRecords.show(); 1 }
                for (floor in Floor.entries) {
                    for (code in listOf(floor.displayName.lowercase(), floor.displayName)) {
                        pb.then(literal(code).executes { DungeonRecords.show(floor); 1 })
                    }
                }
                root.then(pb)
                subcommand("status") {
                    sendClientMessage(Dungeon.mapStatus())
                    if (Location.inDungeons) sendClientMessage(Dungeon.status())
                }
                subcommand("scan") {
                    DungeonScan.scan(manual = true)
                }
                subcommand("af") { Autofisher.toggle() }
                subcommand("autofisher") { Autofisher.toggle() }
                dispatcher.register(root)
            }
        }
    }

    fun reset() {
        openSettings = null
    }
}
