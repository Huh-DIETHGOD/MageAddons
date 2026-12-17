package mageaddons.features.dungeon.visuals

import com.google.gson.Strictness
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import mageaddons.core.Floor

/** Declarative data only. No expressions, includes, command dispatch or external resources. */
internal data class BlockVisualRule(
    val from: String?,
    val to: String,
    val min: Point?,
    val max: Point?,
    val floors: Set<Floor>?,
    val enabled: Boolean
) {
    data class Point(val x: Int, val y: Int, val z: Int)

    fun contains(x: Int, y: Int, z: Int): Boolean = min == null || max == null ||
        (x in min.x..max.x && y in min.y..max.y && z in min.z..max.z)
}

internal object BlockVisualScript {
    fun parse(text: String): List<BlockVisualRule> = JsonReader(text.reader()).use { reader ->
        reader.strictness = Strictness.STRICT
        reader.nestingLimit = 8
        val rules = mutableListOf<BlockVisualRule>()
        reader.fields { key ->
            when (key) {
                "version" -> require(reader.integer() == 1) { "Expected version 1" }
                "rules" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        require(rules.size < 256) { "Limit is 256 rules" }
                        rules += reader.rule()
                    }
                    reader.endArray()
                }
                else -> error("Unknown key $key")
            }
        }.also { require("rules" in it) { "Missing rules array" } }
        require(reader.peek() == JsonToken.END_DOCUMENT) { "Unexpected trailing data" }
        rules
    }

    private inline fun JsonReader.fields(read: (String) -> Unit): Set<String> {
        val seen = mutableSetOf<String>()
        beginObject()
        while (hasNext()) {
            val key = nextName()
            require(seen.add(key)) { "Duplicate $path" }
            read(key)
        }
        endObject()
        return seen
    }

    private fun JsonReader.rule(): BlockVisualRule {
        val at = path
        var from: String? = null
        var to: String? = null
        var enabled = true
        var pos: BlockVisualRule.Point? = null
        var min: BlockVisualRule.Point? = null
        var max: BlockVisualRule.Point? = null
        var floors: Set<Floor>? = null
        fields { key ->
            when (key) {
                "from" -> from = string()
                "to" -> to = string()
                "pos" -> pos = point()
                "min" -> min = point()
                "max" -> max = point()
                "enabled" -> enabled = nextBoolean()
                "floors" -> {
                    beginArray()
                    val allowed = mutableSetOf<Floor>()
                    while (hasNext()) {
                        val code = string()
                        allowed += Floor.entries.firstOrNull { it.displayName.equals(code, true) }
                            ?: error("$at unknown floor $code")
                    }
                    endArray()
                    require(allowed.isNotEmpty()) { "$at empty floors" }
                    floors = allowed
                }
                else -> error("Unknown key $path")
            }
        }
        require(from != null || pos != null) { "$at needs from or pos" }
        require(pos == null || (min == null && max == null)) { "$at use pos or min/max" }
        val a = pos ?: min
        val b = pos ?: max
        require((a == null && b == null) || (a != null && b != null &&
            a.x <= b.x && a.y <= b.y && a.z <= b.z)) { "$at invalid min/max" }
        return BlockVisualRule(from, requireNotNull(to) { "$at missing to" }, a, b, floors, enabled)
    }

    private fun JsonReader.string(): String {
        require(peek() == JsonToken.STRING) { "Expected text at $path" }
        return nextString().trim().also { require(it.length in 1..256) { "Invalid text at $previousPath" } }
    }

    private fun JsonReader.integer(): Int {
        require(peek() == JsonToken.NUMBER) { "Expected integer at $path" }
        return nextString().toIntOrNull() ?: error("Expected integer at $previousPath")
    }

    private fun JsonReader.point(): BlockVisualRule.Point {
        beginArray()
        val point = BlockVisualRule.Point(integer(), integer(), integer())
        endArray()
        return point
    }
}
