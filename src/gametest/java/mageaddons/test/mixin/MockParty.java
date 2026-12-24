package mageaddons.test.mixin;

import java.util.List;
import mageaddons.test.DungeonToolsSmokeTest;
import mageaddons.utils.TabList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TabList.class)
abstract class MockParty {
    @Inject(method = "entries", at = @At("HEAD"), cancellable = true)
    private void mageaddonsTest$party(CallbackInfoReturnable<List<String>> cir) {
        if (DungeonToolsSmokeTest.party) cir.setReturnValue(List.of(
            "[410] [MVP+] Aster ✫ (Mage XLII)", "[386] Rune (Berserk XL)",
            "[425] Quill (Archer XLV)", "[330] Juniper (DEAD)"));
    }
}
