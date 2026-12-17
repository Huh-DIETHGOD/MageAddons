package mageaddons.mixins;

import mageaddons.features.hotkeys.HotkeyManager;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
    // Vanilla has already handled screens, debug shortcuts and releases here. Keep its bindings intact.
    @Inject(method = "keyPress", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/KeyMapping;click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V"),
            require = 1)
    private void mageaddons$onGameplayKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        HotkeyManager.onPress(action, event);
    }
}
