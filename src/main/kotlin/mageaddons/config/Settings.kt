package mageaddons.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import mageaddons.logger
import mageaddons.utils.Color
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

var Config = Settings()
    private set

class Settings {
    // ===== Dungeon General =====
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

    // ===== Dungeon Message =====
    var mimicMessageEnabled = false
    var mimicMessage = "Mimic Killed!"
    var scoreMessage = 0
    var scoreTitle = 0
    var message270 = "270 Score"
    var message300 = "300 Score"
    var timeTo300 = false

    // ===== Dungeon Map =====
    var mapHideInBoss = false
    var playerHeads = 0
    var scoreHideInBoss = false
    var playerNameScale = 0.8f
    var playerHeadScale = 1.0f
    var mapRoomNames = 2
    var mapVanillaMarker = false
    var textScale = 0.75f

    // ===== Dungeon Map Render =====
    var mapBackground = Color(0, 0, 0, 100)
    var mapBorder = Color(0, 0, 0, 255)
    var mapBorderWidth = 3f
    var mapDarkenUndiscovered = true
    var mapDarkenPercent = 0.4f
    var mapGrayUndiscovered = false
    var mapRoomSecrets = 0
    var mapCheckmark = 1

    // ===== Dungeon P5 =====
    var dragonHelper = false
    var dragonBox = false

    // ===== Dungeon Blessing =====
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

    // ===== Dungeon Color =====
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

    // ===== Dungeon Score =====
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

    // ===== Dungeon Run Information =====
    var runInformationScore = true
    var runInformationSecrets = 1
    var runInformationCrypts = true
    var runInformationMimic = true
    var runInformationDeaths = true

    // ===== Dungeon Block Visuals =====
    var dungeonBlockVisuals = false

    // ===== Other Features =====
    var witherDoorOutlineWidth = 3f
    var teamInfo = false
    var witherDoorOutline = 1.0f
    var witherDoorFill = 0.25f

    // ===== Combat RagAxe =====
    var ragAxe = false
    var ragAxeAnnouncer = false

    // ==== QOL Autofisher ====
    @Transient var autofisher = false
    var autofisherTickBetweenFish = 20
    var autofisherPullBackTick = 20

    // ===== Debug =====
    @Transient var forceSkyblock = false
    var paulBonus = false

    companion object {
        private val gson = GsonBuilder().setPrettyPrinting().create()
        private val path get() = FabricLoader.getInstance().configDir.resolve("mageaddons.json")

        fun load(file: Path = path) {
            if (!Files.exists(file)) return
            runCatching {
                val json = Files.newBufferedReader(file).use { gson.fromJson(it, JsonObject::class.java) }
                // Gson otherwise allows null in non-nullable Kotlin fields.
                require(json.entrySet().none { it.value.isJsonNull })
                val loaded = gson.fromJson(json, Settings::class.java)
                require(listOf(loaded.mapScale, loaded.blessingScale, loaded.playerHeadScale, loaded.playerNameScale,
                    loaded.textScale, loaded.scoreScale).all { it in 0.1f..4f })
                require(loaded.witherDoorOutlineWidth in 1f..10f && loaded.mapBorderWidth in 0f..10f)
                Config = loaded
            }.onFailure { logger.warn("Invalid MageAddons settings, keeping current values", it) }
        }

        fun save(file: Path = path) {
            runCatching {
                Files.createDirectories(file.parent)
                val temp = Files.createTempFile(file.parent, "mageaddons-", ".tmp")
                try {
                    Files.newBufferedWriter(temp).use { gson.toJson(Config, it) }
                    Files.move(temp, file, REPLACE_EXISTING)
                } finally {
                    Files.deleteIfExists(temp)
                }
            }.onFailure { logger.error("Could not save MageAddons settings", it) }
        }
    }
}
