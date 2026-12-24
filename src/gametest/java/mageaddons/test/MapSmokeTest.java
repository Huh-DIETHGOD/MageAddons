package mageaddons.test;

import java.util.List;
import mageaddons.config.ConfigDraft;
import mageaddons.config.SettingsKt;
import mageaddons.core.Floor;
import mageaddons.core.map.RoomState;
import mageaddons.features.dungeon.Dungeon;
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals;
import mageaddons.features.dungeon.map.MapUpdate;
import mageaddons.utils.Location;
import mageaddons.utils.Scoreboard;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Exercise the normal client scoreboard and map update handlers with no Force SkyBlock or direct applyMap. */
final class MapSmokeTest {
    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static ClientboundMapItemDataPacket update(int id, MapPatch patch) {
        return new ClientboundMapItemDataPacket(new MapId(id), (byte) 0, false, List.of(), patch);
    }

    private static byte[] dungeonMap() {
        byte[] pixels = new byte[128 * 128];
        int[][] colors = {{30,63,66,63,74,85}, {63,85,63,82,63,62}, {63,66,63,63,85,85},
            {63,63,63,63,66,85}, {63,63,63,85,63,85}, {63,62,85,85,63,18}};
        for (int row = 0; row < 6; row++) for (int col = 0; col < 6; col++) {
            int start = (5 + row * 20) * 128 + 5 + col * 20;
            for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                pixels[start + 128 * z + x] = (byte) colors[row][col];
            int center = start + 8 * 129;
            if (col < 5 && (row + col) % 3 != 1) pixels[center + 10] = 63;
            if (row < 5 && (row + col) % 4 != 1) pixels[center + 1280] = 63;
            if (colors[row][col] == 63 && row < 3) pixels[center] = (byte) (col % 2 == 0 ? 30 : 34);
        }
        return pixels;
    }

    static void run(ClientGameTestContext ctx) {
        var config = SettingsKt.getConfig();
        var saved = new ConfigDraft(config);
        try {
            ctx.runOnClient(mc -> {
                config.setForceSkyblock(false);
                config.setAutoScan(false);
                config.setMapEnabled(true);
                config.setMapHideInBoss(false);
                config.setBlessingDisplay(false);
                config.setMapX(10);
                config.setMapY(10);
                config.setMapScale(1.25f);
                mc.gui.hud.getChat().clearMessages(false);
                BlockVisualSmokeTest.fixture = true;
                Dungeon.INSTANCE.reset();
                Location.INSTANCE.reset();
                var board = mc.level.getScoreboard();
                var objective = board.addObjective("SBScoreboard", ObjectiveCriteria.DUMMY,
                    Component.literal("SKYBLOCK"), ObjectiveCriteria.RenderType.INTEGER, false, null);
                board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
                String spacer = "🍫";
                var team = board.addPlayerTeam("team_4");
                team.setPlayerPrefix(Component.literal("⏣ The Cata"));
                team.setPlayerSuffix(Component.literal("combs (F7)"));
                board.addPlayerToTeam(spacer, team);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly(spacer), objective).set(2);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("Cleared: 42% (172)"), objective).set(1);
                var unrelated = new ItemStack(Items.FILLED_MAP);
                unrelated.set(DataComponents.MAP_ID, new MapId(71));
                mc.player.getInventory().setItem(1, unrelated);
                mc.getConnection().handleMapItemData(update(71, new MapPatch(0, 0, 128, 128, new byte[16384])));
                // The real map can arrive before the first dungeon tick, without a stack in inventory.
                mc.getConnection().handleMapItemData(update(72, new MapPatch(0, 0, 128, 128, dungeonMap())));
                Dungeon.INSTANCE.update();
                check(Location.INSTANCE.getCurrentDungeon() == Floor.F7, "Split floor missed " + Scoreboard.INSTANCE.read());
                check(Dungeon.INSTANCE.getRooms().size() == 36, "Wrong map, rooms " + Dungeon.INSTANCE.getRooms().size());
                mc.getConnection().handleMapItemData(update(72, new MapPatch(53,13,1,1,new byte[]{18})));
                Dungeon.INSTANCE.update();
                check(Dungeon.INSTANCE.getTiles()[4].getState() == RoomState.FAILED, "Partial map update missed");
            });
            ctx.waitTicks(5);
            ctx.takeScreenshot("map-hud");
            ctx.runOnClient(mc -> {
                config.setMapX(4096);
                config.setMapY(4096);
                config.setMapScale(4f);
            });
            ctx.waitTicks(3);
            ctx.takeScreenshot("map-bounds");
            ctx.runOnClient(mc -> {
                var board = mc.level.getScoreboard();
                var team = board.getPlayerTeam("team_4");
                team.setPlayerPrefix(Component.literal("Time Elapsed: 3m "));
                team.setPlayerSuffix(Component.literal("40s"));
                for (int i = 0; i < 5; i++) Dungeon.INSTANCE.update();
                check(Dungeon.INSTANCE.getMapOnly() && Dungeon.INSTANCE.getRooms().size() == 36, "Missing map fallback");
                check(!Location.INSTANCE.getInDungeons() && DungeonBlockVisuals.INSTANCE.getFloor() == null,
                        "Map fallback leaked into active dungeon features");
                team.setPlayerPrefix(Component.literal("Area: Dungeon Hub"));
                team.setPlayerSuffix(Component.empty());
                Dungeon.INSTANCE.update();
                check(!Dungeon.INSTANCE.getMapOnly() && !MapUpdate.INSTANCE.getHasMap() &&
                        Dungeon.INSTANCE.getRooms().isEmpty(), "Hub retained map data");
                // Upon reentry, the map is already cached. Read the Magical Map in the last
                // hotbar slot without a new update and with an unrelated map earlier in the inventory.
                var magical = new ItemStack(Items.FILLED_MAP);
                magical.set(DataComponents.MAP_ID, new MapId(72));
                mc.player.getInventory().setItem(8, magical);
                team.setPlayerPrefix(Component.literal("⏣ The Catacombs (M"));
                team.setPlayerSuffix(Component.literal("7)"));
                Dungeon.INSTANCE.update();
                check(Location.INSTANCE.getCurrentDungeon() == Floor.M7 && Dungeon.INSTANCE.getRooms().size() == 36,
                        "Missed Magical Map in inventory");
            });
        } finally {
            ctx.runOnClient(mc -> {
                var board = mc.level.getScoreboard();
                var objective = board.getObjective("SBScoreboard");
                if (objective != null) board.removeObjective(objective);
                var team = board.getPlayerTeam("team_4");
                if (team != null) board.removePlayerTeam(team);
                mc.player.getInventory().setItem(1, ItemStack.EMPTY);
                mc.player.getInventory().setItem(8, ItemStack.EMPTY);
                BlockVisualSmokeTest.fixture = false;
                saved.apply();
                Location.INSTANCE.reset();
                Dungeon.INSTANCE.reset();
            });
        }
        System.out.println("Map HUD: split team score, early map, unrelated item, partial update, bounds, fallback, hub cleanup and reentry passed.");
    }
}
