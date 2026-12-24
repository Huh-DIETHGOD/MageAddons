package mageaddons.features.dungeon.dragons

import java.util.Locale
import mageaddons.config.Settings
import mageaddons.mc
import mageaddons.ui.*
import mageaddons.utils.RenderUtils.at
import net.minecraft.client.gui.GuiGraphicsExtractor

internal object DragonHud {
    private const val WIDTH = 140

    fun draw(gui: GuiGraphicsExtractor, settings: Settings, rows: List<DragonRow>, now: Long, preview: Boolean = false) = with(gui) {
        if (rows.isEmpty()) return@with
        val font = mc.font
        val height = 24 + rows.size * 19
        val scale = minOf(settings.dragonScale, (guiWidth() - 12) / WIDTH.toFloat(), (guiHeight() - 16) / height.toFloat())
        val left = if (preview) (guiWidth() - WIDTH * scale) / 2 else guiWidth() - WIDTH * scale - 7
        val top = if (preview) (guiHeight() - height * scale) / 2 else 8f
        at(left, top, scale) {
            fill(0, 0, WIDTH, height, 0xE8121620.toInt())
            fill(0, 0, WIDTH, 19, HEADER)
            text(font, "§lDRAGONS", 8, 6, WHITE, false)
            text(font, "M7 / P5", WIDTH - 46, 6, GOLD, false)
            rows.forEachIndexed { i, row ->
                val y = 22 + i * 19
                val color = row.dragon.color.rgb
                fill(5, y, 7, y + 15, color)
                text(font, row.dragon.label, 12, y + 4, color, false)
                val remaining = (row.until - now).coerceIn(0L, 5000L)
                val label = when {
                    row.health != null && settings.dragonHealth -> health(row.health)
                    row.health != null -> "Alive"
                    !settings.dragonTimer || remaining == 0L -> "Spawning"
                    else -> String.format(Locale.ROOT, "%.1f s", remaining / 1000.0)
                }
                if (row.health == null && settings.dragonTimer) {
                    fill(69, y + 14, WIDTH - 8, y + 15, EDGE)
                    fill(69, y + 14, 69 + (63 * remaining / 5000).toInt(), y + 15, color)
                }
                text(font, label, WIDTH - font.width(label) - 8, y + 4, WHITE, false)
            }
        }
    }

    private fun health(hp: Float): String = when {
        hp >= 1_000_000 -> String.format(Locale.ROOT, "%.1fM HP", hp / 1_000_000)
        hp >= 1_000 -> String.format(Locale.ROOT, "%.1fk HP", hp / 1_000)
        else -> "${hp.toInt()} HP"
    }
}
