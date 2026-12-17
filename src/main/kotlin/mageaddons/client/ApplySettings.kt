package mageaddons.client

import mageaddons.config.Config
import mageaddons.config.ConfigDraft
import mageaddons.config.Settings
import mageaddons.features.dungeon.blessings.BlessingDisplay
import mageaddons.features.dungeon.subtitles.ChatSubtitles
import mageaddons.features.dungeon.visuals.DungeonBlockVisuals
import mageaddons.features.fishing.Autofisher
import mageaddons.features.hotkeys.HotkeyManager

/** The parent screen is the commit boundary. Child editors never change a running feature. */
internal fun applySettings(draft: ConfigDraft) {
    if (!draft.changed) return
    val values = draft.values
    if (values.hotkeys != Config.hotkeys || values.hotkeysEnabled != Config.hotkeysEnabled) {
        HotkeyManager.reset()
    }
    val wasFishing = Config.autofisher
    val oldVisuals = Config.dungeonBlockVisuals
    if (values.chatSubtitles != Config.chatSubtitles || values.subtitleRules != Config.subtitleRules) {
        ChatSubtitles.clear()
    }
    if (!oldVisuals && DungeonBlockVisuals.floor == null) values.dungeonBlockVisuals = false
    draft.apply()
    if (oldVisuals != Config.dungeonBlockVisuals) DungeonBlockVisuals.refresh()
    if (wasFishing != Config.autofisher) Autofisher.syncFromConfig()
    BlessingDisplay.refresh()
    Settings.save()
}
