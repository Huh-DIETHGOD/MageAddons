package mageaddons.features.dungeon.subtitles

import kotlin.math.ceil
import kotlin.math.roundToInt
import mageaddons.config.Config
import mageaddons.core.Floor
import mageaddons.mc
import mageaddons.utils.RenderUtils.at
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.util.Util

object ChatSubtitles {
    private val session = SubtitleSession()
    private var previous: SubtitleHit? = null
    private var caption: SubtitleCaption? = null

    fun observe(floor: Floor?) {
        if (session.floor == floor) return
        session.observe(floor)
        previous = null
        caption = null
    }

    fun clear() {
        session.clear()
        previous = null
        caption = null
    }

    fun receive(raw: String, source: ChatSource) {
        if (Config.chatSubtitles) session.accept(Config.subtitleRules, raw, source, Util.getMillis())
    }

    fun active(): SubtitleHit? = if (Config.chatSubtitles) session.active(Util.getMillis()) else null

    fun render(gui: GuiGraphicsExtractor) {
        val hit = active()
        if (hit !== previous) {
            previous = hit
            caption = hit?.let { SubtitleCaption(it.rule.text, it.message, it.floor.displayName) }
        }
        if (hit == null) return
        caption?.draw(gui, hit.rule, hit.rule.opacity(Util.getMillis() - hit.start))
    }
}

data class CaptionBounds(val x: Int, val y: Int, val width: Int, val height: Int) {
    fun contains(mx: Int, my: Int) = mx in x until x + width && my in y until y + height
}

/** Compile only the authored template. Text from chat is inserted literally and cannot add formatting. */
class SubtitleCaption(template: String, message: String, floor: String) {
    val lines: List<Component> = buildList {
        var style = Style.EMPTY
        var line = Component.empty()
        fun append(part: String) {
            if (part.isNotEmpty()) line.append(Component.literal(part).setStyle(style))
        }
        var cursor = 0
        for (token in markup.findAll(template)) {
            append(template.substring(cursor, token.range.first))
            val code = token.value
            when (code.lowercase()) {
                "&&" -> append("&")
                "\\n", "\n" -> { add(line); line = Component.empty() }
                "{message}" -> append(message)
                "{floor}" -> append(floor)
                else -> style = if (code[1] == '#') Style.EMPTY.withColor(code.substring(2).toInt(16))
                    else style.applyLegacyFormat(checkNotNull(ChatFormatting.getByCode(code[1].lowercaseChar())))
            }
            cursor = token.range.last + 1
        }
        append(template.substring(cursor))
        add(line)
    }

    fun draw(gui: GuiGraphicsExtractor, rule: SubtitleRule, opacity: Float = 1f,
             left: Int = 0, top: Int = 0, width: Int = gui.guiWidth(), height: Int = gui.guiHeight()): CaptionBounds {
        val font = mc.font
        val w = lines.maxOf { font.width(it) } + 10
        val h = lines.size * 11 + 5
        val scale = minOf(rule.scale, width.toFloat() / w, height.toFloat() / h)
        val bw = ceil(w * scale).toInt().coerceAtMost(width)
        val bh = ceil(h * scale).toInt().coerceAtMost(height)
        val x = left + ((width - bw) * rule.x).roundToInt()
        val y = top + ((height - bh) * rule.y).roundToInt()
        val alpha = (opacity.coerceIn(0f, 1f) * 255).roundToInt()
        if (alpha > 3) gui.at(x.toFloat(), y.toFloat(), scale) {
            if (rule.background) gui.fill(0, 0, w, h, (alpha * 2 / 3 shl 24) or 0x0D111E)
            lines.forEachIndexed { i, line ->
                gui.text(font, line, (w - font.width(line)) / 2, 4 + i * 11,
                    (alpha shl 24) or 0xFFFFFF, rule.shadow)
            }
        }
        return CaptionBounds(x, y, bw, bh)
    }

    companion object {
        private val markup = Regex("""(?i)&&|[&§](?:#[0-9a-f]{6}|[0-9a-fk-or])|\\n|\n|\{(?:message|floor)}""")
    }
}
