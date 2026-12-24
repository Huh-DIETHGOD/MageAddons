package mageaddons.features.dungeon.terminals

import kotlin.math.abs

internal data class Cell(val slot: Int, val id: String, val name: String = "", val amount: Int = 1, val selected: Boolean = false)
internal enum class Marker { NEXT, SECOND, THIRD, FOURTH, REVERSE, TARGET, WAIT }
internal data class Hint(val slot: Int, val label: String = "", val marker: Marker = Marker.NEXT)

/** A solver belongs to one open chest. Never project a click before the menu itself changes. */
internal class TerminalSolver {
    private var goal: Int? = null

    fun hints(title: String, size: Int, cells: List<Cell>, count: Int, reverse: Boolean, melody: Boolean): List<Hint> {
        val board = cells.filter { it.slot in 0 until size }
        fun inner(cols: IntRange) = board.filter { it.slot / 9 in 1 until size / 9 - 1 && it.slot % 9 in cols }
        return when {
            title == "Correct all the panes!" && size == 45 ->
                inner(2..6).filter { it.id == RED }.map { Hint(it.slot) }
            title == "Click in order!" && size == 36 ->
                inner(2..6).filter { it.id == RED }.sortedBy { it.amount }.take(count.coerceIn(1, 4))
                    .mapIndexed { order, cell -> Hint(cell.slot, cell.amount.toString(), Marker.entries[order]) }
            title == "Change all to same color!" && size == 45 -> sameColor(inner(3..5), reverse)
            title == "Click the button on time!" && size == 54 && melody -> timing(board)
            size == 45 && starts.matches(title) -> {
                val prefix = starts.matchEntire(title)!!.groupValues[1]
                inner(1..7).filter { !it.selected && it.name.startsWith(prefix, true) }.map { Hint(it.slot) }
            }
            size == 54 && select.matches(title) -> {
                val color = select.matchEntire(title)!!.groupValues[1].lowercase()
                val prefixes = aliases[color] ?: listOf(color)
                inner(1..7).filter { cell ->
                    !cell.selected && prefixes.any { cell.name.startsWith(it, true) }
                }.map { Hint(it.slot) }
            }
            else -> emptyList()
        }
    }

    private fun sameColor(board: List<Cell>, reverse: Boolean): List<Hint> {
        val colors = board.map { cycle.indexOf(it.id) }
        // Wait for the entire 3x3 board. A partial update would lock in an arbitrary color.
        if (colors.size != 9 || -1 in colors) return emptyList()
        fun distance(from: Int, to: Int): Int {
            val left = (to - from).mod(cycle.size)
            return if (reverse && left > 2) left - cycle.size else left
        }
        val target = goal ?: cycle.indices.minBy { to -> colors.sumOf { abs(distance(it, to)) } }.also { goal = it }
        return board.mapIndexedNotNull { index, cell ->
            val move = distance(colors[index], target)
            when {
                move == 0 -> null
                move < 0 -> Hint(cell.slot, "R${-move}", Marker.REVERSE)
                else -> Hint(cell.slot, "L$move")
            }
        }
    }

    private fun timing(board: List<Cell>): List<Hint> {
        val goal = board.firstOrNull { it.slot in 1..7 && it.id == "magenta_stained_glass_pane" } ?: return emptyList()
        val button = board.lastOrNull { it.slot in listOf(16, 25, 34) && it.id == "lime_terracotta" } ?: return emptyList()
        val cursor = board.singleOrNull { it.slot / 9 == button.slot / 9 && it.id == "lime_stained_glass_pane" }
            ?: return emptyList()
        val aligned = goal.slot % 9 == cursor.slot % 9
        return listOf(Hint(goal.slot, marker = Marker.TARGET), Hint(goal.slot + 36, marker = Marker.TARGET),
            Hint(cursor.slot), if (aligned) Hint(button.slot, "GO") else Hint(button.slot, "·", Marker.WAIT))
    }

    companion object {
        private const val RED = "red_stained_glass_pane"
        private val cycle = listOf("orange", "yellow", "green", "blue", "red").map { it + "_stained_glass_pane" }
        private val starts = Regex("""What starts with: ['"](\w)['"]\?""")
        private val select = Regex("""Select all the ([A-Za-z ]+) items!""")
        private val aliases = mapOf(
            "black" to listOf("black", "ink"), "blue" to listOf("blue", "lapis"),
            "brown" to listOf("brown", "cocoa"), "green" to listOf("green", "cactus"),
            "white" to listOf("white", "bone", "wool"), "red" to listOf("red", "rose"),
            "yellow" to listOf("yellow", "dandelion"), "silver" to listOf("silver", "light gray"),
            "light gray" to listOf("silver", "light gray")
        )
    }
}
