package mageaddons.features.dungeon.visuals

import com.mojang.brigadier.StringReader
import java.util.IdentityHashMap
import mageaddons.core.Floor
import net.minecraft.commands.arguments.blocks.BlockStateParser
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.state.BlockState

/** Resolve IDs and state properties on the client thread, never in mesh workers. */
internal class BlockVisualRules(text: String) {
    internal data class Entry(val index: Int, val rule: BlockVisualRule, val target: BlockState,
                              val source: Set<BlockState>?)

    private val entries = BlockVisualScript.parse(text).mapIndexed { index, rule ->
        fun parseState(spec: String): BlockStateParser.BlockResult {
            val reader = StringReader(spec)
            // This is just the vanilla block-state grammar, using the local registry. NBT is disabled.
            val parsed = try {
                BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, reader, false)
            } catch (e: com.mojang.brigadier.exceptions.CommandSyntaxException) {
                throw IllegalArgumentException("Rule ${index + 1}: invalid block $spec", e)
            }
            require(!reader.canRead() && parsed.blockState().isStaticModel()) {
                "Rule ${index + 1}: expected a static block model, got $spec"
            }
            return parsed
        }
        val source = rule.from?.let {
            val parsed = parseState(it)
            val properties = parsed.properties()
            parsed.blockState().block.stateDefinition.possibleStates.filterTo(mutableSetOf()) { state ->
                state.isStaticModel() && properties.all { (key, value) -> state.getValue(key) == value }
            }
        }
        Entry(index, rule, parseState(rule.to).blockState(), source)
    }.filter { it.rule.enabled }
    val count get() = entries.size

    fun onFloor(floor: Floor): VisualSnapshot? {
        val active = entries.filter { it.rule.floors?.contains(floor) != false }
        return if (active.isEmpty()) null else VisualSnapshot(active)
    }
}

private fun BlockState.isStaticModel() =
    renderShape == RenderShape.MODEL && !hasBlockEntity() && fluidState.isEmpty && !isAir

/** One immutable index per active floor. Never retain the compiler's mutable position. */
class VisualSnapshot internal constructor(entries: List<BlockVisualRules.Entry>) {
    private val states = IdentityHashMap<BlockState, MutableList<BlockVisualRules.Entry>>()
    private val positions = HashMap<BlockPos, BlockVisualRules.Entry>()
    val count = entries.size

    init {
        for (entry in entries) {
            if (entry.source == null) {
                val at = checkNotNull(entry.rule.min)
                positions.putIfAbsent(BlockPos(at.x, at.y, at.z), entry)
            } else {
                for (state in entry.source) states.getOrPut(state) { mutableListOf() }.add(entry)
            }
        }
    }

    fun model(original: BlockState, pos: BlockPos): BlockState {
        if (original.isAir) return original
        val exact = if (positions.isEmpty()) null else positions[pos]
        val candidates = states[original]
        if (candidates != null) {
            for (i in candidates.indices) {
                val entry = candidates[i]
                if (exact != null && exact.index < entry.index) break
                if (entry.rule.contains(pos.x, pos.y, pos.z)) return entry.target
            }
        }
        return if (exact != null && original.isStaticModel()) exact.target else original
    }
}
