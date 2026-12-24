package mageaddons.test.mixin;

import mageaddons.test.WorldScanSmokeTest;
import mageaddons.utils.RoomDataLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The synthetic columns have their own signatures. Resolve them against real bundled metadata. */
@Mixin(RoomDataLoader.class)
abstract class MockScanKeys {
    @ModifyVariable(method = "identify", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int mageaddonsTest$sample(int original) {
        return WorldScanSmokeTest.scanning ? WorldScanSmokeTest.keys.getOrDefault(original, original) : original;
    }
}
