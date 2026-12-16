package mageaddons.features.dungeon

import mageaddons.config.Config
import mageaddons.mc
import mageaddons.utils.Location
import mageaddons.utils.Utils.sendClientMessage
import net.minecraft.network.chat.Component
import kotlin.math.roundToInt

object ScoreCalculation {
    private var notified = 0
    private val run get() = RunInformation

    // Only estimate if the server did not supply a score. Assumes full speed points.
    fun estimate(): Int? {
        val clear = run.cleared ?: return null
        val found = run.secretPercent ?: run.totalSecrets?.takeIf { it > 0 }?.let {
            (run.secrets ?: return null) * 100.0 / it
        } ?: return null
        val target = if (Location.masterMode) 100 else
            listOf(30, 30, 40, 50, 60, 70, 85, 100).getOrElse(Location.dungeonFloor) { 100 }
        val deathCost = run.deaths * 2 - if (Config.scoreAssumeSpirit && run.deaths > 0) 1 else 0
        val skill = (20 + clear * 80 / 100 - 10 * run.missingPuzzles - deathCost).coerceAtLeast(20)
        val exploration = clear * 60 / 100 + (40 * found / target).toInt().coerceIn(0, 40)
        return 100 + skill + exploration + run.crypts.coerceAtMost(5) +
            (if (MimicDetector.killed) 2 else 0) + (if (Config.paulBonus) 10 else 0)
    }

    fun update() {
        val score = run.score ?: return // Never alert on estimated values.
        val threshold = when {
            score >= 300 -> 300
            score >= 270 -> 270
            else -> return
        }
        if (threshold <= notified) return
        notified = threshold
        val message = if (threshold == 300) Config.message300 else Config.message270
        fun accepts(setting: Int) = setting == 2 || (setting == 1 && threshold == 300)
        if (accepts(Config.scoreMessage)) sendClientMessage(message)
        if (accepts(Config.scoreTitle)) {
            val elapsed = if (Config.timeTo300 && threshold == 300 && Dungeon.startTime > 0)
                " (${(System.currentTimeMillis() - Dungeon.startTime) / 1000}s)" else ""
            mc.gui.hud.setTitle(Component.literal("§6$message$elapsed"))
        }
    }

    fun lines(standalone: Boolean): List<String> = buildList {
        val short = standalone && Config.scoreMinimizedName
        val score = run.score?.toString() ?: estimate()?.let { "~$it" } ?: "–"
        if (if (standalone) Config.scoreTotalScore > 0 else Config.runInformationScore) {
            add(if (short) "§b$score" else "Score §b$score")
        }
        val details = mutableListOf<String>()
        val mode = if (standalone) Config.scoreSecrets else Config.runInformationSecrets
        if (mode > 0) {
            val found = run.secrets
            val total = run.totalSecrets ?: run.secretPercent?.takeIf { it > 0 && found != null }?.let {
                ((found ?: 0) * 100 / it).roundToInt()
            }
            val missing = if (mode == 2 && found != null && total != null) " (${(total - found).coerceAtLeast(0)} left)" else ""
            val progress = if (found != null) "$found/${total ?: "?"}" else run.secretPercent?.let { "$it%" } ?: "–"
            details += (if (short) "S " else "Secrets ") + progress + missing
        }
        if (if (standalone) Config.scoreCrypts else Config.runInformationCrypts)
            details += (if (short) "C " else "Crypts ") + run.crypts
        if (if (standalone) Config.scoreMimic else Config.runInformationMimic)
            details += (if (short) "M " else "Mimic ") + if (MimicDetector.killed) "✓" else "?"
        if (if (standalone) Config.scoreDeaths else Config.runInformationDeaths)
            details += (if (short) "D " else "Deaths ") + run.deaths
        if (standalone && Config.scoreTotalScore == 1 && isNotEmpty() && details.isNotEmpty()) {
            this[0] = first() + " §f" + details.removeAt(0)
        }
        addAll(details.chunked(2).map { it.joinToString(" · ") })
    }

    fun reset() { notified = 0 }
}
