package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.core.Floor
import mageaddons.logger
import mageaddons.mc
import mageaddons.utils.Utils.sendClientMessage
import net.fabricmc.loader.api.FabricLoader
import java.util.UUID

/** Kept separate from the HUD: a disappearing sidebar must not discard the result packet. */
internal object DungeonRecords {
    private var run: DungeonRun? = null
    private var account: UUID? = null
    private var seenAt = 0L
    private fun now() = System.nanoTime() / 1_000_000L

    private fun store(id: UUID) = PersonalBests(
        FabricLoader.getInstance().configDir.resolve("mageaddons/personal-bests/$id.json")
    )

    fun observe(detected: Floor?, lines: List<String>) {
        if (!Config.personalBests) {
            run = null
            account = null
            return
        }
        val time = now()
        if (detected == null) {
            publish(time)
            if (time - seenAt > 10_000L) reset()
            return
        }
        val id = mc.player?.uuid ?: return
        if (run?.floor != detected || id != account) {
            reset()
            run = DungeonRun(detected)
            account = id
        }
        seenAt = time
        run?.observe(lines, time)
        publish(time)
    }

    fun onMessage(text: String) {
        val active = run ?: return
        if (!Config.personalBests) return
        if (active.ending && DungeonRun.startDelay(text) != null) {
            publish(now(), flush = true)
            run = DungeonRun(active.floor)
        }
        run?.message(text, now())
    }

    private fun publish(time: Long, flush: Boolean = false) {
        val id = account ?: return
        val result = run?.finish(time, flush) ?: return
        val previous = runCatching { store(id).record(result) }
            .onFailure { logger.warn("Cannot read or save dungeon personal bests", it) }.getOrNull()
        sendClientMessage(result.summary(previous))
    }

    fun show(floor: Floor? = null) {
        val id = mc.player?.uuid ?: return
        val all = runCatching { store(id).all() }.getOrElse {
            logger.warn("Cannot read dungeon personal bests", it)
            sendClientMessage("§cCannot read personal bests. Check the client log.")
            return
        }
        val entries = all.filter { (key, value) -> if (floor != null) floor == key else value.overall != null }
        if (entries.isEmpty()) sendClientMessage("No dungeon records yet.")
        entries.forEach { (key, value) -> sendClientMessage(value.summary(key)) }
    }

    fun reset() {
        if (Config.personalBests) publish(now(), flush = true)
        run = null
        account = null
    }
}
