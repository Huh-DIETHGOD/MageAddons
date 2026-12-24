package mageaddons.mixins;

import mageaddons.features.dungeon.dragons.WitherDragonManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class DragonParticlesMixin {
    @Inject(method = "handleParticleEvent", at = @At("RETURN"))
    private void mageaddons$flames(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        WitherDragonManager.onParticles(packet);
    }
}
