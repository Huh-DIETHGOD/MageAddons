package mageaddons.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import mageaddons.features.dungeon.subtitles.SubtitleRule
import mageaddons.features.hotkeys.Chord
import mageaddons.features.hotkeys.HotkeyRule
import mageaddons.logger
import net.fabricmc.loader.api.FabricLoader

/** Keep the flat JSON schema so upgrading doesn't discard settings from previous releases. */
internal object SettingsStore {
    private val gson = GsonBuilder().setPrettyPrinting().create()
    val path get() = FabricLoader.getInstance().configDir.resolve("mageaddons.json")

    fun read(file: Path): Settings? {
        if (Files.notExists(file)) return null
        return runCatching {
            val json = Files.newBufferedReader(file).use { gson.fromJson(it, JsonObject::class.java) }
            val subtitles = json.remove("subtitleRules")
            val hotkeys = json.remove("hotkeys")
            require(json.entrySet().none { it.value.isJsonNull })
            val settings = gson.fromJson(json, Settings::class.java)
            settings.subtitleRules = rules<SubtitleRule>(subtitles) { it.validationError() == null }
            // A missing field installs disabled presets. An explicit empty list means the user
            // removed them. Keep duplicate entries editable but activate only the first match.
            if (hotkeys != null) {
                val active = mutableSetOf<Chord>()
                settings.hotkeys = rules<HotkeyRule>(hotkeys) { it.validationError() == null }.map {
                    if (it.enabled && !active.add(it.chord)) it.copy(enabled = false) else it
                }
            }
            with(settings) {
                require(listOf(mapScale, blessingScale, playerHeadScale, playerNameScale, textScale, scoreScale)
                    .all { it in .1f..4f })
                require(leapScale in .5f..2f && dragonScale in .5f..2f)
                require(witherDoorOutlineWidth in 1f..10f && mapBorderWidth in 0f..10f)
            }
            settings
        }.onFailure { logger.warn("Invalid MageAddons settings, keeping current values", it) }.getOrNull()
    }

    // Decode independently. A malformed entry or unknown enum must not wipe unrelated settings.
    private inline fun <reified T : Any> rules(json: JsonElement?, valid: (T) -> Boolean): List<T> {
        if (json == null || !json.isJsonArray) return emptyList()
        return json.asJsonArray.mapNotNull {
            runCatching { gson.fromJson(it, T::class.java)?.takeIf(valid) }.getOrNull()
        }
    }

    fun write(file: Path, settings: Settings) {
        runCatching {
            val directory = file.toAbsolutePath().parent
            Files.createDirectories(directory)
            val temp = Files.createTempFile(directory, "mageaddons-", ".tmp")
            try {
                Files.newBufferedWriter(temp).use { gson.toJson(settings, it) }
                Files.move(temp, file, REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temp)
            }
        }.onFailure { logger.error("Could not save MageAddons settings", it) }
    }
}
