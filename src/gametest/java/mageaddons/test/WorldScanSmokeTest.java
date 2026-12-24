package mageaddons.test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mageaddons.config.ConfigDraft;
import mageaddons.config.SettingsKt;
import mageaddons.core.map.*;
import mageaddons.features.dungeon.Dungeon;
import mageaddons.features.dungeon.map.DungeonScan;
import mageaddons.features.dungeon.map.MapUpdate;
import mageaddons.utils.Location;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData.MapPatch;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/** Real client LevelChunks and scoreboard, synthetic center columns and no Magical Map. */
public final class WorldScanSmokeTest {
    public static final LevelChunk[] chunks = new LevelChunk[121];
    public static final Map<Integer, Integer> keys = new HashMap<>();
    public static boolean scanning;
    private static final Dungeon dungeon = Dungeon.INSTANCE;
    private static final int[] samples = {
        -16485885, 1591923028, 1591923028, -1871216735, -407233803, -1164795630,
        518379920, 1591923028, 1560740373, -448181487, -645035252, -1373895553,
        -1468156116, -811830702, -1779237820, -697416341, -1999038851, -1517679865,
        -1471076910, -531914593, -55302423, 992885012, -1149900195, -442394410,
        -1519890056, 965792061, 643669164, 1783642819, 1475692888, 945592478,
        -1129249963, 397211721, -190201621, -1764045332, 1113194131, 1898104308
    };

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason + " / " + dungeon.mapStatus());
    }

    private static void put(LevelChunk chunk, int y, Block block) {
        chunk.getSection(chunk.getSectionIndex(y)).setBlockState(7, y & 15, 7, block.defaultBlockState());
    }

    private static LevelChunk chunk(Minecraft mc, int x, int z) {
        var chunk = new LevelChunk(mc.level, new ChunkPos(x - 12, z - 12));
        chunks[z * 11 + x] = chunk;
        return chunk;
    }

    private static void room(LevelChunk chunk, int index) {
        int y = 76 + index;
        put(chunk, 125, Blocks.GOLD_BLOCK);
        put(chunk, y, Blocks.STONE);
        put(chunk, 68, Blocks.BEDROCK);
        put(chunk, 67, Blocks.BEDROCK);
        String column = "0".repeat(140 - y) + "Block{minecraft:stone}" +
            "Block{minecraft:air}".repeat(y - 69) + "Block{minecraft:bedrock}".repeat(2) + "0".repeat(55);
        keys.put(column.hashCode(), samples[index]);
    }

    private static void scan(boolean manual) {
        int before = BlockVisualSmokeTest.sent;
        BlockVisualSmokeTest.observedThread = Thread.currentThread();
        scanning = true;
        try {
            if (manual) DungeonScan.INSTANCE.scan(true);
            else dungeon.update();
        } finally {
            scanning = false;
            BlockVisualSmokeTest.observedThread = null;
        }
        check(before == BlockVisualSmokeTest.sent, "Packet sent during scan");
    }

    private static void lateMap(Minecraft mc) {
        byte[] pixels = new byte[16384];
        for (int z = 5; z <= 20; z++) {
            Arrays.fill(pixels, z * 128 + 5, z * 128 + 21, (byte) 30);
            Arrays.fill(pixels, z * 128 + 65, z * 128 + 81, (byte) 85);
        }
        pixels[13 * 128 + 63] = 85;
        var id = new MapId(73);
        mc.getConnection().handleMapItemData(new ClientboundMapItemDataPacket(
            id, (byte) 0, false, List.of(), new MapPatch(0, 0, 128, 128, pixels)));
        scan(false);
        check(MapUpdate.INSTANCE.getHasMap() && dungeon.getRooms().size() == 34, "Late patch changed room count");
        var puzzle = (Room) dungeon.getTiles()[6];
        check(puzzle.getData().getName().equals("Ice Fill") && puzzle.getState() == RoomState.UNOPENED,
            "Unopened color erased scanned puzzle");
        check(((Door) dungeon.getTiles()[5]).getType() == DoorType.WITHER, "Unopened color erased wither door");
        mc.getConnection().handleMapItemData(new ClientboundMapItemDataPacket(
            id, (byte) 0, false, List.of(), new MapPatch(73, 13, 1, 1, new byte[]{34})));
        scan(false);
        check(puzzle.getState() == RoomState.CLEARED, "Server checkmark missing");
    }

    static void run(ClientGameTestContext context) {
        var config = SettingsKt.getConfig();
        var saved = new ConfigDraft(config);
        try {
            context.runOnClient(mc -> {
                config.setForceSkyblock(false);
                config.setMapEnabled(true);
                config.setAutoScan(true);
                config.setScanChatInfo(false);
                config.setMapX(10);
                config.setMapY(10);
                config.setMapScale(1.65f);
                config.setMapRoomNames(2);
                config.setBlessingDisplay(false);
                config.setMapShowRunInformation(false);
                mc.gui.hud.getChat().clearMessages(false);
                BlockVisualSmokeTest.fixture = true;
                dungeon.reset();
                Location.INSTANCE.reset();
                var board = mc.level.getScoreboard();
                var objective = board.addObjective("SBScoreboard", ObjectiveCriteria.DUMMY,
                    Component.literal("SKYBLOCK"), ObjectiveCriteria.RenderType.INTEGER, false, null);
                board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
                room(chunk(mc, 0, 0), 0);
                put(chunk(mc, 2, 0), 77, Blocks.DIRT);
                chunk(mc, 4, 0);
                scan(false);
                check(dungeon.getRooms().isEmpty(), "Scanned outside dungeon");
                var floor = ScoreHolder.forNameOnly("⏣ The Catacombs (F7)");
                board.getOrCreatePlayerScore(floor, objective).set(1);
                scan(false);
                check(!MapUpdate.INSTANCE.getHasMap() && dungeon.getRooms().size() == 2, "Preloaded rooms missed");
                check(dungeon.getRooms().getFirst().getType() == RoomType.ENTRANCE, "Entrance fingerprint missed");
                check(dungeon.mapStatus().contains("2/36 roofs · 33 pending · 1 empty · 1 unmatched"),
                    "Unmatched or empty room incorrectly marked complete");
                room(chunks[2], 1);
                room(chunks[4], 2);
                for (int z = 0; z <= 10; z++) for (int x = 0; x <= 10; x++) {
                    if (x % 2 == 1 && z % 2 == 1 || chunks[z * 11 + x] != null) continue;
                    var c = chunk(mc, x, z);
                    if (x % 2 == 0 && z % 2 == 0) room(c, z / 2 * 6 + x / 2);
                    else if (x == 3 && z == 0 || x == 2 && z == 1) put(c, 96, Blocks.STONE);
                    else if ((x + 2 * z) % 5 != 0 || z == 0 || z == 10) {
                        put(c, x == 1 ? 81 : 73, Blocks.STONE);
                        if (x == 1 && z == 0) put(c, 69, Blocks.INFESTED_STONE);
                        if (x == 5 && z == 0) put(c, 69, Blocks.COAL_BLOCK);
                        if (x == 9 && z == 10) put(c, 69, Blocks.DYED_TERRACOTTA.red());
                    }
                    ClientChunkEvents.CHUNK_LOAD.invoker().onChunkLoad(mc.level, c);
                }
                scan(false);
                check(dungeon.mapStatus().contains("35/36 roofs"), "Chunk load callback missed");
                var unmatched = (Room) dungeon.getTiles()[2];
                check(!unmatched.getData().getIdentified() && unmatched.getUniqueRoom() ==
                    ((Room) dungeon.getTiles()[24]).getUniqueRoom(), "Roof connection missed before name match");
                for (int i = 0; i < 3; i++) scan(false);
                check(dungeon.mapStatus().contains("36/36 roofs · 0 unmatched · 60/60"), "Retry missed");
                check(dungeon.getRooms().size() == 34 && dungeon.getRooms().get(1).getTiles().size() == 3,
                    "L room counted more than once");
                check(((Door) dungeon.getTiles()[1]).getType() == DoorType.ENTRANCE, "Entrance door");
                check(((Door) dungeon.getTiles()[5]).getType() == DoorType.WITHER, "Wither door");
                check(((Door) dungeon.getTiles()[119]).getType() == DoorType.BLOOD, "Blood door");
                check(dungeon.getRooms().getLast().getType() == RoomType.BLOOD, "Far corner room");
                config.setAutoScan(false);
            });
            context.waitTicks(4);
            context.takeScreenshot("world-scan");
            context.runOnClient(mc -> {
                config.setAutoScan(true);
                lateMap(mc);
                config.setAutoScan(false);
                chunks[120] = null;
                put(chunks[5], 69, Blocks.AIR);
                scan(true);
                check(((Door) dungeon.getTiles()[5]).getOpened(), "Open door not refreshed");
                check(dungeon.getRooms().getLast().getType() == RoomType.BLOOD, "Forgot unloaded room");
                dungeon.reset();
                Location.INSTANCE.reset();
                scan(false);
                check(dungeon.getRooms().isEmpty(), "Automatic scan disabled");
                scan(true);
                check(dungeon.mapStatus().contains("Automatic scan off") && dungeon.getRooms().size() == 33,
                    "Manual scan with automatic scan off");
                config.setAutoScan(true);
                var board = mc.level.getScoreboard();
                var objective = board.getObjective("SBScoreboard");
                board.resetSinglePlayerScore(ScoreHolder.forNameOnly("⏣ The Catacombs (F7)"), objective);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("⏣ The Catacombs (M1)"), objective).set(1);
                scan(false);
                check(dungeon.mapStatus().contains("20/20 roofs") && dungeon.getTiles()[120] instanceof Unknown,
                    "Previous floor retained on M1");
                dungeon.onMessage("[BOSS] Bonzo: Test");
                check(Location.INSTANCE.getInBoss(), "Boss signal missing");
                put(chunks[5], 69, Blocks.COAL_BLOCK);
                scan(true);
                check(dungeon.mapStatus().contains("paused in boss") && ((Door) dungeon.getTiles()[5]).getType() == DoorType.NORMAL,
                    "Boss scan should pause");
            });
        } finally {
            context.runOnClient(mc -> {
                var board = mc.level.getScoreboard();
                var objective = board.getObjective("SBScoreboard");
                if (objective != null) board.removeObjective(objective);
                mc.gui.hud.getChat().clearMessages(false);
                BlockVisualSmokeTest.fixture = false;
                Arrays.fill(chunks, null);
                keys.clear();
                saved.apply();
                dungeon.reset();
                Location.INSTANCE.reset();
            });
        }
        System.out.println("World scan: preloaded, delayed, empty, unknown, L, doors, 36 roofs, late map, unload, manual, M1, boss pause and zero sends passed.");
    }
}
