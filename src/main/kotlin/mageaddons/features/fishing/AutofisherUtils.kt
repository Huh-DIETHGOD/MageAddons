package mageaddons.features.fishing

import mageaddons.mc
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.world.item.Items

object AutofisherUtils {
    fun isHoldingRod() = mc.player?.mainHandItem?.item == Items.FISHING_ROD

    fun useRod() {
        if (mc.hasSingleplayerServer() && mc.gui.screen() == null && isHoldingRod()) {
            KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyUse))
        }
    }
}
