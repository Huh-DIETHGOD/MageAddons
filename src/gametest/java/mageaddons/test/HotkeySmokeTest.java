package mageaddons.test;

import mageaddons.config.Settings;
import mageaddons.config.SettingsKt;
import mageaddons.config.SettingsStore;
import mageaddons.features.hotkeys.Chord;
import mageaddons.features.hotkeys.HotkeyRule;
import mageaddons.features.hotkeys.HotkeyScope;
import mageaddons.ui.HotkeyEditor;
import mageaddons.ui.MageConfigScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.ArrayList;
import java.util.List;

import static com.mojang.blaze3d.platform.InputConstants.*;

/** Uses the integrated server and a test-only packet observer. Never connects to Hypixel. */
public final class HotkeySmokeTest {
    public static boolean recording;
    public static final List<String> commands = new ArrayList<>();

    private static void check(boolean value, String step) {
        if (!value) throw new AssertionError("Hotkeys: " + step + ", commands " + commands);
    }

    private static void click(ClientGameTestContext ctx, int x, int y) {
        ctx.runOnClient(mc -> {
            var screen = mc.gui.screen();
            check(screen != null, "no menu at " + x + ", " + y);
            var event = new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
        });
        ctx.waitTicks(2);
    }

    private static void key(Minecraft mc, int action, int mods) {
        mc.keyboardHandler.keyPress(mc.getWindow().handle(), action, new KeyEvent(KEY_J, 'j', mods, action == REPEAT));
    }

