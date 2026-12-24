package mageaddons.mixins;

import mageaddons.features.dungeon.map.MapUpdate;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class DungeonMapMixin {
    // The vanilla client has already merged this patch into the level's full 128x128 map.
    @Inject(method = "handleMapItemData", at = @At("RETURN"), require = 1)
    private void mageaddons$rememberMap(ClientboundMapItemDataPacket packet, CallbackInfo ci) {
        if (packet.colorPatch().isPresent()) MapUpdate.remember(packet.mapId());
    }
}
