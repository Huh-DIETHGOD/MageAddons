package mageaddons.config

import mageaddons.utils.Color
import net.minecraft.client.gui.screens.Screen
import kotlin.reflect.KMutableProperty1

fun Settings.createConfigScreen(parent: Screen?, initial: Section = Section.GENERAL): Screen =
    MageConfigScreen(parent, this, initial)

enum class Section(val label: String, val dungeon: Boolean = true) {
    GENERAL("General"), MESSAGE("Message"), MAP("Map"), RENDER("Map Render"), P5("P5"),
    BLESSING("Blessing"), COLORS("Colors"), SCORE("Score"), RUN("Run Info"),
    BLOCKS("Block Visuals"),
    COMBAT("Combat", false), QOL("QOL", false), OTHER("Other Features", false), DEBUG("Debug", false);

    val path get() = if (dungeon) "Dungeon / $label" else label
}

typealias Key<T> = KMutableProperty1<Settings, T>

sealed class Option<T>(val name: String, val key: Key<T>, val hint: String = "") {
    fun copy(from: Settings, to: Settings) = key.set(to, key.get(from))
    fun changed(a: Settings, b: Settings) = key.get(a) != key.get(b)

    class Toggle(name: String, key: Key<Boolean>, hint: String) : Option<Boolean>(name, key, hint)
    class Number(name: String, key: Key<Int>, val max: Int, hint: String) : Option<Int>(name, key, hint)
    class Scale(name: String, key: Key<Float>, val min: Float, val max: Float) : Option<Float>(name, key)
    class Choice(name: String, key: Key<Int>, val labels: List<String>) : Option<Int>(name, key)
    class Message(name: String, key: Key<String>) : Option<String>(name, key)
    class Tint(name: String, key: Key<Color>) : Option<Color>(name, key)
}

private class Group {
    val items = mutableListOf<Option<*>>()
    fun toggle(name: String, key: Key<Boolean>, hint: String = "") { items += Option.Toggle(name, key, hint) }
    fun number(name: String, key: Key<Int>, max: Int = 4096, hint: String = "") { items += Option.Number(name, key, max, hint) }
    fun scale(name: String, key: Key<Float>, min: Float = .1f, max: Float = 4f) { items += Option.Scale(name, key, min, max) }
    fun choice(name: String, key: Key<Int>, vararg labels: String) { items += Option.Choice(name, key, labels.toList()) }
    fun message(name: String, key: Key<String>) { items += Option.Message(name, key) }
    fun color(name: String, key: Key<Color>) { items += Option.Tint(name, key) }
}