    static void run(ClientGameTestContext ctx) {
        var settings = SettingsKt.getConfig();
        var saved = settings.getHotkeys();
        var enabled = settings.getHotkeysEnabled();
        var fake = settings.getForceSkyblock();
        try {
            ctx.runOnClient(mc -> {
                settings.setHotkeys(new Settings().getHotkeys());
                settings.setHotkeysEnabled(false);
                commands.clear();
                recording = true;
                mc.getConnection().sendCommand("ma hotkeys");
            });
            ctx.waitTicks(4);
            click(ctx, 380, 68); // master switch
            click(ctx, 365, 44); // new
            ctx.getInput().typeChars("World time");
            click(ctx, 62, 66); // record
            ctx.getInput().pressKey(KEY_J);
            click(ctx, 45, 108);
            ctx.getInput().typeChars("time query daytime");
            click(ctx, 268, 150); // any world
            ctx.takeScreenshot("hotkey-editor");
            click(ctx, 365, 213); // apply
            ctx.runOnClient(mc -> check(!settings.getHotkeysEnabled() && settings.getHotkeys().size() == 2, "draft"));
            click(ctx, 365, 44);
            ctx.getInput().typeChars("Manage hotkeys");
            click(ctx, 55, 108);
            ctx.getInput().typeChars("/ma hotkeys");
            click(ctx, 268, 150);
            click(ctx, 62, 66);
            ctx.getInput().pressKey(KEY_J);
            click(ctx, 365, 213);
            ctx.runOnClient(mc -> check(mc.gui.screen() instanceof HotkeyEditor, "duplicate key allowed"));
            ctx.takeScreenshot("hotkey-duplicate");
            click(ctx, 62, 66);
            ctx.runOnClient(mc -> { key(mc, PRESS, MOD_CONTROL); key(mc, RELEASE, MOD_CONTROL); });
            ctx.waitTicks(3);
            ctx.takeScreenshot("hotkey-combo");
            click(ctx, 365, 213);
            ctx.takeScreenshot("hotkey-list");
            click(ctx, 375, 220); // save
            ctx.runOnClient(mc -> {
                check(settings.getHotkeysEnabled() && settings.getHotkeys().size() == 4, "save");
                var disk = SettingsStore.INSTANCE.read(FabricLoader.getInstance().getConfigDir().resolve("mageaddons.json"));
                check(disk != null && disk.getHotkeysEnabled() && disk.getHotkeys().equals(settings.getHotkeys()), "reload");
                var rule = settings.getHotkeys().get(2);
                check(rule.command().equals("/time query daytime") && rule.scope() == HotkeyScope.ANY &&
                    rule.chord().key() == KEY_J && rule.name().equals("World time"), "stored " + rule);
                check(commands.isEmpty(), "unexpected command from editor");
                key(mc, PRESS, 0);
                key(mc, REPEAT, 0);
                key(mc, RELEASE, 0);
                key(mc, PRESS, 0);
                key(mc, RELEASE, 0);
                check(commands.equals(List.of("time query daytime")), "single dispatch and cooldown");
                key(mc, PRESS, MOD_CONTROL);
                key(mc, RELEASE, MOD_CONTROL);
            });
            ctx.waitTicks(5);
            ctx.runOnClient(mc -> check(mc.gui.screen() instanceof MageConfigScreen, "client command binding"));
            ctx.getInput().pressKey(KEY_J);
            click(ctx, 385, 146); // edit third rule
            click(ctx, 62, 66);
            ctx.getInput().pressKey(KEY_K);
            click(ctx, 365, 213);
            click(ctx, 375, 220);
            ctx.runOnClient(mc -> {
                check(settings.getHotkeys().get(2).chord().key() == KEY_K, "editing an existing key");
                mc.getConnection().sendCommand("ma hotkeys");
            });
            ctx.waitTicks(4);
            click(ctx, 385, 146);
            click(ctx, 51, 212); // delete
            click(ctx, 365, 213); // confirm
            click(ctx, 308, 220); // cancel whole draft
            ctx.runOnClient(mc -> {
                check(mc.gui.screen() == null && settings.getHotkeys().size() == 4, "cancel deletion");
            });
            ctx.getInput().pressKey(KEY_T);
            ctx.waitTicks(4);
            ctx.runOnClient(mc -> check(mc.gui.screen() != null, "open chat"));
            ctx.getInput().pressKey(KEY_K);
            ctx.getInput().pressKey(KEY_ESCAPE);
            ctx.waitTicks(4);
            ctx.runOnClient(mc -> {
                check(mc.gui.screen() == null && commands.size() == 1, "key fired while typing in chat");
                settings.setForceSkyblock(true);
                var scoped = new HotkeyRule("Scoped", "/time query daytime", new Chord(KEY_J, 0),
                        true, HotkeyScope.DUNGEON, 0);
                settings.setHotkeys(List.of(scoped));
                key(mc, PRESS, 0);
                key(mc, RELEASE, 0);
                check(commands.size() == 1, "menu, client command or fake floor sent a command");
                BlockVisualSmokeTest.fixture = true;
                var board = mc.level.getScoreboard();
                var objective = board.addObjective("SBScoreboard", ObjectiveCriteria.DUMMY,
                        Component.literal("SKYBLOCK"), ObjectiveCriteria.RenderType.INTEGER, false, null);
                board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("⏣ The Catacombs (M7)"), objective).set(1);
                key(mc, PRESS, 0);
                key(mc, REPEAT, 0);
                key(mc, RELEASE, 0);
                check(commands.size() == 2, "dungeon command, no repeat at zero cooldown");
                settings.setHotkeysEnabled(false);
                key(mc, PRESS, 0);
                key(mc, RELEASE, 0);
                check(commands.size() == 2, "master disable");
                settings.setHotkeysEnabled(true);
                settings.setHotkeys(new Settings().getHotkeys().stream().map(rule ->
                    new HotkeyRule(rule.name(), rule.command(), rule.chord(), true, rule.scope(), 0)).toList());
                for (int code : new int[]{KEY_R, KEY_X}) {
                    var event = new KeyEvent(code, code == KEY_R ? 'r' : 'x', 0, false);
                    mc.keyboardHandler.keyPress(mc.getWindow().handle(), PRESS, event);
                    mc.keyboardHandler.keyPress(mc.getWindow().handle(), RELEASE, event);
                }
                check(commands.subList(2, commands.size()).equals(List.of("equipment", "wardrobe")), "presets");
                settings.setHotkeys(List.of(scoped));
                board.removeObjective(objective);
                key(mc, PRESS, 0);
                key(mc, RELEASE, 0);
                check(commands.size() == 4, "stale floor");
            });
            System.out.println("Hotkey editor, modifiers, local and server commands, duplicate keys, scope and cooldown passed.");
        } finally {
            ctx.runOnClient(mc -> {
                recording = false;
                BlockVisualSmokeTest.fixture = false;
                settings.setForceSkyblock(fake);
                settings.setHotkeys(saved);
                settings.setHotkeysEnabled(enabled);
                Settings.Companion.save(FabricLoader.getInstance().getConfigDir().resolve("mageaddons.json"));
            });
        }
    }
}
