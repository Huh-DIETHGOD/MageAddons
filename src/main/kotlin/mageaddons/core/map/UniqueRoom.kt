package mageaddons.core.map

class UniqueRoom(val room: Room) {
    val name get() = room.data.name
    val type get() = room.data.type
    val tiles = mutableSetOf<Pair<Int, Int>>()
    // For an L, use the shared corner. A rectangular room uses its geometric center.
    val labelX by lazy { anchor(tiles.map { it.first }) }
    val labelZ by lazy { anchor(tiles.map { it.second }) }
    private fun anchor(axis: List<Int>): Int {
        if (axis.size == 3) return axis.sorted()[1]
        return (axis.min() + axis.max()) / 2
    }
    var hasMimic = false
    var state = RoomState.UNDISCOVERED
        private set

    fun addTile(tile: Room) {
        tiles.add(tile.x to tile.z)
        tile.uniqueRoom = this
        if (tile.state.ordinal < state.ordinal) state = tile.state
    }
}
