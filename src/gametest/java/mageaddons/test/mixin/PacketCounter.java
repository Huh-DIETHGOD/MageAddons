package mageaddons.test.mixin;

import mageaddons.test.BlockVisualSmokeTest;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Test-only observer. Never cancel, edit or generate packets.
@Mixin(Connection.class)
abstract class PacketCounter {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("HEAD"))
    private void mageaddonsTest$count(CallbackInfo ci) {
        if (Thread.currentThread() == BlockVisualSmokeTest.observedThread)
            BlockVisualSmokeTest.sent++;
    }
}
