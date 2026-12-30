package mageaddons.config

import java.nio.file.Path
import mageaddons.features.dungeon.subtitles.SubtitleRule
import mageaddons.features.hotkeys.HotkeyRule
import mageaddons.utils.Color

var Config = Settings()
    private set

class Settings {
    // Dungeon General
    var mapEnabled = true
    var autoScan = true
    var scanChatInfo = true
    var mapShowRunInformation = true
    var scoreElementEnabled = false
    var bloodCampHelper = false
    var witherDoorESP = 0
    var mapX = 10
    var mapY = 10
    var mapScale = 1.25f

    // Dungeon Message
    var mimicMessageEnabled = false
    var mimicMessage = "Mimic Killed!"
    var personalBests = true
    var scoreMessage = 0
    var scoreTitle = 0
    var message270 = "270 Score"
    var message300 = "300 Score"
    var timeTo300 = false

    // Dungeon Map
    var mapHideInBoss = false
    var playerHeads = 0
    var scoreHideInBoss = false
    var playerNameScale = 0.8f
    var playerHeadScale = 1.0f
    var mapRoomNames = 2
    var mapVanillaMarker = false
    var textScale = 0.75f

    // Dungeon Map Render
    var mapBackground = Color(0, 0, 0, 100)
    var mapBorder = Color(0, 0, 0, 255)
    var mapBorderWidth = 3f
    var mapDarkenUndiscovered = true
    var mapDarkenPercent = 0.4f
    var mapGrayUndiscovered = false
    var mapRoomSecrets = 0
    var mapCheckmark = 1

    // Dungeon P5
    var dragonHelper = false
    var dragonBox = false
    var dragonZones = false
    var dragonHealth = true
    var dragonTimer = true
    var dragonAlerts = true
    var dragonScale = 1f

    // Dungeon inventory helpers are independent so another mod can own either menu.
    var terminalSolver = false
    var terminalNumbers = 2
    var terminalReverse = true
    var terminalMelody = true
    var leapMenu = false
    var leapSorting = 0
    var leapKeys = true
    var leapClassOnly = false
    var leapScale = 1f

    // Dungeon Blessing
    var blessingDisplay = false
    var blessingStats = 1
    var blessingRoman = false
    var blessingSymbols = true
    var blessingBackground = true
    var forbiddenBlessing = 0
    var fakerBonus = 0
    var benediction = false
    var baseStrength = 0
    var powerColor = Color(255, 128, 113)
    var timeColor = Color(212, 158, 255)
    var stoneColor = Color(194, 206, 223)
    var lifeColor = Color(255, 97, 136)
    var wisdomColor = Color(86, 224, 246)
    var displayPower = true
    var displayTime = true
    var displayStone = false
    var displayLife = false
    var displayWisdom = false
    var blessingX = 170
    var blessingY = 10
    var blessingScale = 1.0f

    // Dungeon Color
    var colorBloodDoor = Color(231, 0, 0)
    var colorEntranceDoor = Color(20, 133, 0)
    var colorRoomDoor = Color(92, 52, 14)
    var colorWitherDoor = Color(0, 0, 0)
    var colorOpenWitherDoor = Color(92, 52, 14)
    var colorUnopenedDoor = Color(65, 65, 65)
    var colorBlood = Color(255, 0, 0)
    var colorEntrance = Color(20, 133, 0)
    var colorFairy = Color(224, 0, 255)
    var colorMiniboss = Color(254, 223, 0)
    var colorRoom = Color(107, 58, 17)
    var colorRoomMimic = Color(186, 66, 52)
    var colorPuzzle = Color(117, 0, 133)
    var colorRare = Color(255, 203, 89)
    var colorTrap = Color(216, 127, 51)
    var colorUnopened = Color(65, 65, 65)
    var colorTextCleared = Color(255, 255, 255)
    var colorTextUncleared = Color(170, 170, 170)
    var colorTextGreen = Color(85, 255, 85)
    var colorTextFailed = Color(255, 255, 255)
    var witherDoorNoKeyColor = Color(255, 0, 0)
    var witherDoorKeyColor = Color(0, 255, 0)

    // Dungeon Score
    var scoreX = 10
    var scoreY = 210
    var scoreScale = 1.0f
    var scoreTotalScore = 2
    var scoreMinimizedName = false
    var scoreAssumeSpirit = true
    var scoreSecrets = 1
    var scoreCrypts = false
    var scoreMimic = false
    var scoreDeaths = false

    // Dungeon Run Information
    var runInformationScore = true
    var runInformationSecrets = 1
    var runInformationCrypts = true
    var runInformationMimic = true
    var runInformationDeaths = true

    // Dungeon Block Visuals
    var dungeonBlockVisuals = false

    // Dungeon Chat Subtitles
    var chatSubtitles = false
    var subtitleRules: List<SubtitleRule> = emptyList()

    // Other Features
    var witherDoorOutlineWidth = 3f
    var teamInfo = false
    var witherDoorOutline = 1.0f
    var witherDoorFill = 0.25f

    // Combat RagAxe
    var ragAxe = false
    var ragAxeAnnouncer = false

    // Off by default, including for legacy configs with no command bindings.
    var hotkeysEnabled = false
    var hotkeys: List<HotkeyRule> = HotkeyRule.presets()

    // Fishing is session-only. Keep the timing preferences across worlds.
    @Transient var autofisher = false
    var autofisherTickBetweenFish = 20
    var autofisherPullBackTick = 20

    // Debug
    @Transient var forceSkyblock = false
    var paulBonus = false

    companion object {
        fun load(file: Path = SettingsStore.path) {
            SettingsStore.read(file)?.let { Config = it }
        }

        fun save(file: Path = SettingsStore.path) = SettingsStore.write(file, Config)
    }
}
