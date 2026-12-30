package mageaddons.features.dungeon

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import mageaddons.core.Floor
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

internal data class BestTimes(val overall: Long? = null, val plus: Long? = null) {
    fun update(result: DungeonResult): BestTimes {
        val time = result.recordMs ?: return this
        fun best(old: Long?) = minOf(old ?: time, time)
        return BestTimes(best(overall), if (result.plus) best(plus) else plus)
    }

    fun summary(floor: Floor): String {
        fun show(time: Long?) = time?.let(DungeonTime::format) ?: "—"
        return "§b${floor.displayName} §fPB §a${show(overall)} §7· §fS+ PB §a${show(plus)}"
    }
}

/** One small file per player UUID. Read fresh at settlement so failed writes never become PBs. */
internal class PersonalBests(private val file: Path) {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    private fun read(): JsonObject {
        if (Files.notExists(file)) return JsonObject()
        return Files.newBufferedReader(file).use { JsonParser.parseReader(it).asJsonObject }
    }

    private fun times(root: JsonObject, floor: Floor): BestTimes {
        val data = root.getAsJsonObject(floor.displayName) ?: return BestTimes()
        fun time(key: String) = data.get(key)?.let {
            require(it.isJsonPrimitive && it.asJsonPrimitive.isNumber)
            it.asString.toLong().also { ms -> require(ms in 1..86_400_000L) }
        }
        return BestTimes(time("overallMs"), time("sPlusMs"))
    }

    fun all(): Map<Floor, BestTimes> {
        val root = read()
        return Floor.entries.associateWith { times(root, it) }
    }

    fun record(result: DungeonResult): BestTimes {
        val root = read()
        val previous = times(root, result.floor)
        val current = previous.update(result)
        if (current == previous) return previous
        val data = root.getAsJsonObject(result.floor.displayName) ?: JsonObject()
        data.addProperty("overallMs", current.overall)
        current.plus?.let { data.addProperty("sPlusMs", it) }
        root.add(result.floor.displayName, data)
        val dir = Files.createDirectories(file.toAbsolutePath().parent)
        val temporary = Files.createTempFile(dir, "pb-", ".tmp")
        try {
            Files.newBufferedWriter(temporary).use { gson.toJson(root, it) }
            try {
                Files.move(temporary, file, REPLACE_EXISTING, ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, file, REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
        return previous
    }
}

internal fun DungeonResult.summary(previous: BestTimes?): String {
    val time = serverMs?.let(DungeonTime::format) ?: estimateMs?.let { "~" + DungeonTime.format(it) } ?: "—"
    val status = when {
        failed -> " §cFailed"
        !cleared -> " §7Unconfirmed"
        else -> ""
    }
    val grade = listOfNotNull(rank, score?.toString()).joinToString(" ")
    val run = "§b${floor.displayName}$status §f$grade §7· §fRun §b$time"
    if (previous == null) return "$run §cPB unavailable"
    val saved = previous.update(this)
    fun compare(label: String, old: Long?, best: Long?): String {
        val pb = " §7· §f$label §a" + (best?.let(DungeonTime::format) ?: "—")
        val ms = recordMs ?: return pb
        if (old == null) return "$pb §6First!"
        return pb + when {
            ms < old -> " §6NEW! §a(-${DungeonTime.format(old - ms)})"
            ms > old -> " §c(+${DungeonTime.format(ms - old)})"
            else -> " §eTie"
        }
    }
    return run + compare("PB", previous.overall, saved.overall) +
        if (plus && cleared) compare("S+ PB", previous.plus, saved.plus) else ""
}