object ConfigMenu {
    val sections = buildMap<Section, List<Option<*>>> {
        fun group(section: Section, block: Group.() -> Unit) {
            put(section, Group().apply(block).items.toList())
        }
        group(Section.GENERAL) {
            toggle("Map enabled", Settings::mapEnabled, "Show the dungeon minimap.")
            toggle("Automatic scan", Settings::autoScan, "Identify rooms in loaded chunks.")
            toggle("Chat info", Settings::scanChatInfo, "Report room totals after a scan.")
            toggle("Show run info", Settings::mapShowRunInformation, "Add run statistics below the map.")
            toggle("Score element", Settings::scoreElementEnabled, "Show a separate score panel.")
            toggle("Blood camp helper", Settings::bloodCampHelper, "Track Watcher announcements.")
            choice("Wither door highlight", Settings::witherDoorESP, "Off", "Nearest", "All")
        }
        group(Section.MESSAGE) {
            toggle("Mimic message", Settings::mimicMessageEnabled, "Show a local notification on kill.")
            message("Mimic text", Settings::mimicMessage)
            choice("Score messages", Settings::scoreMessage, "Off", "300", "270 and 300")
            choice("Score titles", Settings::scoreTitle, "Off", "300", "270 and 300")
            message("270 message", Settings::message270)
            message("300 message", Settings::message300)
            toggle("Time to 300", Settings::timeTo300)
        }
        group(Section.MAP) {
            number("Map X", Settings::mapX)
            number("Map Y", Settings::mapY)
            scale("Map scale", Settings::mapScale)
            toggle("Hide in boss", Settings::mapHideInBoss)
            choice("Player names", Settings::playerHeads, "Off", "Holding leap", "Always")
            scale("Name scale", Settings::playerNameScale)
            scale("Marker scale", Settings::playerHeadScale)
            choice("Room names", Settings::mapRoomNames, "Off", "Puzzle and trap", "All")
            toggle("Directional player marker", Settings::mapVanillaMarker)
            scale("Text scale", Settings::textScale)
        }
        group(Section.RENDER) {
            color("Background", Settings::mapBackground)
            color("Border", Settings::mapBorder)
            scale("Border width", Settings::mapBorderWidth, 0f, 10f)
            choice("Room secrets", Settings::mapRoomSecrets, "Off", "Show")
            choice("Check marks", Settings::mapCheckmark, "Off", "Default", "Legacy", "NEU")
            toggle("Gray undiscovered rooms", Settings::mapGrayUndiscovered)
            toggle("Darken undiscovered rooms", Settings::mapDarkenUndiscovered)
            scale("Darken amount", Settings::mapDarkenPercent, 0f, 1f)
        }
        group(Section.P5) {
            toggle("Dragon helper", Settings::dragonHelper, "Track a loaded dragon in the boss fight.")
            toggle("Dragon box", Settings::dragonBox, "Outline the tracked target.")
        }
        group(Section.BLESSING) {
            toggle("Blessing display", Settings::blessingDisplay, "Show active blessings in The Catacombs.")
            choice("Stat bonuses", Settings::blessingStats, "Levels only", "Strength & crit", "All stats")
            toggle("Roman numerals", Settings::blessingRoman, "Show XIV instead of 14.")
            toggle("Stat symbols", Settings::blessingSymbols)
            toggle("Panel background", Settings::blessingBackground)
            toggle("Power", Settings::displayPower, "Strength and critical damage.")
            color("Power color", Settings::powerColor)
            toggle("Time", Settings::displayTime, "Health, defense, strength and intelligence.")
            color("Time color", Settings::timeColor)
            toggle("Stone", Settings::displayStone, "Defense and damage.")
            color("Stone color", Settings::stoneColor)
            toggle("Life", Settings::displayLife, "Health and health regeneration.")
            color("Life color", Settings::lifeColor)
            toggle("Wisdom", Settings::displayWisdom, "Intelligence and speed.")
            color("Wisdom color", Settings::wisdomColor)
            number("Forbidden Blessing", Settings::forbiddenBlessing, 10, "Essence shop perk level, 0 to 10.")
            number("Faker bonus (%)", Settings::fakerBonus, 10, "Mimic Shard bonus, 0 to 10 percent.")
            toggle("Paul · Benediction", Settings::benediction, "25% stronger blessings. Separate from score.")
            number("Base strength", Settings::baseStrength, 1000000, "Before blessings. Set 0 to hide the estimate.")
            number("Blessing X", Settings::blessingX)
            number("Blessing Y", Settings::blessingY)
            scale("Blessing scale", Settings::blessingScale)
        }
        group(Section.COLORS) {
            color("Normal", Settings::colorRoom)
            color("Blood", Settings::colorBlood)
            color("Entrance", Settings::colorEntrance)
            color("Fairy", Settings::colorFairy)
            color("Miniboss", Settings::colorMiniboss)
            color("Puzzle", Settings::colorPuzzle)
            color("Rare", Settings::colorRare)
            color("Trap", Settings::colorTrap)
            color("Mimic", Settings::colorRoomMimic)
            color("Unopened", Settings::colorUnopened)
            color("Blood door", Settings::colorBloodDoor)
            color("Entrance door", Settings::colorEntranceDoor)
            color("Normal door", Settings::colorRoomDoor)
            color("Wither door", Settings::colorWitherDoor)
            color("Open wither door", Settings::colorOpenWitherDoor)
            color("Unopened door", Settings::colorUnopenedDoor)
            color("With key", Settings::witherDoorKeyColor)
            color("Without key", Settings::witherDoorNoKeyColor)
            color("Cleared text", Settings::colorTextCleared)
            color("Uncleared text", Settings::colorTextUncleared)
            color("Completed text", Settings::colorTextGreen)
            color("Failed text", Settings::colorTextFailed)
        }
        group(Section.SCORE) {
            number("Score X", Settings::scoreX)
            number("Score Y", Settings::scoreY)
            scale("Score scale", Settings::scoreScale)
            toggle("Hide in boss", Settings::scoreHideInBoss)
            choice("Score display", Settings::scoreTotalScore, "Off", "On", "Separate")
            toggle("Short labels", Settings::scoreMinimizedName)
            toggle("Assume Spirit pet on first death", Settings::scoreAssumeSpirit)
            choice("Secrets", Settings::scoreSecrets, "Off", "Total", "Total and missing")
            toggle("Crypts", Settings::scoreCrypts)
            toggle("Mimic", Settings::scoreMimic)
            toggle("Deaths", Settings::scoreDeaths)
        }
        group(Section.RUN) {
            toggle("Score", Settings::runInformationScore)
            choice("Secrets", Settings::runInformationSecrets, "Off", "Total", "Total and missing")
            toggle("Crypts", Settings::runInformationCrypts)
            toggle("Mimic", Settings::runInformationMimic)
            toggle("Deaths", Settings::runInformationDeaths)
        }
        group(Section.BLOCKS) {
            toggle("Block visuals", Settings::dungeonBlockVisuals, "Replace models in The Catacombs only.")
        }
        group(Section.COMBAT) {
            toggle("Ragnarok Axe tracker", Settings::ragAxe)
            toggle("Ragnarok Axe notification", Settings::ragAxeAnnouncer)
        }
        group(Section.QOL) {
            toggle("Fishing helper", Settings::autofisher, "Bite alerts online. Automatic only in singleplayer.")
            number("Recast delay (ticks)", Settings::autofisherTickBetweenFish, 200)
            number("Reel delay (ticks)", Settings::autofisherPullBackTick, 100)
        }
        group(Section.OTHER) {
            toggle("Team info", Settings::teamInfo, "Show a local end-of-run summary.")
            scale("Door outline width", Settings::witherDoorOutlineWidth, 1f, 10f)
            scale("Door outline opacity", Settings::witherDoorOutline, 0f, 1f)
            scale("Door fill opacity", Settings::witherDoorFill, 0f, 1f)
        }
        group(Section.DEBUG) {
            toggle("Force SkyBlock", Settings::forceSkyblock, "Simulate F7 for this session.")
            toggle("Paul score bonus", Settings::paulBonus, "Add 10 to estimated scores only.")
        }
    }
    val all = sections.values.flatten()
    val defaults = Settings()

    fun search(query: String): Map<Section, List<Option<*>>> {
        val words = query.lowercase().trim().split(Regex("\\s+"))
        if (query.isBlank()) return sections
        return sections.mapValues { (section, items) ->
            items.filter { item ->
                val index = "${section.path} ${item.name} ${item.hint} ${item.key.name}".lowercase()
                words.all { it in index }
            }
        }.filterValues { it.isNotEmpty() }
    }
}

class ConfigDraft(private val original: Settings) {
    val values = Settings().also { copy -> ConfigMenu.all.forEach { it.copy(original, copy) } }
    val changed get() = ConfigMenu.all.any { it.changed(original, values) }
    fun apply() = ConfigMenu.all.forEach { it.copy(values, original) }
}
