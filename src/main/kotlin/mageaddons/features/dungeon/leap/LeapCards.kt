package mageaddons.features.dungeon.leap

import java.util.UUID
import mageaddons.config.Settings
import mageaddons.core.DungeonClass.*
import mageaddons.mc
import mageaddons.ui.*
import mageaddons.utils.RenderUtils.at
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.PlayerFaceExtractor
import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.core.component.DataComponents
import net.minecraft.world.inventory.ChestMenu

internal data class Card(val rect: Rect, val target: LeapTarget?)

internal object LeapCards {
    private const val W = 182
    private const val H = 62

    fun draw(gui: GuiGraphicsExtractor, settings: Settings, targets: List<LeapTarget>, menu: ChestMenu?): List<Card> = with(gui) {
        val cx = guiWidth() / 2
        val cy = guiHeight() / 2
        val scale = minOf(settings.leapScale, (guiWidth() - 16) / 384f, (guiHeight() - 16) / 208f)
        val w = (W * scale).toInt()
        val h = (H * scale).toInt()
        val gap = (9 * scale).toInt()
        val arranged = LeapRoster.arrange(targets, settings.leapSorting)
        val font = mc.font
        val title = "§lSPIRIT LEAP"
        val y = cy - h - gap - 19
        text(font, title, cx - font.width(title) / 2, y, WHITE, true)
        fill(cx - w, y + 3, cx - 43, y + 4, 0x886DE6DE.toInt())
        fill(cx + 43, y + 3, cx + w, y + 4, 0x886DE6DE.toInt())
        val help = if (menu == null) "Preview  ·  Esc to return" else
            (if (settings.leapKeys) "Click or press 1–4" else "Click to leap") + "   ·   V  Vanilla   ·   Esc  Close"
        val bar = cy + h + gap + 7
        val half = font.width(help) / 2 + 8
        if (menu != null) fill(cx - half, bar, cx + half, bar + 16, 0xD0141925.toInt())
        text(font, help, cx - font.width(help) / 2, cy + h + gap + 11, WHITE, true)
        for (dy in -3..3) {
            val dx = 3 - kotlin.math.abs(dy)
            fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, CYAN)
        }
        arranged.mapIndexed { index, target ->
            val x = if (index % 2 == 0) cx - gap - w else cx + gap
            val top = if (index < 2) cy - gap - h else cy + gap
            val rect = Rect(x, top, w, h)
            val hovered = rect.has(mouseX(), mouseY()) && target != null && !target.unavailable
            at(x.toFloat(), top.toFloat(), scale) {
                drawCard(index, target, settings, menu, hovered)
            }
            Card(rect, target)
        }
    }

    private fun GuiGraphicsExtractor.drawCard(index: Int, target: LeapTarget?, settings: Settings, menu: ChestMenu?, hover: Boolean) {
        val font = mc.font
        if (target == null) {
            fill(0, 0, W, H, 0x88212733.toInt())
            outline(0, 0, W, H, 0x8866758C.toInt())
            text(font, "Empty", W / 2 - 14, H / 2 - 4, MUTED, false)
            return
        }
        val tint = if (target.unavailable) MUTED else when (target.role) {
            ARCHER -> GOLD
            BERSERK -> 0xFFFF776F.toInt()
            MAGE -> CYAN
            HEALER -> 0xFFFF9FDA.toInt()
            TANK -> 0xFF84EE99.toInt()
            EMPTY -> WHITE
        }
        fill(1, 2, W + 1, H + 2, 0x80000000.toInt())
        fill(0, 0, W, H, if (hover) HOVER else 0xF1141925.toInt())
        outline(0, 0, W, H, if (hover) tint else EDGE)
        fill(0, 0, 3, H, tint)
        fill(12, 11, 52, 51, FIELD)
        val profile = menu?.getSlot(target.slot)?.item?.get(DataComponents.PROFILE)
        if (profile != null) PlayerFaceExtractor.extractRenderState(this, profile, 14, 13, 36)
        else {
            val skin = mc.connection?.getPlayerInfo(target.name)?.skin
                ?: DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(target.name.toByteArray()))
            PlayerFaceExtractor.extractRenderState(this, skin, 14, 13, 36)
        }
        if (target.unavailable) fill(12, 11, 52, 51, 0x990F111D.toInt())
        val onlyClass = settings.leapClassOnly && target.role != EMPTY
        val main = if (onlyClass) target.role.displayName else target.name
        val sub = when {
            target.unavailable -> "Unavailable"
            target.role == EMPTY -> "Teammate"
            onlyClass -> target.level.takeIf { it.isNotEmpty() }?.let { "Level $it" }.orEmpty()
            else -> "${target.role.displayName}  ${target.level}"
        }
        at(62f, if (sub.isEmpty()) 27f else 19f, minOf(1.2f, 94f / font.width(main).coerceAtLeast(1))) {
            text(font, main, 0, 0, tint, false)
        }
        text(font, sub, 62, 36, if (target.unavailable) 0xFFFF8179.toInt() else WHITE, false)
        if (settings.leapKeys && !target.unavailable) {
            fill(W - 21, 6, W - 6, 21, if (hover) tint else ROW)
            text(font, (index + 1).toString(), W - 16, 10, if (hover) FIELD else tint, false)
        }
    }
}
