package mageaddons.utils

import mageaddons.mc
import mageaddons.mixins.TabOverlayAccessor
import mageaddons.utils.Utils.clean

object TabList {
    fun entries(): List<String> {
        val tab = mc.gui.hud.tabList
        return mc.connection?.listedOnlinePlayers.orEmpty().map { tab.getNameForDisplay(it).string.clean() }
    }

    fun footer(): String = (mc.gui.hud.tabList as TabOverlayAccessor).`mageaddons$getFooter`()?.string.orEmpty().clean()
}
