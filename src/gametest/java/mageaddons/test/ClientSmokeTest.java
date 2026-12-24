package mageaddons.test;

import mageaddons.config.SettingsKt;
import mageaddons.features.dungeon.blessings.BlessingDisplay;
import mageaddons.features.dungeon.Dungeon;
import mageaddons.features.dungeon.map.MapUpdate;
import mageaddons.features.dungeon.RunInformation;
import mageaddons.utils.MapLayout;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import mageaddons.utils.Location;
import mageaddons.utils.TabList;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public class ClientSmokeTest implements FabricClientGameTest {
    private static MouseButtonEvent left(int x, int y) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
    }

    private static void click(Screen screen, int x, int y) {
        screen.mouseClicked(left(x, y), false);
        screen.mouseReleased(left(x, y));
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        context.waitForScreen(TitleScreen.class);
        try (var world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            WorldScanSmokeTest.run(context);
            MapSmokeTest.run(context);
            context.runOnClient(client -> {
                var commands = ClientCommands.getActiveDispatcher().getRoot();
                if (commands.getChild("ma") == null || commands.getChild("mageaddons") == null) {
                    throw new AssertionError("MageAddons commands missing");
                }
                client.gui.hud.getTabList().setFooter(Component.literal("Blessing of Power XIV   Blessing of Time V\nBlessing of Stone XII   Blessing of Wisdom VII   Blessing of Life XV"));
                if (!TabList.INSTANCE.footer().contains("Power XIV")) throw new AssertionError("Tab footer");
                SettingsKt.getConfig().setDisplayLife(true);
                SettingsKt.getConfig().setDisplayStone(true);
                SettingsKt.getConfig().setDisplayWisdom(true);
                SettingsKt.getConfig().setPowerColor(new mageaddons.config.Settings().getPowerColor());
                SettingsKt.getConfig().setBlessingX(170);
                SettingsKt.getConfig().setBlessingY(10);
                SettingsKt.getConfig().setBlessingScale(1f);
                SettingsKt.getConfig().setBlessingStats(1);
                SettingsKt.getConfig().setBlessingRoman(false);
                SettingsKt.getConfig().setForceSkyblock(true);
                SettingsKt.getConfig().setBlessingDisplay(true);
                SettingsKt.getConfig().setMapScale(1.0f);
                SettingsKt.getConfig().setWitherDoorESP(1);
            });
            context.waitTicks(15);
            context.runOnClient(client -> {
                if (!Location.INSTANCE.getInDungeons()) throw new AssertionError("Test dungeon not active");
                Dungeon.INSTANCE.onMessage("A Wither Key was picked up!");
                if (Dungeon.INSTANCE.getKeys() != 1) throw new AssertionError("Key tracking");
            });
            context.runOnClient(client -> {
                // Synthetic 128x128 map in the vanilla world, no live server required.
                byte[] pixels = new byte[128 * 128];
                int[][] colors = {
                    {30, 63, 66, 63, 74, 63}, {63, 63, 63, 82, 63, 62}, {63, 66, 63, 63, 63, 63},
                    {63, 63, 63, 63, 66, 63}, {63, 63, 63, 85, 63, 63}, {63, 62, 85, 85, 63, 18}
                };
                for (int row = 0; row < 6; row++) {
                    for (int col = 0; col < 6; col++) {
                        int index = (13 + row * 20) * 128 + 13 + col * 20;
                        byte color = (byte) colors[row][col];
                        pixels[index - 7 * 129] = color;
                        pixels[index] = color == 63 && row < 3 ? (byte) (col % 2 == 0 ? 30 : 34) : color;
                        if (col < 5 && (row + col) % 3 != 1) pixels[index + 10] = 63;
                        if (row < 5 && (row + col) % 4 != 1) pixels[index + 1280] = 63;
                    }
                }
                pixels[13 * 128 + 23] = 119;
                MapUpdate.INSTANCE.applyMap(pixels, new MapLayout(5, 5, 16));
                if (Dungeon.INSTANCE.getRooms().size() != 36) throw new AssertionError("Map room count");
                RunInformation.INSTANCE.update(List.of("Cleared: 88% (276)", "Secrets Found: 41/53", "Crypts: 5"));
            });
            context.waitTicks(5);
            context.takeScreenshot("dungeon");
            context.runOnClient(client -> client.getConnection().sendCommand("ma config"));
            context.waitTicks(5);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                if (screen == null || !screen.getTitle().getString().equals("MageAddons")) {
                    throw new AssertionError("Config command did not open settings");
                }
            });
            context.takeScreenshot("settings");
            context.runOnClient(client -> click(client.gui.screen(), 50, 147));
            context.waitTicks(3);
            context.takeScreenshot("blessing-menu");
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 54, 44);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                screen.mouseClicked(left(178, 17), false);
                screen.mouseDragged(left(205, 32), 27, 15);
                screen.mouseReleased(left(205, 32));
                screen.mouseScrolled(205, 32, 0, 2);
            });
            context.waitTicks(3);
            context.takeScreenshot("blessing-preview");
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 40, screen.height - 14);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 60, 20);
            });
            context.getInput().typeChars("roman");
            context.waitTicks(3);
            context.takeScreenshot("search");
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 54, 68);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 52, screen.height - 19);
                var settings = SettingsKt.getConfig();
                if (!settings.getBlessingRoman() || settings.getBlessingX() != 197 ||
                    settings.getBlessingY() != 25 || Math.abs(settings.getBlessingScale() - 1.1f) > 0.001f)
                    throw new AssertionError("Menu search, toggle, HUD placement or save failed");
                client.getConnection().sendCommand("ma blessings");
            });
            context.waitTicks(4);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 54, 94);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width / 2, (screen.height - 90) / 2 + 70);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 52, screen.height - 19);
                if (SettingsKt.getConfig().getBlessingStats() != 2) throw new AssertionError("Dropdown");
            });
            context.waitTicks(5);
            context.takeScreenshot("effects");
            context.runOnClient(client -> client.getConnection().sendCommand("ma blessings"));
            context.waitTicks(4);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 60, 20);
            });
            context.getInput().typeChars("power color");
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 54, 68);
            });
            context.waitTicks(3);
            context.getInput().typeChars("#FF89ABCD");
            context.waitTicks(3);
            context.takeScreenshot("color");
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width / 2 + 83, (screen.height - 149) / 2 + 134);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 52, screen.height - 19);
                if (SettingsKt.getConfig().getPowerColor().rgb() != 0xFF89ABCD)
                    throw new AssertionError("Color editor");
                client.getConnection().sendCommand("ma blessings");
            });
            context.waitTicks(4);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 54, 68);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
                var screen = client.gui.screen();
                click(screen, screen.width - 113, screen.height - 19);
                if (!SettingsKt.getConfig().getBlessingDisplay() || client.gui.screen() != null)
                    throw new AssertionError("Cancel must discard the changed toggle");
            });
            BlockVisualSmokeTest.run(context);
            SubtitleSmokeTest.run(context);
            HotkeySmokeTest.run(context);
            DungeonToolsSmokeTest.run(context);
            LayoutSmokeTest.run(context);
        }
        context.waitForScreen(TitleScreen.class);
        context.runOnClient(client -> {
            if (Location.INSTANCE.getInDungeons() || Dungeon.INSTANCE.getKeys() != 0
                    || !BlessingDisplay.INSTANCE.getBlessings().isEmpty())
                throw new AssertionError("Dungeon data was not cleared on disconnect");
        });
    }
}
