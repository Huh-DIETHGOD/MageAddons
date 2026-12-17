package mageaddons.features.dungeon.visuals

import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardOpenOption.CREATE_NEW
import mageaddons.config.Config
import mageaddons.core.Floor
import mageaddons.logger
import mageaddons.mc
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.multiplayer.ClientLevel

/** All lifecycle methods are client-thread only. Chunk compilation only sees a published snapshot. */
object DungeonBlockVisuals {
    const val FILE = "mageaddons/dungeon-blocks.json"
    private const val MAX_BYTES = 256 * 1024
    private data class Active(val level: ClientLevel, val snapshot: VisualSnapshot)
    @Volatile private var active: Active? = null
    private var rules: BlockVisualRules? = null
    var floor: Floor? = null
        private set
    var error: String? = null
        private set
    val count get() = rules?.count ?: 0
    val activeCount get() = active?.snapshot?.count ?: 0

    @JvmStatic
    fun snapshot(level: ClientLevel): VisualSnapshot? = active?.takeIf { it.level === level }?.snapshot

    fun load() {
        try {
            val path = FabricLoader.getInstance().configDir.resolve(FILE)
            Files.createDirectories(path.parent)
            if (Files.notExists(path, NOFOLLOW_LINKS)) {
                val sample = checkNotNull(javaClass.getResourceAsStream("/dungeon-blocks.example.json"))
                sample.use { Files.write(path, it.readAllBytes(), CREATE_NEW) }
            }
            require(Files.isRegularFile(path, NOFOLLOW_LINKS)) { "Expected a local JSON file" }
            val data = Files.newInputStream(path, NOFOLLOW_LINKS).use { it.readNBytes(MAX_BYTES + 1) }
            require(data.size <= MAX_BYTES) { "JSON exceeds 256 KiB" }
            rules = BlockVisualRules(data.decodeToString(throwOnInvalidSequence = true))
            error = null
        } catch (e: Exception) {
            rules = null
            error = e.message?.lineSequence()?.firstOrNull()?.take(160) ?: "Unable to read JSON"
            logger.warn("Could not load {}. Local block visuals disabled.", FILE, e)
        }
        refresh()
    }

    fun observe(detected: Floor?) {
        if (floor == detected) return
        floor = detected
        refresh()
    }

    fun refresh() {
        val current = floor
        val level = mc.level
        val next = if (level != null && current != null && Config.dungeonBlockVisuals) {
            rules?.onFloor(current)?.let { Active(level, it) }
        } else null
        if (active == null && next == null) return
        active = next
        // Discard old meshes, including in-flight geometry, without touching the client chunk cache.
        if (level != null) mc.levelExtractor.allChanged()
    }

    fun reset() {
        // Level replacement already discards its meshes.
        active = null
        floor = null
    }
}
