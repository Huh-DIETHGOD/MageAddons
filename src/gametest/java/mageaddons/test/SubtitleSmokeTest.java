package mageaddons.test;

import mageaddons.config.Settings;
import mageaddons.config.SettingsKt;
import mageaddons.features.dungeon.subtitles.ChatSubtitles;
import mageaddons.features.dungeon.Dungeon;
import mageaddons.features.dungeon.subtitles.SubtitleCaption;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.time.Instant;
import java.util.List;

final class SubtitleSmokeTest {
    private static MouseButtonEvent left(int x, int y) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
    }

    private static void click(ClientGameTestContext context, int x, int y) {
        context.runOnClient(mc -> {
            Screen screen = mc.gui.screen();
            if (screen == null) throw new AssertionError("No screen at " + x + "," + y);
            screen.mouseClicked(left(x, y), false);
            screen.mouseReleased(left(x, y));
        });
        context.waitTicks(2);
    }

    private static void message(boolean overlay) {
        ClientReceiveMessageEvents.GAME.invoker().onReceiveGameMessage(
                Component.literal("§eA Wither Key was picked up!"), overlay);
    }

    static void run(ClientGameTestContext context) {
        var settings = SettingsKt.getConfig();
        var previousRules = settings.getSubtitleRules();
        var enabled = settings.getChatSubtitles();
        var service = ChatSubtitles.INSTANCE;
        try {
            context.runOnClient(mc -> {
                settings.setSubtitleRules(List.of());
                settings.setChatSubtitles(false);
                settings.setAutoScan(false);
                settings.setMapEnabled(false);
                mc.getConnection().sendCommand("ma subtitles");
            });
            context.waitTicks(4);
            click(context, 365, 44);
            click(context, 55, 62);
            context.getInput().typeChars("Wither Key");
            click(context, 60, 100);
            click(context, 126, 121); // gold swatch
            click(context, 318, 121); // bold
            context.runOnClient(mc -> "已获得凋灵钥匙".codePoints().forEach(c -> mc.gui.screen().charTyped(new CharacterEvent(c))));
            click(context, 389, 81); // newline
            context.getInput().typeChars("&#64FFE0{floor} &f");
            context.runOnClient(mc -> "去开门！".codePoints().forEach(c -> mc.gui.screen().charTyped(new CharacterEvent(c))));
            context.waitTicks(3);
            context.takeScreenshot("subtitle-editor");
            click(context, 374, 19);
            click(context, 329, 96); // background
            context.takeScreenshot("subtitle-display");
            click(context, 54, 219);
            context.runOnClient(mc -> {
                var screen = mc.gui.screen();
                screen.mouseClicked(left(210, 90), false);
                screen.mouseDragged(left(210, 75), 0, -15);
                screen.mouseReleased(left(210, 75));
                screen.mouseScrolled(210, 106, 0, 2);
            });
            context.waitTicks(3);
            context.takeScreenshot("subtitle-preview");
            click(context, 338, 225); // replay
            click(context, 397, 225);
            click(context, 383, 219);
            context.takeScreenshot("subtitle-list");
            click(context, 375, 220);
            context.runOnClient(mc -> {
                if (!settings.getChatSubtitles() || settings.getSubtitleRules().size() != 1)
                    throw new AssertionError("Subtitle rule was not saved");
                var rule = settings.getSubtitleRules().getFirst();
                if (!rule.trigger().equals("Wither Key") ||
                        !rule.text().equals("&6&l已获得凋灵钥匙\\n&#64FFE0{floor} &f去开门！") ||
                        !rule.background() || Math.abs(rule.scale() - 2.2f) > .001f || rule.y() >= .35f)
                    throw new AssertionError("Wrong subtitle settings " + rule);
                var rich = new SubtitleCaption("§a&lHi&r\\n&#33BB99{message} && {floor}", "&4Fake", "M7").getLines();
                var first = rich.getFirst().getSiblings().getFirst().getStyle();
                if (!first.isBold() || first.getColor().getValue() != 0x55FF55 ||
                    !rich.getLast().getString().equals("&4Fake & M7") ||
                    rich.getLast().getSiblings().getFirst().getStyle().getColor().getValue() != 0x33BB99)
                    throw new AssertionError("Subtitle formatting or escaping");
                message(false);
                if (service.active() != null) throw new AssertionError("Triggered outside a dungeon");
                BlockVisualSmokeTest.fixture = true;
                var board = mc.level.getScoreboard();
                var objective = board.addObjective("SBScoreboard", ObjectiveCriteria.DUMMY,
                    Component.literal("SKYBLOCK"), ObjectiveCriteria.RenderType.INTEGER, false, null);
                board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("⏣ The Catacombs (F7)"), objective).set(1);
                Dungeon.INSTANCE.update();
                message(true);
                if (service.active() != null) throw new AssertionError("Action bar triggered subtitle");
                message(false);
                if (service.active() == null) throw new AssertionError("Game message failed");
            });
            context.waitTicks(10);
            context.takeScreenshot("subtitle-live");
            context.runOnClient(mc -> {
                service.clear();
                ClientReceiveMessageEvents.CHAT.invoker().onReceiveChatMessage(
                    Component.literal("Party > Test: Wither Key"), null, null, ChatType.bind(ChatType.CHAT, mc.player), Instant.now());
                if (service.active() == null) throw new AssertionError("Player chat failed");
                var board = mc.level.getScoreboard();
                board.removeObjective(board.getDisplayObjective(DisplaySlot.SIDEBAR));
                BlockVisualSmokeTest.fixture = false;
                Dungeon.INSTANCE.update();
                if (service.active() != null) throw new AssertionError("Subtitle survived dungeon exit");
                mc.getConnection().sendCommand("ma subtitles");
            });
            context.waitTicks(4);
            click(context, 380, 94); // edit
            click(context, 138, 219); // delete
            click(context, 381, 219); // confirm
            click(context, 308, 220); // cancel entire draft
            context.runOnClient(mc -> {
                if (settings.getSubtitleRules().size() != 1 || mc.gui.screen() != null)
                    throw new AssertionError("Cancel did not preserve rule");
            });
            System.out.println("Subtitle editor, formatted HUD, both message events, overlay exclusion, dungeon exit and draft checks passed.");
        } finally {
            context.runOnClient(mc -> {
                BlockVisualSmokeTest.fixture = false;
                settings.setSubtitleRules(previousRules);
                settings.setChatSubtitles(enabled);
                settings.setAutoScan(true);
                settings.setMapEnabled(true);
                Settings.Companion.save(FabricLoader.getInstance().getConfigDir().resolve("mageaddons.json"));
            });
        }
    }
}
