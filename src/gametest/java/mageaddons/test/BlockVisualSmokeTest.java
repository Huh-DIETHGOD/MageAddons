package mageaddons.test;

import mageaddons.config.ConfigKt;
import mageaddons.config.Section;
import mageaddons.config.SettingsKt;
import mageaddons.features.dungeon.Dungeon;
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals;
import mageaddons.utils.Location;
import mageaddons.core.Floor;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

public final class BlockVisualSmokeTest {
    public static boolean fixture;
    public static volatile Thread observedThread;
    public static int sent;
    private static final DungeonBlockVisuals visuals = DungeonBlockVisuals.INSTANCE;
    private static final Path script = FabricLoader.getInstance().getConfigDir().resolve(DungeonBlockVisuals.FILE);
    private static final String rules = """
        {"version":1,"rules":[
          {"from":"grass_block","to":"gold_block","floors":["M7"]},
          {"from":"grass_block","to":"lapis_block"},
          {"from":"oak_log[axis=x]","to":"birch_log[axis=z]"},
          {"pos":[3,50,-9],"to":"emerald_block"}
        ]}
        """;
    private static BlockPos pos;
    private static BlockState original;
    private static String saved;

    private static void write(String text) {
        try { Files.writeString(script, text); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }

    // Count sends only inside these synchronous operations, excluding regular game ticks.
    private static void check(ClientGameTestContext context, Consumer<Minecraft> action) {
        context.runOnClient(mc -> {
            observedThread = Thread.currentThread();
            try { action.accept(mc); }
            finally { observedThread = null; }
            if (sent != 0) throw new AssertionError("Unexpected packet send during block visual operation");
        });
    }

    private static void click(Screen screen, int x, int y) {
        var event = new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
    }

    private static void verify(Minecraft mc, BlockState expected) {
        var region = new RenderRegionCache().createRegion(mc.level, SectionPos.asLong(pos));
        if (region == null || region.getBlockState(pos) != expected)
            throw new AssertionError("Unexpected render model at " + pos + ", expected " + expected);
        if (mc.level.getBlockState(pos) != original || mc.level.getChunkAt(pos).getBlockState(pos) != original)
            throw new AssertionError("World state was modified");
    }

    static void run(ClientGameTestContext context) {
        try {
            saved = Files.readString(script);
            check(context, mc -> {
                if (visuals.getError() != null) throw new AssertionError(visuals.getError());
                var settings = SettingsKt.getConfig();
                settings.setMapEnabled(false);
                settings.setBlessingDisplay(false);
                settings.setAutoScan(false);
                settings.setDungeonBlockVisuals(false);
                var board = mc.level.getScoreboard();
                var objective = board.addObjective("SBScoreboard", ObjectiveCriteria.DUMMY,
                    Component.literal("SKYBLOCK"), ObjectiveCriteria.RenderType.INTEGER, false, null);
                board.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
                var team = board.addPlayerTeam("local_test");
                team.setPlayerPrefix(Component.literal("⏣ The Cata"));
                team.setPlayerSuffix(Component.literal("combs (M7)"));
                board.addPlayerToTeam("§a", team);
                board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("§a"), objective).set(10);
                Dungeon.INSTANCE.update();
                if (!Location.INSTANCE.getInDungeons() || visuals.getFloor() != null)
                    throw new AssertionError("Debug demo must not qualify as a real dungeon");
                pos = mc.player.blockPosition();
                while (pos.getY() > mc.level.getMinY() && !mc.level.getBlockState(pos).is(Blocks.GRASS_BLOCK))
                    pos = pos.below();
                original = mc.level.getBlockState(pos);
                if (!original.is(Blocks.GRASS_BLOCK)) throw new AssertionError("Flat test floor missing: " + pos);
                write(rules);
                settings.setDungeonBlockVisuals(true);
                visuals.load();
                verify(mc, original);
                settings.setDungeonBlockVisuals(false);
                visuals.refresh();
                mc.gui.setScreen(ConfigKt.createConfigScreen(settings, null, Section.BLOCKS));
            });
            context.waitTicks(4);
            context.takeScreenshot("blocks-locked");
            check(context, mc -> {
                var screen = mc.gui.screen();
                click(screen, screen.width - 55, 68);
                click(screen, screen.width - 52, screen.height - 19);
                if (SettingsKt.getConfig().getDungeonBlockVisuals()) throw new AssertionError("Outside toggle");
                SettingsKt.getConfig().setForceSkyblock(false);
                fixture = true;
                Dungeon.INSTANCE.update();
                if (visuals.getFloor() != Floor.M7 || Location.INSTANCE.getCurrentDungeon() != Floor.M7)
                    throw new AssertionError("26.4 team scoreboard detection: " + mageaddons.utils.Scoreboard.INSTANCE.read());
                mc.gui.setScreen(ConfigKt.createConfigScreen(SettingsKt.getConfig(), null, Section.BLOCKS));
            });
            context.waitTicks(4);
            check(context, mc -> {
                var screen = mc.gui.screen();
                click(screen, screen.width - 55, 68);
                click(screen, screen.width - 52, screen.height - 19);
                verify(mc, Blocks.GOLD_BLOCK.defaultBlockState());
                var view = DungeonBlockVisuals.snapshot(mc.level);
                var point = new BlockPos(3, 50, -9);
                if (view.model(Blocks.STONE.defaultBlockState(), point) != Blocks.EMERALD_BLOCK.defaultBlockState()
                    || view.model(Blocks.CHEST.defaultBlockState(), point) != Blocks.CHEST.defaultBlockState()
                    || view.model(Blocks.WATER.defaultBlockState(), point) != Blocks.WATER.defaultBlockState()
                    || view.model(Blocks.AIR.defaultBlockState(), point) != Blocks.AIR.defaultBlockState())
                    throw new AssertionError("Position-only rule must respect static models");
                var axis = net.minecraft.world.level.block.RotatedPillarBlock.AXIS;
                var log = Blocks.OAK_LOG.defaultBlockState();
                if (view.model(log, pos) != log ||
                        view.model(log.setValue(axis, net.minecraft.core.Direction.Axis.X), pos)
                        != Blocks.BIRCH_LOG.defaultBlockState().setValue(axis, net.minecraft.core.Direction.Axis.Z))
                    throw new AssertionError("State property matching");
            });
            context.waitTicks(25);
            context.takeScreenshot("blocks-on");
            check(context, mc -> mc.gui.setScreen(
                ConfigKt.createConfigScreen(SettingsKt.getConfig(), null, Section.BLOCKS)));
            context.waitTicks(4);
            context.takeScreenshot("blocks-menu");
            check(context, mc -> {
                var screen = mc.gui.screen();
                write(rules.replace("gold_block", "diamond_block"));
                click(screen, screen.width - 54, 44);
                verify(mc, Blocks.DIAMOND_BLOCK.defaultBlockState());
                write(rules.replace("gold_block", "missing_block_xyz"));
                visuals.load();
                if (visuals.getError() == null) throw new AssertionError("Unknown block accepted");
                verify(mc, original);
                write(rules);
                visuals.load();
                verify(mc, Blocks.GOLD_BLOCK.defaultBlockState());
                click(screen, screen.width - 52, screen.height - 19);
                var board = mc.level.getScoreboard();
                board.getPlayerTeam("local_test").setPlayerSuffix(Component.literal("combs (F7)"));
                Dungeon.INSTANCE.update();
                if (visuals.getFloor() != Floor.F7) throw new AssertionError("Floor did not change");
                verify(mc, Blocks.LAPIS_BLOCK.defaultBlockState());
                SettingsKt.getConfig().setDungeonBlockVisuals(false);
                visuals.refresh();
                verify(mc, original);
                SettingsKt.getConfig().setDungeonBlockVisuals(true);
                visuals.refresh();
                verify(mc, Blocks.LAPIS_BLOCK.defaultBlockState());
                var objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
                var queue = board.getOrCreatePlayerScore(ScoreHolder.forNameOnly("queue"), objective);
                queue.display(Component.literal("Dungeon Queue"));
                queue.set(11);
                Dungeon.INSTANCE.update();
                if (visuals.getFloor() != null) throw new AssertionError("Queue retained previous floor");
                verify(mc, original);
                board.removeObjective(objective);
                fixture = false;
            });
            context.waitTicks(25);
            context.takeScreenshot("blocks-off");
            check(context, mc -> {
                if (Location.INSTANCE.getInDungeons()) throw new AssertionError("Still in dungeon after leaving");
                verify(mc, original);
            });
            System.out.println("Block visuals: 26.4 scoreboard, render copy, real chunk, reload, queue and restore passed. Observed sends = " + sent);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            context.runOnClient(mc -> {
                fixture = false;
                if (saved != null) write(saved);
                var settings = SettingsKt.getConfig();
                settings.setDungeonBlockVisuals(false);
                settings.setMapEnabled(true);
                settings.setAutoScan(true);
                mageaddons.config.Settings.Companion.save(FabricLoader.getInstance().getConfigDir().resolve("mageaddons.json"));
                visuals.load();
            });
        }
    }
}
