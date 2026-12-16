package mageaddons.utils

import mageaddons.mc
import net.minecraft.network.chat.Component

object Utils {
    private val formatting = Regex("(?i)§[0-9a-fk-orx]")
    fun String.clean(): String = replace(formatting, "").replace('\u00a0', ' ').trim()


    fun String.romanToInt(): Int {
        val digits = "IVXLCDM"
        val values = intArrayOf(1, 5, 10, 50, 100, 500, 1000)
        var result = 0
        var previous = 0
        for (letter in reversed()) {
            val value = values.getOrNull(digits.indexOf(letter)) ?: return -1
            result += if (value < previous) -value else value
            previous = value
        }
        return result
    }

    fun sendClientMessage(message: String) {
        mc.gui.hud.chat.addClientSystemMessage(Component.literal("§b[MageAddons] §r$message"))
    }
}
