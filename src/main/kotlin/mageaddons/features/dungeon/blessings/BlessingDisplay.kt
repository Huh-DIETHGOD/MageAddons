package mageaddons.features.dungeon.blessings

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.Normalizer
import java.util.Locale
import kotlin.math.ceil
import mageaddons.config.Config
import mageaddons.config.Settings
import mageaddons.core.Blessing
import mageaddons.mc
import mageaddons.utils.Color
import mageaddons.utils.Location
import mageaddons.utils.RenderUtils.at
import mageaddons.utils.Utils.clean
import mageaddons.utils.Utils.romanToInt
import net.minecraft.client.gui.GuiGraphicsExtractor

object BlessingDisplay {
    private val pattern = Regex(
        """(?i)(?<![\p{L}\d])(?:Blessing\h+of\h+)?(Power|Time|Stone|Life|Wisdom)(?:\h*[:\-]\h*|\h+)(?:Level\h+|Lv\.?\h*)?([IVXLCDM]+|\d{1,3})(?![\p{L}\d:.%])"""
    )
    private val tens = listOf("", "X", "XX", "XXX", "XL", "L", "LX", "LXX", "LXXX", "XC")
    private val ones = listOf("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX")
    private val roman = Regex("""(?:XC|XL|L?X{0,3})(?:IX|IV|V?I{0,3})""")
    private val format = DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT))
    private val multiplierFormat = DecimalFormat("0.#####", DecimalFormatSymbols.getInstance(Locale.ROOT))
    private val sample = mapOf(Blessing.POWER to 19, Blessing.TIME to 5, Blessing.STONE to 13,
        Blessing.LIFE to 16, Blessing.WISDOM to 10)
    private var previousFooter: String? = null
    private var previousTab: List<String>? = null
    var blessings: Map<Blessing, Int> = emptyMap()
        private set
    private var hud: List<Line> = emptyList()
    private var missing = 0

    fun parse(raw: String, shortNames: Boolean = true): Map<Blessing, Int> {
        val text = Normalizer.normalize(raw.clean(), Normalizer.Form.NFKC)
        return buildMap {
            for (match in pattern.findAll(text)) {
                if (!shortNames && !match.value.startsWith("Blessing", true)) continue
                val type = Blessing.valueOf(match.groupValues[1].uppercase())
                val value = match.groupValues[2].uppercase()
                val level = value.toIntOrNull() ?: if (roman.matches(value)) value.romanToInt() else continue
                if (level in 1..99) put(type, level)
            }
        }
    }

    /** Each footer contains totals, not deltas. Avoid matching player names or elapsed time in the sidebar. */
    fun update(lines: List<String>, footer: String = lines.joinToString("\n")) {
        if (previousFooter == footer && previousTab == lines && missing == 0) return
        previousFooter = footer
        previousTab = lines
        val snapshot = parse(footer).ifEmpty { parse(lines.joinToString("\n"), shortNames = false) }
        // Allow for tab widgets briefly disappearing during transfers. update runs at 4 Hz.
        if (snapshot.isEmpty() && blessings.isNotEmpty() && ++missing < 12) return
        missing = 0
        blessings = snapshot
        refresh()
    }

    fun refresh() {
        hud = lines(Config, blessings, Location.dungeonFloor)
    }

    fun reset() {
        previousFooter = null
        previousTab = null
        blessings = emptyMap()
        hud = emptyList()
        missing = 0
    }

    data class Line(val label: String, val value: String, val color: Int, val heading: Boolean = false)

    private fun toRoman(level: Int): String = tens[level / 10] + ones[level % 10]

    /** Visibility affects rows only. Hidden blessings still contribute to stats. */
    fun lines(s: Settings, levels: Map<Blessing, Int>, floor: Int): List<Line> = buildList {
        if (levels.isEmpty()) return@buildList
        fun row(type: Blessing, show: Boolean, color: Color) {
            if (!show) return
            val level = levels[type] ?: return
            val label = (if (s.blessingSymbols) type.symbol + " " else "") + type.displayName
            add(Line(label, if (s.blessingRoman) toRoman(level) else level.toString(), color.rgb))
        }
        row(Blessing.POWER, s.displayPower, s.powerColor)
        row(Blessing.TIME, s.displayTime, s.timeColor)
        row(Blessing.STONE, s.displayStone, s.stoneColor)
        row(Blessing.LIFE, s.displayLife, s.lifeColor)
        row(Blessing.WISDOM, s.displayWisdom, s.wisdomColor)
        if (s.blessingStats == 0) return@buildList
        val bonuses = BlessingEffects.calculate(levels, floor, s)
        val stats = if (s.blessingStats == 1) bonuses.filterKeys {
            it == DungeonStat.STRENGTH || it == DungeonStat.CRIT
        } else bonuses
        if (stats.isEmpty()) return@buildList
        add(Line("Effects", "x" + multiplierFormat.format(BlessingEffects.multiplier(floor, s)), 0xFF72E5F2.toInt(), true))
        for ((stat, bonus) in stats) {
            val parts = mutableListOf<String>()
            if (bonus.flat > 0) parts += "+" + format.format(bonus.flat)
            if (bonus.factor > 1) parts += "+" + format.format(bonus.percent) + "%"
            add(Line(stat.label, parts.joinToString("  "), 0xFFD3DAED.toInt()))
            if (stat == DungeonStat.STRENGTH && s.baseStrength > 0) {
                add(Line("STR " + s.baseStrength, "→ " + format.format(bonus.applyTo(s.baseStrength.toDouble())), 0xFFFFCD76.toInt()))
            }
        }
    }

    fun preview(s: Settings) = lines(s, blessings.ifEmpty { sample }, Location.dungeonFloor.takeIf { it >= 0 } ?: 7)

    fun bounds(rows: List<Line>): Pair<Int, Int> {
        val left = rows.maxOfOrNull { mc.font.width(it.label) } ?: 0
        val right = rows.maxOfOrNull { mc.font.width(it.value) } ?: 0
        return (left + right + 22) to (rows.size * 11 + 7)
    }

    fun render(gui: GuiGraphicsExtractor) {
        if (hud.isEmpty()) return
        val (w, h) = bounds(hud)
        val scale = minOf(Config.blessingScale, gui.guiWidth().toFloat() / w, gui.guiHeight().toFloat() / h)
        val x = Config.blessingX.coerceIn(0, (gui.guiWidth() - ceil(w * scale).toInt()).coerceAtLeast(0))
        val y = Config.blessingY.coerceIn(0, (gui.guiHeight() - ceil(h * scale).toInt()).coerceAtLeast(0))
        draw(gui, Config, hud, x, y, scale)
    }

    fun draw(gui: GuiGraphicsExtractor, s: Settings, rows: List<Line>, x: Int, y: Int, scale: Float) {
        val (width, height) = bounds(rows)
        gui.at(x.toFloat(), y.toFloat(), scale) {
            if (s.blessingBackground) {
                gui.fill(0, 0, width, height, 0xCC101420.toInt())
                gui.fill(0, 0, 1, height, 0xFF66DFDA.toInt())
            }
            rows.forEachIndexed { index, row ->
                val top = 5 + index * 11
                gui.text(mc.font, row.label, 5, top, row.color, true)
                gui.text(mc.font, row.value, width - 5 - mc.font.width(row.value), top,
                    if (row.heading) row.color else 0xFFACFAAD.toInt(), true)
            }
        }
    }
}
