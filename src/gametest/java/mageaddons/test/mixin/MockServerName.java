package mageaddons.test.mixin;

import mageaddons.test.BlockVisualSmokeTest;
import mageaddons.utils.Location;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Only the host string supplied to our own detector. The game still uses its isolated singleplayer level.
@Mixin(Location.class)
abstract class MockServerName {
    @ModifyVariable(method = "isHypixel", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private String mageaddonsTest$host(String original) {
        return BlockVisualSmokeTest.fixture ? "mc.hypixel.net" : original;
    }
}
