package mageaddons.features.dungeon.map

import kotlin.math.ceil
import kotlin.math.roundToInt
import mageaddons.config.Config
import mageaddons.core.DungeonClass
import mageaddons.core.map.*
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.ScoreCalculation
import mageaddons.mc
import mageaddons.utils.Color
import mageaddons.utils.Location
import mageaddons.utils.MapLayout
import mageaddons.utils.MapUtils
import mageaddons.utils.RenderUtils.at
import mageaddons.utils.RenderUtils.label
import mageaddons.utils.RenderUtils.lines
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.resources.Identifier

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

    internal data class Placement(val x: Int, val y: Int, val scale: Float)

    // Saved positions use the inner map origin. Reserve the outside border and the
    // scaled stats below it when the GUI scale or window size changes.
    internal fun place(width: Int, height: Int, border: Int, statsWidth: Int, rows: Int): Placement {
        val right = maxOf(SIZE + border, ceil(statsWidth * .7f).toInt() + 1)
        val bottom = SIZE + border + if (rows == 0) 0 else 3 + ceil(rows * 11 * .7f).toInt()
        val maxHeight = (height - 48).coerceAtLeast(2) // Leave room for health and the hotbar.
        val scale = minOf(Config.mapScale, (width - 1f) / (border + right), (maxHeight - 7f).coerceAtLeast(1f) / (border + bottom))
        val min = ceil(border * scale).toInt()
        return Placement(
            (if (Config.mapX >= width) 10 else Config.mapX).coerceIn(min, maxOf(min, width - ceil(right * scale).toInt())),
            (if (Config.mapY >= height) 10 else Config.mapY).coerceIn(min, maxOf(min, maxHeight - ceil(bottom * scale).toInt())), scale
        )
    }

    fun render(gui: GuiGraphicsExtractor) = with(gui) {
        if (Config.mapEnabled && !(Config.mapHideInBoss && Location.inBoss)) {
            val border = Config.mapBorderWidth.roundToInt()
            val stats = if (Config.mapShowRunInformation && !Dungeon.mapOnly) ScoreCalculation.lines(false) else emptyList()
            val pos = place(guiWidth(), guiHeight(), border, stats.maxOfOrNull { mc.font.width(it) } ?: 0, stats.size)
            at(pos.x.toFloat(), pos.y.toFloat(), pos.scale) {
                if (border > 0) {
                    val color = Config.mapBorder.rgb
                    fill(-border, -border, SIZE + border, 0, color)
                    fill(-border, SIZE, SIZE + border, SIZE + border, color)
                    fill(-border, 0, 0, SIZE, color)
                    fill(SIZE, 0, SIZE + border, SIZE, color)
                }
                fill(0, 0, SIZE, SIZE, Config.mapBackground.rgb)
                val grid = MapUpdate.layout ?: MapLayout.forFloor(Location.dungeonFloor)
                val columns = grid.columns
                val rows = grid.rows
                // Use one transform for the room grid, labels and player markers on smaller floors.
                at((6 - columns) * STEP.toFloat(), (6 - rows) * STEP.toFloat(), 1f) {
                    drawTiles(columns, rows)
                    drawLabels(columns, rows)
                    drawPlayers(columns, rows)
                }
                if (Dungeon.rooms.isEmpty()) label("Waiting for map", SIZE / 2, SIZE / 2 - 4, .85f)
                if (stats.isNotEmpty()) lines(stats, 0, SIZE + border + 3, .7f)
            }
        }
    }

    private fun GuiGraphicsExtractor.drawTiles(columns: Int, rows: Int) {
        for (tile in Dungeon.tiles) {
            if (tile is Unknown || tile.x > (columns - 1) * 2 || tile.z > (rows - 1) * 2) continue
            val x = center(tile.x)
            val z = center(tile.z)
            if (tile is Door) {
                val dx = if (tile.x % 2 == 1) 2 else 3
                val dz = if (tile.z % 2 == 1) 2 else 3
                val color = if (tile.state == RoomState.UNOPENED && tile.type == DoorType.NORMAL) Config.colorUnopenedDoor else tile.color
                fill(x - dx, z - dz, x + dx, z + dz, color.rgb)
            } else if (tile is Room) {
                val state = tile.uniqueRoom?.state ?: tile.state
                val color = when {
                    state == RoomState.UNOPENED && tile.uniqueRoom?.room?.data?.identified != true -> tile.color
                    state != RoomState.UNDISCOVERED && state != RoomState.UNOPENED -> tile.color
                    Config.mapGrayUndiscovered -> Config.colorUnopened
                    Config.mapDarkenUndiscovered -> tile.color.darker(Config.mapDarkenPercent)
                    else -> tile.color
                }
                fill(x - 8, z - 8, x + 8, z + 8, color.rgb)
                val group = tile.uniqueRoom?.tiles ?: continue
                val east = tile.x + 2 to tile.z in group
                val south = tile.x to tile.z + 2 in group
                if (east) fill(x + 8, z - 8, x + 12, z + 8, color.rgb)
                if (south) fill(x - 8, z + 8, x + 8, z + 12, color.rgb)
                if (east && south && tile.x + 2 to tile.z + 2 in group)
                    fill(x + 8, z + 8, x + 12, z + 12, color.rgb)
            }
        }
    }

    private fun GuiGraphicsExtractor.drawLabels(columns: Int, rows: Int) {
        for (room in Dungeon.rooms) {
            val x = center(room.labelX)
            val z = center(room.labelZ)
            if (x >= columns * 2 * STEP || z >= rows * 2 * STEP) continue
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
                val width = mc.font.width(name).coerceAtLeast(1)
                if (width > 48 && icon == null && ' ' in name) {
                    val first = name.substringBefore(' ')
                    val rest = name.substringAfter(' ')
                    val fit = minOf(Config.textScale, .75f, 16f / maxOf(mc.font.width(first), mc.font.width(rest), 1))
                    val line = (fit * 9).roundToInt()
                    label(first, x, z - line, fit, color)
                    label(rest, x, z, fit, color)
                } else {
                    val fit = minOf(Config.textScale, if (icon == null) 1.5f else .75f, 16f / width)
                    label(name, x, if (icon == null) z - (fit * 4).roundToInt() else z + 1, fit, color)
                }
            }
            if (icon != null) {
                // All three supplied texture sets cover the entire UV rectangle.
                val size = if (show) 6 else 8
                blit(GuiPipeline.TEXTURED, icon, x - size / 2, z - if (show) 7 else 4,
                    0f, 0f, size, size, size, size)
            }
            if (Config.mapRoomSecrets > 0 && room.room.data.secrets > 0)
                label(room.room.data.secrets.toString(), x + 5, z - 6, 0.55f)
        }
    }

    private fun GuiGraphicsExtractor.drawPlayers(columns: Int, rows: Int) {
        val player = mc.player ?: return
        val names = Config.playerHeads == 2 ||
            (Config.playerHeads == 1 && player.mainHandItem.hoverName.string.contains("leap", true))
        fun marker(wx: Double, wz: Double, color: Color, name: String? = null) {
            val x = ((MapUtils.grid(wx) + 1) * STEP).roundToInt()
            val z = ((MapUtils.grid(wz) + 1) * STEP).roundToInt()
            if (x !in 0..columns * STEP * 2 || z !in 0..rows * STEP * 2) return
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
