package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.config.MageConfigScreen
import mageaddons.core.map.*
import mageaddons.features.combat.RagAxe
import mageaddons.mc
import mageaddons.utils.Color
import mageaddons.utils.Location
import mageaddons.utils.MapUtils
import mageaddons.utils.RenderUtils.at
import mageaddons.utils.RenderUtils.label
import mageaddons.utils.RenderUtils.lines
import mageaddons.utils.impl.DungeonClass
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.resources.Identifier
import kotlin.math.roundToInt

object MapRender {
    private const val STEP = 10
    private const val SIZE = STEP * 12
    private val icons = listOf("default", "legacy", "neu").map { style ->
        mapOf(
            RoomState.GREEN to "green_check", RoomState.CLEARED to "white_check",
            RoomState.FAILED to "cross", RoomState.UNOPENED to "question"
        ).mapValues { (_, name) -> Identifier.fromNamespaceAndPath("mageaddons", "$style/$name.png") }
    }

    private fun center(index: Int) = STEP * (index + 1)

    fun render(gui: GuiGraphicsExtractor) = with(gui) {
        if (Config.mapEnabled && !(Config.mapHideInBoss && Location.inBoss)) {
            at(Config.mapX.toFloat(), Config.mapY.toFloat(), Config.mapScale) {
                val border = Config.mapBorderWidth.roundToInt()
                if (border > 0) {
                    val color = Config.mapBorder.rgb
                    fill(-border, -border, SIZE + border, 0, color)
                    fill(-border, SIZE, SIZE + border, SIZE + border, color)
                    fill(-border, 0, 0, SIZE, color)
                    fill(SIZE, 0, SIZE + border, SIZE, color)
                }
                fill(0, 0, SIZE, SIZE, Config.mapBackground.rgb)
                drawTiles()
                drawLabels()
                drawPlayers()
                if (Config.mapShowRunInformation) lines(ScoreCalculation.lines(false), 0, SIZE + 5, 0.7f)
            }
        }
        if (Config.scoreElementEnabled && !(Config.scoreHideInBoss && Location.inBoss)) {
            lines(ScoreCalculation.lines(true), Config.scoreX, Config.scoreY, Config.scoreScale)
        }
        if (Config.blessingDisplay && mc.gui.screen() !is MageConfigScreen) BlessingDisplay.render(this)
        if (Config.ragAxe) lines(RagAxe.active(), guiWidth() / 2 + 12, guiHeight() / 2 + 10, 0.8f)
    }

    private fun GuiGraphicsExtractor.drawTiles() {
        for (tile in Dungeon.tiles) {
            if (tile is Unknown) continue
            val x = center(tile.x)
            val z = center(tile.z)
            if (tile is Door) {
                val dx = if (tile.x % 2 == 1) 2 else 3
                val dz = if (tile.z % 2 == 1) 2 else 3
                val color = if (tile.state == RoomState.UNOPENED) Config.colorUnopenedDoor else tile.color
                fill(x - dx, z - dz, x + dx, z + dz, color.rgb)
            } else if (tile is Room) {
                val state = tile.uniqueRoom?.state ?: tile.state
                val color = when {
                    state != RoomState.UNDISCOVERED -> tile.color
                    Config.mapGrayUndiscovered -> Config.colorUnopened
                    Config.mapDarkenUndiscovered -> tile.color.darker(Config.mapDarkenPercent)
                    else -> tile.color
                }
                fill(x - 8, z - 8, x + 8, z + 8, color.rgb)
                val group = tile.uniqueRoom?.tiles ?: continue
                if (tile.x + 2 to tile.z in group) fill(x + 8, z - 8, x + 12, z + 8, color.rgb)
                if (tile.x to tile.z + 2 in group) fill(x - 8, z + 8, x + 8, z + 12, color.rgb)
            }
        }
    }

    private fun GuiGraphicsExtractor.drawLabels() {
        for (room in Dungeon.rooms) {
            val x = room.tiles.map { center(it.first) }.average().roundToInt()
            val z = room.tiles.map { center(it.second) }.average().roundToInt()
            val color = when (room.state) {
                RoomState.GREEN -> Config.colorTextGreen
                RoomState.CLEARED -> Config.colorTextCleared
                RoomState.FAILED -> Config.colorTextFailed
                else -> Config.colorTextUncleared
            }
            val name = if (room.room.data.identified) room.name else when (room.type) {
                RoomType.NORMAL -> ""
                RoomType.ENTRANCE -> "Start"
                RoomType.CHAMPION -> "Mini"
                else -> room.type.name.lowercase().replaceFirstChar { it.uppercase() }
            }
            val show = name.isNotEmpty() && (Config.mapRoomNames == 2 ||
                (Config.mapRoomNames == 1 && (room.type == RoomType.PUZZLE || room.type == RoomType.TRAP)))
            val icon = icons.getOrNull(Config.mapCheckmark - 1)?.get(room.state)
            if (show) {
                val fit = minOf(Config.textScale, 18f / mc.font.width(name).coerceAtLeast(1))
                label(name, x, if (icon == null) z - 2 else z + 1, fit, color)
            }
            if (icon != null) {
                // All three supplied texture sets cover the entire UV rectangle.
                val size = if (show) 7 else 9
                blit(GuiPipeline.TEXTURED, icon, x - size / 2, z - if (show) 7 else 4,
                    0f, 0f, size, size, size, size)
            }
            if (Config.mapRoomSecrets > 0 && room.room.data.secrets > 0)
                label(room.room.data.secrets.toString(), x + 5, z - 6, 0.55f)
        }
    }

    private fun GuiGraphicsExtractor.drawPlayers() {
        val player = mc.player ?: return
        val names = Config.playerHeads == 2 ||
            (Config.playerHeads == 1 && player.mainHandItem.hoverName.string.contains("leap", true))
        fun marker(wx: Double, wz: Double, color: Color, name: String? = null) {
            val x = ((MapUtils.grid(wx) + 1) * STEP).roundToInt()
            val z = ((MapUtils.grid(wz) + 1) * STEP).roundToInt()
            if (x !in 0..SIZE || z !in 0..SIZE) return
            at(x.toFloat(), z.toFloat(), Config.playerHeadScale) {
                if (name == null && Config.mapVanillaMarker) {
                    pose().rotate(Math.toRadians(player.yRot.toDouble()).toFloat())
                    fill(-3, -2, 3, 0, color.rgb)
                    fill(-2, 0, 2, 2, color.rgb)
                    fill(-1, 2, 1, 4, color.rgb)
                } else fill(-2, -2, 2, 2, color.rgb)
            }
            if (names && name != null) label(name, x, z + 3, Config.playerNameScale)
        }
        for (mate in Dungeon.teammates) {
            val color = when (mate.dungeonClass) {
                DungeonClass.HEALER -> Color.YELLOW
                DungeonClass.MAGE -> Color(85, 255, 255)
                DungeonClass.BERSERK -> Color(255, 85, 85)
                DungeonClass.ARCHER -> Color.GREEN
                DungeonClass.TANK -> Color(170, 170, 170)
                else -> Color.WHITE
            }
            marker(mate.posX, mate.posZ, color, mate.name)
        }
        marker(player.x, player.z, Color.WHITE)
    }
}
