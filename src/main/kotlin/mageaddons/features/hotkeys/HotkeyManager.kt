package mageaddons.features.hotkeys

import com.mojang.blaze3d.platform.InputConstants
import mageaddons.config.Config
import mageaddons.mc
import mageaddons.utils.Location
import mageaddons.utils.Scoreboard
import mageaddons.utils.TabList
import net.minecraft.client.input.KeyEvent
import net.minecraft.util.Util

/** Dispatch only the physical press. Never poll held keys or queue commands across screens. */
object HotkeyManager {
    private val session = HotkeySession()

    @JvmStatic
    fun onPress(action: Int, event: KeyEvent) {
        if (action != InputConstants.PRESS || event.repeat() || !Config.hotkeysEnabled) return
        if (mc.level == null || mc.player == null || mc.gui.screen() != null || mc.gui.overlay() != null) return
        val connection = mc.connection ?: return
        val chord = Chord.from(event.key(), event.modifiers())
        val command = session.resolve(Config.hotkeys, chord, Util.getMillis(), ::allowed) ?: return
        // Same path as the chat box. Fabric consumes client commands before the server sees them.
        connection.sendCommand(command)
    }

    private fun allowed(scope: HotkeyScope): Boolean {
        if (scope == HotkeyScope.ANY) return true
        // Recheck live evidence only for a matching key. The HUD can show a simulated or stale floor.
        val server = mc.currentServer?.ip
        val sidebar = Scoreboard.read()
        if (scope == HotkeyScope.SKYBLOCK && sidebar.skyBlock && Location.isHypixel(server)) return true
        return Location.detect(server, sidebar, TabList.entries()) != null
    }

    fun reset() = session.clear()
}
