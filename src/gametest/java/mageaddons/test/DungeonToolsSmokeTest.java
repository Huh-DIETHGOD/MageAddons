package mageaddons.test;

import mageaddons.config.SettingsKt;
import mageaddons.features.dungeon.Dungeon;
import mageaddons.features.dungeon.dragons.WitherDragonManager;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import java.util.ArrayList;
import java.util.List;
import static com.mojang.blaze3d.platform.InputConstants.*;

public final class DungeonToolsSmokeTest {
    public static boolean party;
    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    /** Inspect the vanilla click boundary without submitting a fake container to the server. */
    static final class TestChest extends ContainerScreen {
        final List<Integer> picks = new ArrayList<>();
        TestChest(Minecraft mc, ChestMenu menu, String title) {
            super(menu, mc.player.getInventory(), Component.literal(title));
            mc.player.containerMenu = menu;
            mc.gui.setScreen(this);
        }

        @Override protected void slotClicked(SlotWidget widget, int slot, int button, ContainerInput type) {
            check(type == ContainerInput.PICKUP && button == 0, "Unexpected container action");
            picks.add(slot);
        }

        void head(int slot, String label) {
            var stack = new ItemStack(Items.PLAYER_HEAD);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(label));
            getMenu().getSlot(slot).set(stack);
        }
    }

    private static void click(Screen screen, int x, int y) {
        var event = new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    private static void flames(Minecraft mc, int x, int z, int count) {
        mc.getConnection().handleParticleEvent(new ClientboundLevelParticlesPacket(
            ParticleTypes.FLAME, false, false, x, 19, z, 2f, 3f, 2f, 0f, count));
    }

    static void run(ClientGameTestContext ctx) {
        var settings = SettingsKt.getConfig();
        var saved = new mageaddons.config.ConfigDraft(settings);
        try {
            ctx.runOnClient(mc -> {
                settings.setMapEnabled(false);
                settings.setForceSkyblock(false);
                settings.setAutoScan(false);
                settings.setBlessingDisplay(false);
                settings.setLeapKeys(true);
                settings.setLeapScale(1f);
                settings.setLeapSorting(0);
                settings.setLeapClassOnly(false);
            });
            for (var page : List.of("leap", "terminals", "dragons")) {
                ctx.runOnClient(mc -> mc.getConnection().sendCommand("ma " + page));
                ctx.waitTicks(4);
                ctx.runOnClient(mc -> click(mc.gui.screen(), 365, 44));
                ctx.waitTicks(3);
                ctx.runOnClient(mc -> check(mc.gui.screen().getTitle().getString().equals("Dungeon preview"), "Preview " + page));
                ctx.takeScreenshot(page + "-preview");
                ctx.runOnClient(mc -> mc.gui.screen().onClose());
                ctx.waitTicks(2);
                ctx.runOnClient(mc -> click(mc.gui.screen(), 318, 220)); // discard draft
                ctx.waitTicks(2);
            }
            ctx.runOnClient(mc -> {
                mc.gui.hud.getChat().clearMessages(false);
                BlockVisualSmokeTest.fixture = true;
                settings.setLeapMenu(true);
                settings.setDragonHelper(true);
                settings.setDragonAlerts(false);
                settings.setTerminalNumbers(2);
                settings.setTerminalSolver(true);
                var board = mc.level.getScoreboard();
                var objective = board.addObjective("SBScoreboard", ObjectiveCriteria.DUMMY,
                    Component.literal("SKYBLOCK"), ObjectiveCriteria.RenderType.INTEGER, false, null);
                board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("⏣ The Catacombs (M7)"), objective).set(1);
                Dungeon.INSTANCE.update();
                var player = mc.player;
                var old = player.position();
                player.setPos(56, 20, 80);
                try {
                    flames(mc, 27, 59, 20);
                    check(WitherDragonManager.INSTANCE.trackedColors().isEmpty(), "Pre-boss dragon");
                    Dungeon.INSTANCE.onMessage("[BOSS] The Wither King: Welcome.");
                    flames(mc, 27, 59, 19);
                    check(WitherDragonManager.INSTANCE.trackedColors().isEmpty(), "Unrelated particles");
                    flames(mc, 27, 59, 20);
                    flames(mc, 27, 59, 20);
                    flames(mc, 84, 94, 20);
                    check(WitherDragonManager.INSTANCE.trackedColors().equals(List.of("Red", "Blue")), "M7 pair");
                } finally {
                    player.setPos(old);
                }
                var menu = ChestMenu.fourRows(210, player.getInventory());
                int[] numbers = { 5, 2, 3, 7, 1, 6, 8, 10, 4, 9 };
                for (int i = 0; i < numbers.length; i++)
                    menu.getSlot(11 + i % 5 + i / 5 * 9).set(new ItemStack(Items.STAINED_GLASS_PANE.pick(DyeColor.RED), numbers[i]));
                new TestChest(mc, menu, "Click in order!");
            });
            ctx.waitTicks(4);
            ctx.takeScreenshot("terminal-live");
            ctx.runOnClient(mc -> {
                var chest = (TestChest) mc.gui.screen();
                check(chest.picks.isEmpty(), "Solver clicked autonomously");
                check(chest.getMenu().getSlot(15).getItem().getCount() == 1, "Solver modified item");
                // Vanilla resolves the hovered slot from the cursor, independently of the event coordinates.
                var window = mc.getWindow();
                int x = chest.width / 2 + 36, y = (chest.height - 186) / 2 + 44;
                mc.mouseHandler.onMove(window.handle(), (double) x * window.getScreenWidth() / chest.width,
                        (double) y * window.getScreenHeight() / chest.height, 0, 0);
                click(chest, x, y);
                check(chest.picks.equals(List.of(15)), "Manual terminal input " + chest.picks);
                party = true;
                Dungeon.INSTANCE.update();
                var leap = new TestChest(mc, ChestMenu.threeRows(211, mc.player.getInventory()), "Spirit Leap");
                leap.head(11, "[MVP+] Aster");
                leap.head(12, "Rune");
                leap.head(14, "Quill");
                leap.head(15, "Juniper");
            });
            ctx.waitTicks(4);
            ctx.takeScreenshot("leap-live");
            ctx.runOnClient(mc -> {
                var leap = (TestChest) mc.gui.screen();
                click(leap, 104, 80);
                leap.keyPressed(new KeyEvent(KEY_4, '4', 0, false));
                leap.keyPressed(new KeyEvent(KEY_4, '4', 0, true));
                leap.keyPressed(new KeyEvent(KEY_3, '3', 0, false)); // unavailable
                click(leap, 213, 120);
                check(leap.picks.equals(List.of(14, 11)), "Wrong card or repeat " + leap.picks);
                leap.head(14, "Changed");
                click(leap, 104, 80);
                check(leap.picks.size() == 2, "Stale card dispatched");
                BlockVisualSmokeTest.fixture = false; // live server changed between the frame and the click
                leap.keyPressed(new KeyEvent(KEY_4, '4', 0, false));
                check(leap.picks.size() == 2, "No longer on a dungeon server");
                BlockVisualSmokeTest.fixture = true;
                leap.keyPressed(new KeyEvent(KEY_V, 'v', 0, false));
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("leap-vanilla");
            ctx.runOnClient(mc -> {
                var leap = (TestChest) mc.gui.screen();
                leap.keyPressed(new KeyEvent(KEY_3, '3', 0, false));
                check(leap.picks.size() == 2, "Vanilla fallback failed");
                var board = mc.level.getScoreboard();
                board.removeObjective(board.getDisplayObjective(DisplaySlot.SIDEBAR));
                Dungeon.INSTANCE.update();
                check(WitherDragonManager.INSTANCE.trackedColors().isEmpty(), "Dragon leaked after exit");
            });
            System.out.println("Dungeon tools: previews, M7 particles, manual leap, repeat, stale slots, vanilla fallback passed.");
        } finally {
            ctx.runOnClient(mc -> {
                party = false;
                BlockVisualSmokeTest.fixture = false;
                mc.gui.setScreen(null);
                mc.player.containerMenu = mc.player.inventoryMenu;
                saved.apply();
                Dungeon.INSTANCE.update();
            });
        }
    }
}
