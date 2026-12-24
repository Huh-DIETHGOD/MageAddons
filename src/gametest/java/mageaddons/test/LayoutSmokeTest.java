package mageaddons.test;

import mageaddons.config.ConfigKt;
import mageaddons.config.Section;
import mageaddons.config.SettingsKt;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

/** Exercise odd widths, large GUI scale and clamped window sizes after the workflow checks. */
final class LayoutSmokeTest {
    static void run(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.getConnection().sendCommand("ma map");
        });
        ctx.waitTicks(4);
        ctx.getInput().resizeWindow(642, 480);
        ctx.waitTicks(5);
        ctx.runOnClient(mc -> {
            var screen = mc.gui.screen();
            if (screen == null || !screen.getTitle().getString().equals("MageAddons"))
                throw new AssertionError("Map settings missing");
            System.out.println("Compact UI " + screen.width + "x" + screen.height);
            screen.mouseScrolled(screen.width - 34, 99, 0, -1.45);
        });
        ctx.waitTicks(3);
        ctx.takeScreenshot("map-settings-compact");
        ctx.runOnClient(mc -> mc.gui.setScreen(ConfigKt.createConfigScreen(SettingsKt.getConfig(), null, Section.HOTKEYS)));
        ctx.waitTicks(3);
        ctx.takeScreenshot("hotkeys-compact");
        ctx.runOnClient(mc -> mc.gui.setScreen(ConfigKt.createConfigScreen(SettingsKt.getConfig(), null, Section.SUBTITLES)));
        ctx.waitTicks(3);
        ctx.runOnClient(mc -> {
            var screen = mc.gui.screen();
            var event = new MouseButtonEvent(screen.width - 54, (screen.height - Math.min(screen.height - 14, 383)) / 2 + 38,
                    new MouseButtonInfo(1, 0));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
        });
        ctx.waitTicks(4);
        ctx.takeScreenshot("subtitles-compact");
        ctx.runOnClient(mc -> mc.gui.setScreen(ConfigKt.createConfigScreen(SettingsKt.getConfig(), null, Section.GENERAL)));
        ctx.getInput().resizeWindow(1365, 805);
        ctx.waitTicks(6);
        ctx.runOnClient(mc -> System.out.println("Wide UI " + mc.gui.screen().width + "x" + mc.gui.screen().height));
        ctx.takeScreenshot("settings-wide");
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        ctx.getInput().resizeWindow(854, 480);
        ctx.waitTicks(3);
    }
}
