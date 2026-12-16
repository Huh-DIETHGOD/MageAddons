package mageaddons.utils

import mageaddons.config.Config
import mageaddons.mc
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.gizmos.GizmoStyle
import net.minecraft.gizmos.Gizmos
import net.minecraft.world.phys.AABB

object RenderUtils {
    inline fun GuiGraphicsExtractor.at(x: Float, y: Float, scale: Float, draw: () -> Unit) {
        val pose = pose()
        pose.pushMatrix()
        try {
            pose.translate(x, y)
            pose.scale(scale, scale)
            draw()
        } finally {
            pose.popMatrix()
        }
    }

    fun GuiGraphicsExtractor.label(text: String, x: Int, y: Int, scale: Float, color: Color = Color.WHITE) {
        at(x.toFloat(), y.toFloat(), scale) {
            text(mc.font, text, -mc.font.width(text) / 2, 0, color.rgb, true)
        }
    }

    fun GuiGraphicsExtractor.lines(lines: List<String>, x: Int, y: Int, scale: Float) {
        at(x.toFloat(), y.toFloat(), scale) {
            lines.forEachIndexed { index, line -> text(mc.font, line, 0, index * 11, -1, true) }
        }
    }

    fun box(bounds: AABB, color: Color) {
        val style = GizmoStyle.strokeAndFill(
            color.withAlpha(Config.witherDoorOutline).rgb, Config.witherDoorOutlineWidth,
            color.withAlpha(Config.witherDoorFill).rgb
        )
        Gizmos.cuboid(bounds, style)
    }
}
