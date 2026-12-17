package mageaddons.test.mixin;

import mageaddons.test.BlockVisualSmokeTest;
import mageaddons.test.HotkeySmokeTest;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Test-only observer. Never cancel, edit or generate packets.
@Mixin(Connection.class)
abstract class PacketCounter {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V",
            at = @At("HEAD"))
    private void mageaddonsTest$count(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
        if (packet instanceof ServerboundChatCommandPacket command && HotkeySmokeTest.recording)
            HotkeySmokeTest.commands.add(command.command());
        if (Thread.currentThread() == BlockVisualSmokeTest.observedThread)
            BlockVisualSmokeTest.sent++;
    }
}
