package mageaddons.client

import mageaddons.config.Config
import mageaddons.features.combat.RagAxe
import mageaddons.features.dungeon.Dungeon
import mageaddons.features.dungeon.ScoreCalculation
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.dragons.WitherDragonManager
import mageaddons.features.dungeon.map.MapRender
import mageaddons.features.dungeon.subtitles.ChatSubtitles
import mageaddons.mc
import mageaddons.ui.PanelScreen
import mageaddons.utils.Location
import mageaddons.utils.RenderUtils.lines
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.inventory.ContainerScreen

/** Keep live overlays out of their own editors. The map remains visible for placement. */
internal fun drawDungeonHud(gui: GuiGraphicsExtractor) = with(gui) {
    if (mc.level == null || mc.gui.hud.isHidden) return@with
    if (Location.inDungeons || Dungeon.mapOnly) MapRender.render(this)
    if (!Location.inDungeons) return@with
    if (Config.scoreElementEnabled && !(Config.scoreHideInBoss && Location.inBoss)) {
        lines(ScoreCalculation.lines(true), Config.scoreX, Config.scoreY, Config.scoreScale)
    }
    if (Config.ragAxe) lines(RagAxe.active(), guiWidth() / 2 + 12, guiHeight() / 2 + 10, 0.8f)
    if (mc.gui.screen() !is PanelScreen) {
        if (Config.blessingDisplay) BlessingDisplay.render(this)
        if (mc.gui.screen() !is ContainerScreen) WitherDragonManager.render(this)
        ChatSubtitles.render(this)
    }
}
