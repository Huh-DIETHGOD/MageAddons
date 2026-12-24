package mageaddons.mixins;

import mageaddons.features.dungeon.leap.LeapMenu;
import mageaddons.features.dungeon.terminals.TerminalOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the original menu, its server updates and its close behavior. Only a Leap card takes input. */
@Mixin(ContainerScreen.class)
abstract class DungeonContainerMixin extends AbstractContainerScreen<ChestMenu> {
    @Unique private final LeapMenu mageaddons$leap = new LeapMenu();
    @Unique private final TerminalOverlay mageaddons$terminal = new TerminalOverlay();

    private DungeonContainerMixin(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Unique private ContainerScreen mageaddons$screen() {
        return (ContainerScreen) (Object) this;
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void mageaddons$background(GuiGraphicsExtractor gui, CallbackInfo ci) {
        if (mageaddons$leap.visible(mageaddons$screen())) {
            extractTransparentBackground(gui);
            ci.cancel();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui) {
        if (mageaddons$leap.draw(mageaddons$screen(), gui)) return;
        super.extractRenderState(gui);
        mageaddons$terminal.draw(mageaddons$screen(), gui, leftPos, topPos);
    }

    @Unique private boolean mageaddons$choose(int slot) {
        // Vanilla maps the left mouse button to PICKUP, button zero.
        if (slot >= 0) slotClicked(null, slot, 0, ContainerInput.PICKUP);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (mageaddons$leap.active()) return mageaddons$choose(mageaddons$leap.mouse(mageaddons$screen(), event));
        return super.mouseClicked(event, twice);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return mageaddons$leap.release() || super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return mageaddons$leap.active() || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!mageaddons$leap.active() || event.isEscape() || minecraft.options.keyInventory.matches(event))
            return super.keyPressed(event);
        return mageaddons$choose(mageaddons$leap.key(mageaddons$screen(), event));
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        return mageaddons$leap.active() || super.keyReleased(event);
    }
}
