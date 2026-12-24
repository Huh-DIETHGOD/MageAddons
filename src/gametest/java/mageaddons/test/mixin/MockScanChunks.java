package mageaddons.test.mixin;

import mageaddons.test.WorldScanSmokeTest;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Isolate the test grid without moving a player, generating terrain, or changing any world. */
@Mixin(ChunkSource.class)
abstract class MockScanChunks {
    @Inject(method = "getChunkNow", at = @At("HEAD"), cancellable = true)
    private void mageaddonsTest$cached(int x, int z, CallbackInfoReturnable<LevelChunk> cir) {
        if (WorldScanSmokeTest.scanning && (Object) this instanceof ClientChunkCache &&
                x >= -12 && x <= -2 && z >= -12 && z <= -2)
            cir.setReturnValue(WorldScanSmokeTest.chunks[(z + 12) * 11 + x + 12]);
    }
}
