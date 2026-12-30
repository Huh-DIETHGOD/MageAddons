package mageaddons.config

import mageaddons.utils.Color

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
            toggle("Automatic scan", Settings::autoScan, "Scan the whole floor on entry. Retry as chunks load.")
            toggle("Chat info", Settings::scanChatInfo, "Report room totals after a scan.")
            toggle("Show run info", Settings::mapShowRunInformation, "Add run statistics below the map.")
            toggle("Score element", Settings::scoreElementEnabled, "Show a separate score panel.")
            toggle("Blood camp helper", Settings::bloodCampHelper, "Track Watcher announcements.")
            choice("Wither door highlight", Settings::witherDoorESP, "Off", "Nearest", "All")
        }
        group(Section.MESSAGE) {
            toggle("Personal bests", Settings::personalBests, "Show and save Catacombs times for this account.")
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
            toggle("Dragon helper", Settings::dragonHelper, "Track the five dragons in M7 phase 5.")
            toggle("Spawn timer", Settings::dragonTimer, "Estimate spawn time from flame particles.")
            toggle("Dragon health", Settings::dragonHealth, "Show live health for each tracked dragon.")
            toggle("Dragon box", Settings::dragonBox, "Outline each loaded dragon in its color.")
            toggle("Kill zones", Settings::dragonZones, "Outline the target area for each active dragon.")
            toggle("Spawn alerts", Settings::dragonAlerts, "Show a local alert for each spawn.")
            scale("Dragon HUD scale", Settings::dragonScale, .5f, 2f)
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
        group(Section.SUBTITLES) {
            toggle("Chat subtitles", Settings::chatSubtitles, "Show matching messages in The Catacombs.")
            items += Option.Subtitles()
        }
        group(Section.TERMINALS) {
            toggle("Terminal solver", Settings::terminalSolver, "F7 / M7 · Show hints on the original slots.")
            choice("Click in order", Settings::terminalNumbers, "Next only", "Next 2", "Next 3", "Next 4")
            toggle("Use right clicks", Settings::terminalReverse, "Same color · Show the shortest L / R route.")
            toggle("Melody timing", Settings::terminalMelody, "Highlight the button when the panes align.")
        }
        group(Section.LEAP) {
            toggle("Leap GUI", Settings::leapMenu, "Show four teammate cards in Spirit Leap.")
            choice("Card order", Settings::leapSorting, "Odin", "Class", "Name", "Slot")
            toggle("Number keys", Settings::leapKeys, "Press 1 to 4 to select a visible teammate.")
            toggle("Class only", Settings::leapClassOnly, "Hide names when the class is known.")
            scale("Card scale", Settings::leapScale, .5f, 2f)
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
        group(Section.HOTKEYS) {
            toggle("Enable hotkeys", Settings::hotkeysEnabled, "Run one command per key press.")
            items += Option.Hotkeys()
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
        }.filterValues { it.isNotEmpty() }.mapValues { (section, matches) ->
            // Keep the master switch visible when a search matches only a rule list.
            if (matches.any { it is Option.Rules<*> }) sections.getValue(section) else matches
        }
    }
}
