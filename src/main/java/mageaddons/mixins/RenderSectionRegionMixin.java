package mageaddons.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals;
import mageaddons.features.dungeon.visuals.VisualSnapshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Only the terrain renderer's private section copy, never Level, LevelChunk or the interaction manager.
@Mixin(RenderSectionRegion.class)
abstract class RenderSectionRegionMixin {
    @Shadow @Final private ClientLevel level;
    @Unique private VisualSnapshot mageaddons$visuals;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void mageaddons$capture(CallbackInfo ci) {
        mageaddons$visuals = DungeonBlockVisuals.snapshot(level);
    }

    @ModifyReturnValue(method = "getBlockState", at = @At("RETURN"))
    private BlockState mageaddons$renderOnly(BlockState original, BlockPos pos) {
        return mageaddons$visuals == null ? original : mageaddons$visuals.model(original, pos);
    }
}
